package com.example.domain.model

enum class AppLanguage(val code: String, val label: String) {
    TH("th", "ไทย"),
    EN("en", "EN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TH
    }
}

enum class ModuleGroup(val titleTh: String, val titleEn: String) {
    OVERVIEW("ภาพรวมร้านค้า", "Overview"),
    SALES("การขายหน้าร้านและคำสั่งซื้อ", "Sales & Orders"),
    INVENTORY_COSTING("สินค้า สต็อก และสูตรอาหาร", "Products, Stock & Recipes"),
    PEOPLE_HR("ลูกค้าและทรัพยากรบุคคล", "Customers & HR"),
    FINANCE_ADMIN("การเงิน รายงาน และความปลอดภัย", "Finance, Reports & Admin")
}

enum class ModuleStatus {
    ACTIVE,
    PLANNED
}

enum class ShopModule(
    val id: String,
    val group: ModuleGroup,
    val titleTh: String,
    val titleEn: String,
    val phaseLabel: String,
    val status: ModuleStatus,
    val summaryTh: String,
    val summaryEn: String,
    val plannedCapabilitiesTh: List<String>,
    val plannedCapabilitiesEn: List<String>
) {
    DASHBOARD(
        id = "dashboard",
        group = ModuleGroup.OVERVIEW,
        titleTh = "Dashboard ภาพรวม",
        titleEn = "Dashboard",
        phaseLabel = "Phase 1",
        status = ModuleStatus.ACTIVE,
        summaryTh = "สรุปตัวชี้วัดร้านค้าจากฐานข้อมูลจริงแบบเรียลไทม์",
        summaryEn = "Real-time owner KPIs computed strictly from database records",
        plannedCapabilitiesTh = listOf(
            "ยอดขายวันนี้ จำนวนบิล และยอดเฉลี่ยต่อบิล",
            "ต้นทุนรวม กำไรขั้นต้น และค่าใช้จ่าย",
            "สินค้าขายดี เมนูทำกำไรสูง และแจ้งเตือนสินค้าใกล้หมด"
        ),
        plannedCapabilitiesEn = listOf(
            "Today's sales, order count, and average ticket size",
            "Total cost, gross profit, and expenses",
            "Top selling products, high-margin menus, and low-stock alerts"
        )
    ),
    POS(
        id = "pos",
        group = ModuleGroup.SALES,
        titleTh = "POS / ขายสินค้า",
        titleEn = "POS / Point of Sale",
        phaseLabel = "Phase 3",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ระบบคิดเงินหน้าร้าน รองรับบาร์โค้ด เงินสด และ PromptPay QR",
        summaryEn = "Front-counter checkout supporting barcode scan, cash change, and PromptPay QR",
        plannedCapabilitiesTh = listOf(
            "ค้นหาสินค้าและสแกนบาร์โค้ด พร้อมปรับจำนวนและส่วนลด",
            "รองรับเงินสด (คำนวณเงินทอน) และ PromptPay QR พร้อมแนบสลิป",
            "ป้องกันบิลซ้ำด้วย Idempotency Key และรองรับออฟไลน์ 100%",
            "พิมพ์และแชร์ใบเสร็จ พร้อม Layout เฉพาะสำหรับแท็บเล็ต"
        ),
        plannedCapabilitiesEn = listOf(
            "Product search & barcode lookup, cart quantity & discount rules",
            "Cash tender with change calculation & PromptPay QR + slip attachment",
            "Duplicate bill prevention (idempotency key) & offline sale queue",
            "Receipt printing/sharing and tablet split-screen checkout"
        )
    ),
    ORDERS(
        id = "orders",
        group = ModuleGroup.SALES,
        titleTh = "Orders / จัดการคำสั่งซื้อ",
        titleEn = "Orders",
        phaseLabel = "Phase 3",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ติดตามบิลขาย ยกเลิก/คืนเงิน และตัดสต็อกอัตโนมัติตามสูตร",
        summaryEn = "Order ledger, void/refund audit trail, and automatic stock deduction",
        plannedCapabilitiesTh = listOf(
            "ดูประวัติคำสั่งซื้อย้อนหลัง แยกหน้าร้านและเดลิเวอรี",
            "ตรวจสอบสิทธิ์ก่อนยกเลิกบิลหรือคืนเงิน พร้อมบันทึก Audit Log",
            "ผูกการตัดสต็อกสินค้าและวัตถุดิบตามสูตรอาหารจริง"
        ),
        plannedCapabilitiesEn = listOf(
            "Full order history filtered by dine-in and delivery channels",
            "Role-checked void/refund handling with mandatory audit logs",
            "Automatic recipe-linked ingredient & product stock deduction"
        )
    ),
    PRODUCTS(
        id = "products",
        group = ModuleGroup.INVENTORY_COSTING,
        titleTh = "Products / จัดการสินค้า",
        titleEn = "Products",
        phaseLabel = "Phase 2",
        status = ModuleStatus.ACTIVE,
        summaryTh = "จัดการสินค้าขายปลีก SKU บาร์โค้ด หมวดหมู่ ราคาขาย และเชื่อมต้นทุนจากสูตรอาหาร",
        summaryEn = "Manage sellable SKUs, barcodes, categories, pricing, and recipe-linked unit costs",
        plannedCapabilitiesTh = listOf(
            "เพิ่ม แก้ไข ลบสินค้า พร้อมรหัส SKU บาร์โค้ด และหมวดหมู่",
            "เชื่อมราคาทุนจากสูตรอาหารอัตโนมัติ หรือกำหนดต้นทุนขายปลีกแยกต่างหาก",
            "ติดตามสต็อกสินค้า จุดแจ้งเตือนขั้นต่ำ และแยกข้อมูลตาม store_id"
        ),
        plannedCapabilitiesEn = listOf(
            "Create, edit, and archive SKUs with SKU code, barcode, and category",
            "Link unit cost automatically to menu recipes or track standalone retail cost",
            "Track SKU stock levels, low-stock alerts, and store_id scoping"
        )
    ),
    INVENTORY(
        id = "inventory",
        group = ModuleGroup.INVENTORY_COSTING,
        titleTh = "Inventory / วัตถุดิบ & สต็อก",
        titleEn = "Inventory & Stock",
        phaseLabel = "Phase 1 + 2",
        status = ModuleStatus.ACTIVE,
        summaryTh = "จัดการคลังวัตถุดิบ Yield % ประวัติราคา รับเข้า-ตัดสต็อก ตัดตามสูตร และมูลค่าสต็อกจริง",
        summaryEn = "Ingredient catalog, Yield %, price history, stock in/out, recipe deduction, and valuation",
        plannedCapabilitiesTh = listOf(
            "รับสินค้าเข้า เบิกออก ปรับยอดสต็อก พร้อมแปลงหน่วยอัตโนมัติ (kg↔g, L↔ml)",
            "ตัดสต็อกวัตถุดิบตามสูตรอาหารและสูตรย่อย (Sub-Recipe) แบบ Atomic",
            "คำนวณมูลค่าสต็อกคงเหลือจริง และแจ้งเตือนวัตถุดิบ/สินค้าใกล้หมด"
        ),
        plannedCapabilitiesEn = listOf(
            "Stock-in, stock-out, and adjustments with unit conversions (kg↔g, L↔ml)",
            "Atomic recipe-linked ingredient stock deduction including nested sub-recipes",
            "Real-time inventory valuation and low-stock threshold alerts"
        )
    ),
    MENU_RECIPE(
        id = "menu_recipe",
        group = ModuleGroup.INVENTORY_COSTING,
        titleTh = "Menu & Recipe / สูตรอาหาร",
        titleEn = "Menu & Recipe",
        phaseLabel = "Phase 1",
        status = ModuleStatus.ACTIVE,
        summaryTh = "คำนวณต้นทุนสูตรอาหาร Yield % สูตรย่อย เดลิเวอรี GP+VAT และส่งออก PDF",
        summaryEn = "Recipe costing, Yield %, sub-recipes, Delivery GP+VAT simulator, and PDF export",
        plannedCapabilitiesTh = listOf(
            "คำนวณต้นทุนวัตถุดิบ บรรจุภัณฑ์ และค่าใช้จ่ายแฝง (Overhead %)",
            "รองรับสูตรย่อย (Sub-Recipe) และการปรับสเกลสูตร (Batch Scaler)",
            "จำลองราคาขายเดลิเวอรีหัก GP + VAT และส่งออกใบสูตร PDF"
        ),
        plannedCapabilitiesEn = listOf(
            "Ingredient, packaging, and overhead % cost calculation",
            "Nested sub-recipes and batch quantity scaling",
            "Delivery GP + VAT pricing simulator and PDF recipe sheet export"
        )
    ),
    CUSTOMERS(
        id = "customers",
        group = ModuleGroup.PEOPLE_HR,
        titleTh = "Customers / ลูกค้า",
        titleEn = "Customers",
        phaseLabel = "Phase 4",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ฐานข้อมูลลูกค้า ประวัติการซื้อ และสะสมแต้มสมาชิก",
        summaryEn = "Customer directory, purchase history, and loyalty tracking",
        plannedCapabilitiesTh = listOf(
            "บันทึกข้อมูลลูกค้าและประวัติการสั่งซื้อ",
            "รองรับการค้นหาสมาชิกขณะขายหน้าร้าน POS",
            "จำกัดการเข้าถึงข้อมูลส่วนบุคคลตาม store_id และสิทธิ์พนักงาน"
        ),
        plannedCapabilitiesEn = listOf(
            "Customer profiles and linked purchase history",
            "Quick member lookup inside POS checkout",
            "Store-scoped privacy controls and RBAC access"
        )
    ),
    EMPLOYEES(
        id = "employees",
        group = ModuleGroup.PEOPLE_HR,
        titleTh = "Employees / พนักงาน",
        titleEn = "Employees",
        phaseLabel = "Phase 4",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ทะเบียนพนักงาน ตำแหน่งงาน อัตราค่าจ้าง และสังกัดสาขา",
        summaryEn = "Staff roster, job roles, wage rates, and store assignments",
        plannedCapabilitiesTh = listOf(
            "เพิ่มและจัดการข้อมูลพนักงานประจำร้าน",
            "กำหนดตำแหน่ง อัตราเงินเดือน/รายชั่วโมง และค่าคอมมิชชัน",
            "ผูกสิทธิ์การใช้งานตามบทบาท (RBAC)"
        ),
        plannedCapabilitiesEn = listOf(
            "Manage employee profiles and employment status",
            "Configure base salary, hourly wage, and commission rates",
            "Assign role-based permissions per store"
        )
    ),
    ATTENDANCE(
        id = "attendance",
        group = ModuleGroup.PEOPLE_HR,
        titleTh = "Attendance / ลงเวลาและกะงาน",
        titleEn = "Attendance & Shifts",
        phaseLabel = "Phase 4",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ตารางกะการทำงาน บันทึกเวลาเข้า-ออก และชั่วโมงทำงานล่วงเวลา",
        summaryEn = "Shift scheduling, clock-in/out logs, and overtime tracking",
        plannedCapabilitiesTh = listOf(
            "สร้างและจัดกะการทำงานรายสัปดาห์",
            "บันทึกเวลาเข้า-ออกงานพร้อมตรวจสอบเวลาจริง",
            "ส่งต่อชั่วโมงทำงานและ OT ไปยังระบบเงินเดือนอัตโนมัติ"
        ),
        plannedCapabilitiesEn = listOf(
            "Create and assign staff work shifts",
            "Record verified clock-in and clock-out timestamps",
            "Feed regular & overtime hours directly into Payroll"
        )
    ),
    LEAVE_MANAGEMENT(
        id = "leave_management",
        group = ModuleGroup.PEOPLE_HR,
        titleTh = "Leave Management / จัดการวันลา",
        titleEn = "Leave Management",
        phaseLabel = "Phase 4",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ยื่นคำขอลา ตรวจสอบสิทธิ์วันลาคงเหลือ และอนุมัติโดยผู้มีสิทธิ์",
        summaryEn = "Leave requests, entitlement balances, and role-verified approvals",
        plannedCapabilitiesTh = listOf(
            "บันทึกการลาป่วย ลากิจ และลาพักร้อน",
            "ตรวจสอบสิทธิ์ผู้มีอำนาจอนุมัติก่อนเปลี่ยนสถานะทุกครั้ง",
            "บันทึกประวัติการอนุมัติใน Audit Logs"
        ),
        plannedCapabilitiesEn = listOf(
            "Submit sick, personal, and annual leave requests",
            "Enforce server-verified manager approval permissions",
            "Automatic audit log recording for every approval"
        )
    ),
    PAYROLL(
        id = "payroll",
        group = ModuleGroup.PEOPLE_HR,
        titleTh = "Payroll / เงินเดือน",
        titleEn = "Payroll",
        phaseLabel = "Phase 4",
        status = ModuleStatus.ACTIVE,
        summaryTh = "คำนวณเงินเดือน OT ค่าคอมมิชชัน โบนัส รายการหัก และสลิป PDF",
        summaryEn = "Salary, OT, commission, bonus/deduction calculation & PDF payslips",
        plannedCapabilitiesTh = listOf(
            "คำนวณเงินเดือนฐาน + OT + คอมมิชชัน + โบนัส - รายการหัก",
            "ตรวจสอบสิทธิ์ระดับผู้จัดการ/เจ้าของก่อนอนุมัติจ่าย",
            "สร้างและส่งออกสลิปเงินเดือน PDF สำหรับพนักงาน"
        ),
        plannedCapabilitiesEn = listOf(
            "Compute base salary + OT + commission + bonus - deductions",
            "Role-checked payroll approval workflow",
            "Generate printable/shareable PDF payslips"
        )
    ),
    EXPENSES(
        id = "expenses",
        group = ModuleGroup.FINANCE_ADMIN,
        titleTh = "Expenses / รายจ่าย",
        titleEn = "Expenses",
        phaseLabel = "Phase 5",
        status = ModuleStatus.ACTIVE,
        summaryTh = "บันทึกค่าเช่า ค่าน้ำ-ไฟ ค่าวัตถุดิบ และค่าใช้จ่ายดำเนินงาน",
        summaryEn = "Track rent, utilities, supplier bills, and operating expenses",
        plannedCapabilitiesTh = listOf(
            "บันทึกรายจ่ายแยกตามหมวดหมู่และสาขา",
            "เชื่อมยอดค่าใช้จ่ายจริงเข้าสู่ Dashboard และงบกำไรขาดทุน",
            "รองรับไฟล์หลักฐานใบเสร็จและซิงก์ออฟไลน์"
        ),
        plannedCapabilitiesEn = listOf(
            "Categorize store operating expenses per branch",
            "Feed actual expenses into Dashboard & P&L reports",
            "Attach receipt evidence with offline sync support"
        )
    ),
    REPORTS(
        id = "reports",
        group = ModuleGroup.FINANCE_ADMIN,
        titleTh = "Reports / รายงาน",
        titleEn = "Reports",
        phaseLabel = "Phase 5",
        status = ModuleStatus.ACTIVE,
        summaryTh = "รายงานยอดขาย กำไร-ต้นทุน สต็อก พนักงาน ภาษี และส่งออก Excel/PDF",
        summaryEn = "Sales, profit/cost, stock, staff & tax reports with Excel/PDF export",
        plannedCapabilitiesTh = listOf(
            "รายงานยอดขาย กำไรขั้นต้น รายรับ-รายจ่าย และภาษีมูลค่าเพิ่ม",
            "รายงานสินค้า/เมนูขายดี วัตถุดิบคงคลัง และผลงานพนักงาน",
            "เลือกช่วงวันที่ได้อิสระ และส่งออกไฟล์ CSV/Excel หรือ PDF"
        ),
        plannedCapabilitiesEn = listOf(
            "Sales, gross profit, cashflow, and VAT tax reports",
            "Best-selling menu/product, stock valuation, and staff reports",
            "Custom date range filtering and CSV/Excel/PDF export"
        )
    ),
    PERMISSIONS(
        id = "permissions",
        group = ModuleGroup.FINANCE_ADMIN,
        titleTh = "Permissions / กำหนดสิทธิ์",
        titleEn = "Permissions & RBAC",
        phaseLabel = "Phase 6",
        status = ModuleStatus.ACTIVE,
        summaryTh = "กำหนดบทบาท (Owner, Manager, Cashier, Chef) และสิทธิ์รายโมดูล",
        summaryEn = "Role-Based Access Control across modules and multi-store branches",
        plannedCapabilitiesTh = listOf(
            "กำหนดสิทธิ์ตามบทบาทและสาขา (store_id) ป้องกันการแก้ไขสิทธิ์จากฝั่ง Client",
            "บังคับตรวจสอบสิทธิ์บน Server Rules ก่อนดำเนินการคำสั่งสำคัญ",
            "ป้องกันข้อมูลรั่วข้ามร้านค้า (Tenant Isolation)"
        ),
        plannedCapabilitiesEn = listOf(
            "Store-scoped role assignment with server-enforced rules",
            "Prevent client-side privilege escalation",
            "Strict multi-tenant isolation across stores"
        )
    ),
    AUDIT_LOGS(
        id = "audit_logs",
        group = ModuleGroup.FINANCE_ADMIN,
        titleTh = "Audit Logs / ประวัติการทำงาน",
        titleEn = "Audit Logs",
        phaseLabel = "Phase 6",
        status = ModuleStatus.ACTIVE,
        summaryTh = "บันทึกทุกการเปลี่ยนแปลงสำคัญแบบแก้ไขย้อนหลังไม่ได้ (Immutable)",
        summaryEn = "Immutable trail of sensitive store actions, voids, and role edits",
        plannedCapabilitiesTh = listOf(
            "บันทึกการแก้ไขราคา ยกเลิกบิล ปรับสต็อก และเปลี่ยนสิทธิ์",
            "ระบุผู้ดำเนินการ เวลาจาก Server และรายละเอียดก่อน-หลัง",
            "ห้ามลบหรือแก้ไขประวัติจากฝั่ง Client"
        ),
        plannedCapabilitiesEn = listOf(
            "Log price changes, bill voids, stock adjustments, and role changes",
            "Capture actor UID, server timestamp, and before/after diffs",
            "Append-only immutable audit trail"
        )
    ),
    SETTINGS(
        id = "settings",
        group = ModuleGroup.FINANCE_ADMIN,
        titleTh = "Settings / ตั้งค่าร้านค้า",
        titleEn = "Store Settings",
        phaseLabel = "Phase 1",
        status = ModuleStatus.ACTIVE,
        summaryTh = "ตั้งค่าร้านค้า ภาษา ไทย/อังกฤษ ค่าเริ่มต้น GP/VAT การซิงก์คลาวด์ และ PDF",
        summaryEn = "Store defaults (GP/VAT/Overhead/FC), TH/EN language, cloud sync & PDF",
        plannedCapabilitiesTh = listOf(
            "ตั้งค่า GP เดลิเวอรี, VAT, Overhead % และเป้า Food Cost %",
            "สลับภาษา ไทย / English และจัดการซิงก์ข้อมูลคลาวด์",
            "ส่งออกใบสรุปสูตรมาตรฐาน PDF และออกจากระบบอย่างปลอดภัย"
        ),
        plannedCapabilitiesEn = listOf(
            "Configure default Delivery GP, VAT, Overhead %, and Target FC %",
            "Switch Thai / English language and trigger two-way cloud sync",
            "Export standard recipe PDF sheets and sign out securely"
        )
    );

    fun title(language: AppLanguage): String = when (language) {
        AppLanguage.TH -> titleTh
        AppLanguage.EN -> titleEn
    }

    fun summary(language: AppLanguage): String = when (language) {
        AppLanguage.TH -> summaryTh
        AppLanguage.EN -> summaryEn
    }

    fun capabilities(language: AppLanguage): List<String> = when (language) {
        AppLanguage.TH -> plannedCapabilitiesTh
        AppLanguage.EN -> plannedCapabilitiesEn
    }
}
