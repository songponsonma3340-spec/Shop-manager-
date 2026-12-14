const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any user-scoped collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("menus").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ingredients").doc("ing_1").set({
      userId: ALICE_UID,
      name: "Matcha",
      category: "Tea",
      buyPrice: 500,
      buyQty: 100,
      buyUnit: "g",
      yieldPercent: 100,
      costPerBaseUnit: 5,
      deleted: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, and partially update user profile, menus, ingredients, and recipe items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // UserProfile create & partial update (planTier cannot be self-upgraded on update)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Chef Alice",
      planTier: "free",
      defaultGpPercent: 30,
      defaultVatPercent: 7,
      defaultOverheadPercent: 10,
      targetFoodCostPercent: 35,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultGpPercent: 32,
      referralCode: "SM-ALICE1",
      referredBy: "SM-FRIEND",
      bonusProUntil: Date.now() + 604800000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "lifetime",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ingredient create, update, and soft-delete
  const ingRef = aliceDb.collection("users").doc(ALICE_UID).collection("ingredients").doc("ing_matcha");
  await assertSucceeds(
    ingRef.set({
      userId: ALICE_UID,
      name: "Uji Matcha",
      category: "Tea",
      buyPrice: 690,
      buyQty: 100,
      buyUnit: "g",
      yieldPercent: 98,
      costPerBaseUnit: 7.04,
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    ingRef.update({
      buyPrice: 720,
      costPerBaseUnit: 7.35,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Menu create & list
  const menuRef = aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("menu_matcha");
  await assertSucceeds(
    menuRef.set({
      userId: ALICE_UID,
      name: "Iced Matcha Latte",
      category: "Beverage",
      sellingPrice: 115,
      deliveryPrice: 169,
      gpPercent: 30,
      vatPercent: 7,
      overheadPercent: 10,
      targetFoodCostPercent: 35,
      subRecipe: false,
      subRecipeYieldQty: 1,
      subRecipeYieldUnit: "g",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("menus").get());

  // RecipeItem create (packaging with no referenceId, ingredient with referenceId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recipe_items").doc("ri_1").set({
      userId: ALICE_UID,
      menuId: "menu_matcha",
      itemType: "ingredient",
      referenceId: "ing_matcha",
      customName: "Uji Matcha",
      unitCost: 0,
      useQty: 4,
      useUnit: "g",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recipe_items").doc("ri_pack").set({
      userId: ALICE_UID,
      menuId: "menu_matcha",
      itemType: "packaging",
      customName: "Cup + Lid",
      unitCost: 4.8,
      useQty: 1,
      useUnit: "ชิ้น",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // PriceHistory create (immutable: update/delete denied)
  const phRef = aliceDb.collection("users").doc(ALICE_UID).collection("price_history").doc("ph_1");
  await assertSucceeds(
    phRef.set({
      userId: ALICE_UID,
      ingredientId: "ing_matcha",
      ingredientName: "Uji Matcha",
      oldPrice: 690,
      newPrice: 720,
      changedAt: created,
    })
  );
  await assertFails(phRef.update({ newPrice: 999 }));
  await assertFails(phRef.delete());
});

test("Rejects cross-user access, ghost fields, @DocumentId id field, future timestamps, and immutable createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("m1").set({
      userId: ALICE_UID,
      name: "Matcha",
      category: "Tea",
      sellingPrice: 100,
      deliveryPrice: 145,
      gpPercent: 30,
      vatPercent: 7,
      overheadPercent: 10,
      targetFoodCostPercent: 35,
      subRecipe: false,
      subRecipeYieldQty: 1,
      subRecipeYieldUnit: "g",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("menus").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("menus").doc("m1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("menus").doc("m1").update({ sellingPrice: 1 }));

  // Reject ghost field & explicit @DocumentId "id" key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("m2").set({
      id: "m2",
      userId: ALICE_UID,
      name: "Bad Menu",
      category: "Tea",
      sellingPrice: 100,
      deliveryPrice: 145,
      gpPercent: 30,
      vatPercent: 7,
      overheadPercent: 10,
      targetFoodCostPercent: 35,
      subRecipe: false,
      subRecipeYieldQty: 1,
      subRecipeYieldUnit: "g",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp & createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("m1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("menus").doc("m3").set({
      userId: ALICE_UID,
      name: "Future Menu",
      category: "Tea",
      sellingPrice: 100,
      deliveryPrice: 145,
      gpPercent: 30,
      vatPercent: 7,
      overheadPercent: 10,
      targetFoodCostPercent: 35,
      subRecipe: false,
      subRecipeYieldQty: 1,
      subRecipeYieldUnit: "g",
      deleted: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can manage products and append immutable stock_movements scoped by storeId, while cross-user and mutation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create Product with linkedMenuId
  const prodRef = aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1");
  await assertSucceeds(
    prodRef.set({
      userId: ALICE_UID,
      storeId: "default_store",
      sku: "BEV-001",
      barcode: "8851234567890",
      name: "Iced Matcha Latte",
      category: "Beverage",
      linkedMenuId: "menu_matcha",
      sellingPrice: 115,
      costPrice: 38.5,
      stockUnit: "แก้ว",
      currentStock: 0,
      minStockThreshold: 0,
      trackStock: false,
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update Product stock & unlink menu
  await assertSucceeds(
    prodRef.update({
      linkedMenuId: null,
      currentStock: 24,
      minStockThreshold: 6,
      trackStock: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative stock & cross-user product read
  await assertFails(
    prodRef.update({
      currentStock: -5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());

  // Append StockMovement (immutable: update & delete must be denied)
  const movRef = aliceDb.collection("users").doc(ALICE_UID).collection("stock_movements").doc("mov_1");
  await assertSucceeds(
    movRef.set({
      userId: ALICE_UID,
      storeId: "default_store",
      targetType: "ingredient",
      targetId: "ing_matcha",
      targetName: "Uji Matcha",
      movementType: "recipe_deduction",
      quantityDeltaBase: -16,
      balanceAfterBase: 234,
      unitCode: "g",
      unitCostAtTime: 7.04,
      note: "Produced 4 cups",
      referenceMenuId: "menu_matcha",
      createdAt: created,
    })
  );
  await assertFails(movRef.update({ quantityDeltaBase: 0 }));
  await assertFails(movRef.delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stock_movements").get());
});

test("Owner can manage POS orders, customers, HR, expenses, RBAC permissions, and append immutable audit_logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Order create & void update
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1");
  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      storeId: "default_store",
      orderNumber: "ORD-0001",
      idempotencyKey: "idem_1",
      channel: "dine_in",
      status: "completed",
      paymentMethod: "promptpay_qr",
      customerName: "Walk-in",
      cashierName: "Alice",
      subtotalAmount: 115,
      discountAmount: 0,
      totalAmount: 115,
      costAmount: 38.5,
      cashTendered: 0,
      changeAmount: 0,
      slipReference: "PP-8821",
      note: "",
      voidReason: "",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    orderRef.update({
      status: "voided",
      voidReason: "Customer changed order",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // OrderItem immutable create
  const orderItemRef = aliceDb.collection("users").doc(ALICE_UID).collection("order_items").doc("oi_1");
  await assertSucceeds(
    orderItemRef.set({
      userId: ALICE_UID,
      storeId: "default_store",
      orderId: "ord_1",
      productId: "prod_1",
      productName: "Iced Matcha Latte",
      quantity: 1,
      unitPrice: 115,
      unitCost: 38.5,
      lineTotal: 115,
      lineCost: 38.5,
      deleted: false,
      createdAt: created,
    })
  );
  await assertFails(orderItemRef.update({ unitPrice: 1 }));
  await assertFails(orderItemRef.delete());

  // Customer & Employee & Expense
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      storeId: "default_store",
      name: "Somchai",
      phone: "0812345678",
      email: "",
      loyaltyPoints: 11,
      totalSpent: 115,
      visitCount: 1,
      note: "",
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").set({
      userId: ALICE_UID,
      storeId: "default_store",
      name: "Narin",
      phone: "0891112222",
      role: "CASHIER",
      monthlySalary: 18000,
      hourlyRate: 75,
      commissionPercent: 2,
      active: true,
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      storeId: "default_store",
      title: "Store Electricity",
      category: "utilities",
      amount: 3400,
      vendor: "MEA",
      receiptNote: "Inv 2026-12",
      spentAtMillis: Date.now() - 2000,
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // RolePermission create & update
  const permRef = aliceDb.collection("users").doc(ALICE_UID).collection("role_permissions").doc("perm_cashier");
  await assertSucceeds(
    permRef.set({
      userId: ALICE_UID,
      storeId: "default_store",
      roleName: "CASHIER",
      permissionsCsv: "pos_checkout",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    permRef.update({
      permissionsCsv: "pos_checkout,manage_inventory",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // AuditLog immutable append-only
  const auditRef = aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("aud_1");
  await assertSucceeds(
    auditRef.set({
      userId: ALICE_UID,
      storeId: "default_store",
      actorUid: ALICE_UID,
      actorName: "Alice",
      actorRole: "OWNER",
      actionType: "ORDER_VOIDED",
      targetType: "order",
      targetId: "ord_1",
      summary: "Voided ORD-0001",
      details: "Customer changed order",
      createdAt: created,
    })
  );
  await assertFails(auditRef.update({ summary: "Tampered" }));
  await assertFails(auditRef.delete());

  // Cross-user isolation checks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expenses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("audit_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("role_permissions").get());
});


