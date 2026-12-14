package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.RecommendedItemEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.BillingSku
import com.example.domain.model.BillingUiState
import com.example.domain.model.PlanEntitlements
import com.example.domain.model.PlanEntitlementsResolver
import com.example.domain.model.PlanFeatureMatrixRow
import com.example.domain.model.PlanTier
import com.example.domain.model.ReferralEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlanEntitlementsCard(
    entitlements: PlanEntitlements,
    mainMenuCount: Int,
    ingredientCount: Int,
    language: AppLanguage,
    onSelectSimulatedTier: (PlanTier) -> Unit,
    onPreviewBillingUpgrade: (BillingSku) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    billingState: BillingUiState = BillingUiState(),
    onRestorePurchases: () -> Unit = {}
) {
    val isThai = language == AppLanguage.TH
    val matrix = remember { PlanEntitlementsResolver.featureComparisonMatrix() }
    val bonusUntilLabel = remember(entitlements.bonusProUntilMillis) {
        if (entitlements.bonusProUntilMillis <= 0L) ""
        else SimpleDateFormat("dd MMM yy", Locale.getDefault()).format(Date(entitlements.bonusProUntilMillis))
    }

    val content: @Composable () -> Unit = {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompact = maxWidth < 520.dp
            val colWidth = if (isCompact) 44.dp else 72.dp
            val colGap = if (isCompact) 4.dp else 10.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (embedded) 0.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!embedded) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                if (isThai) "แพ็กเกจและสิทธิ์การใช้งาน" else "Plan & Full-Access Entitlements",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (isThai) "เปิดใช้งานเต็มระบบตามแพ็กเกจที่เลือก (ปราศจากโฆษณา)" else "Full access per selected tier (Ad-free)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${entitlements.effectiveTier.label(language)} (${entitlements.effectiveTier.shortPrice(language)})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                if (entitlements.isReferralProBonusActive) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (isThai) "กำลังใช้โบนัสแนะนำเพื่อน: ปลดล็อก โปร เต็มระบบถึง $bonusUntilLabel"
                            else "Referral Pro Bonus active until $bonusUntilLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                // Quota summary: Unlimited in supported modules
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    val catalogSummary = if (isThai) {
                        "สูตรอาหาร: $mainMenuCount (ไม่จำกัด)  •  วัตถุดิบ: $ingredientCount (ไม่จำกัด)"
                    } else {
                        "Recipes: $mainMenuCount (Unlimited)  •  Ingredients: $ingredientCount (Unlimited)"
                    }
                    Text(
                        text = catalogSummary,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Adaptive 4-Plan Selector (2x2 Grid on Mobile, 1x4 Row on Tablet/iPad/Desktop)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isThai) "เลือกแพ็กเกจ (ทดสอบสิทธิ์ / ดูรายละเอียด)" else "Select Plan Tier",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val tiers = PlanTier.entries
                    if (isCompact) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            tiers.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { tier ->
                                        PlanTierGridButton(
                                            tier = tier,
                                            selected = entitlements.baseTier == tier,
                                            language = language,
                                            onClick = { onSelectSimulatedTier(tier) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            tiers.forEach { tier ->
                                PlanTierGridButton(
                                    tier = tier,
                                    selected = entitlements.baseTier == tier,
                                    language = language,
                                    onClick = { onSelectSimulatedTier(tier) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }

                    // Active tier summary box
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${entitlements.effectiveTier.label(language)} (${entitlements.effectiveTier.priceLabel(language)}): ${entitlements.effectiveTier.summary(language)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Full-Access Comparison Matrix Table
                Text(
                    if (isThai) "ตารางเปรียบเทียบสิทธิ์ 4 แพ็กเกจ" else "4-Tier Permission Comparison",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Table Header (Plan names only for clean spacing; prices are shown on cards above)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(horizontal = if (isCompact) 10.dp else 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(colGap)
                        ) {
                            Text(
                                text = if (isThai) "สิทธิ์ / ฟีเจอร์" else "Feature",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            listOf(PlanTier.FREE, PlanTier.BASIC, PlanTier.PRO, PlanTier.LIFETIME).forEach { tier ->
                                Box(
                                    modifier = Modifier.width(colWidth),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tier.label(language),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isCompact) 11.sp else 12.sp,
                                            lineHeight = 16.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (entitlements.effectiveTier == tier) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        // Table Rows
                        matrix.forEachIndexed { index, row ->
                            PlanMatrixTableRow(
                                row = row,
                                language = language,
                                isCompact = isCompact,
                                colWidth = colWidth,
                                colGap = colGap,
                                shaded = index % 2 == 1
                            )
                            if (index < matrix.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                            }
                        }
                    }
                }

                // Responsive Google Play Billing Upgrade Entry Points
                if (isCompact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onPreviewBillingUpgrade(BillingSku.BASIC_MONTHLY) },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("billing_basic_monthly_button")
                            ) {
                                Text(
                                    if (isThai) "พื้นฐาน ฿179/ด." else "Basic ฿179/mo",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { onPreviewBillingUpgrade(BillingSku.PRO_MONTHLY) },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("billing_pro_monthly_button")
                            ) {
                                Text(
                                    if (isThai) "โปร ฿299/ด." else "Pro ฿299/mo",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = { onPreviewBillingUpgrade(BillingSku.LIFETIME_UNLOCK) },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("billing_lifetime_button")
                        ) {
                            Text(
                                if (isThai) "ซื้อขาดตลอดชีพ • ฿799 (จ่ายครั้งเดียว)" else "Lifetime Buyout • ฿799 (One-Time)",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onPreviewBillingUpgrade(BillingSku.BASIC_MONTHLY) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("billing_basic_monthly_button")
                        ) {
                            Text(
                                if (isThai) "พื้นฐาน ฿179/ด." else "Basic ฿179/mo",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                        FilledTonalButton(
                            onClick = { onPreviewBillingUpgrade(BillingSku.PRO_MONTHLY) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("billing_pro_monthly_button")
                        ) {
                            Text(
                                if (isThai) "โปร ฿299/ด." else "Pro ฿299/mo",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = { onPreviewBillingUpgrade(BillingSku.LIFETIME_UNLOCK) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("billing_lifetime_button")
                        ) {
                            Text(
                                if (isThai) "ตลอดชีพ ฿799 (จ่ายครั้งเดียว)" else "Lifetime ฿799 (One-time)",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (embedded) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    } else {
        LedgerCard(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun PlanTierGridButton(
    tier: PlanTier,
    selected: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .heightIn(min = 86.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag("plan_switch_${tier.wireValue}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tier.label(language),
                    style = MaterialTheme.typography.titleSmall.copy(lineHeight = 20.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = tier.shortPrice(language),
                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tier.tagline(language),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlanMatrixTableRow(
    row: PlanFeatureMatrixRow,
    language: AppLanguage,
    isCompact: Boolean,
    colWidth: androidx.compose.ui.unit.Dp,
    colGap: androidx.compose.ui.unit.Dp,
    shaded: Boolean
) {
    val isThai = language == AppLanguage.TH
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .background(
                if (shaded) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surface
            )
            .padding(horizontal = if (isCompact) 10.dp else 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(colGap)
    ) {
        Text(
            text = if (isThai) row.titleTh else row.titleEn,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = if (isCompact) 12.sp else 13.5.sp,
                lineHeight = 20.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        )
        listOf(row.freeAccess, row.basicAccess, row.proAccess, row.lifetimeAccess).forEach { unlocked ->
            Box(
                modifier = Modifier.width(colWidth),
                contentAlignment = Alignment.Center
            ) {
                if (unlocked) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Included",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isCompact) 17.dp else 19.dp)
                    )
                } else {
                    Text(
                        text = "—",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ReferralProgramCard(
    referralCode: String,
    referredBy: String,
    referralCount: Int,
    language: AppLanguage,
    onApplyReferralCode: (String) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val isThai = language == AppLanguage.TH
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var inputCode by remember { mutableStateOf("") }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (embedded) 0.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        if (isThai) "ระบบแนะนำเพื่อน (รับ Pro ฟรี 7 วัน)" else "Referral Program (7-Day Pro Bonus)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (isThai) "เชิญเพื่อนสำเร็จแล้ว $referralCount คน"
                        else "$referralCount successful invites",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            if (isThai) "รหัสแนะนำของคุณ" else "Your Referral Code",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = referralCode.ifBlank { "SM-GUEST1" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(referralCode)) },
                            modifier = Modifier.height(42.dp).testTag("referral_copy_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "คัดลอกรหัสแนะนำ", modifier = Modifier.size(16.dp))
                        }
                        FilledTonalButton(
                            onClick = {
                                val text = ReferralEngine.buildInviteShareText(referralCode, isThai)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, if (isThai) "แชร์รหัสแนะนำ" else "Share Referral Code"))
                            },
                            modifier = Modifier.height(42.dp).testTag("referral_share_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (isThai) "ชวนเพื่อน" else "Invite")
                        }
                    }
                }
            }

            if (referredBy.isNotBlank()) {
                Text(
                    text = if (isThai) "ใช้รหัสผู้แนะนำแล้ว: $referredBy" else "Redeemed invite code: $referredBy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputCode,
                        onValueChange = { inputCode = it.uppercase() },
                        label = { Text(if (isThai) "กรอกรหัสผู้แนะนำ (เช่น SM-A1B2C3)" else "Enter friend's referral code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("referral_redeem_input")
                    )
                    Button(
                        onClick = { onApplyReferralCode(inputCode) },
                        enabled = inputCode.isNotBlank(),
                        modifier = Modifier.height(52.dp).testTag("referral_redeem_button")
                    ) {
                        Text(if (isThai) "รับสิทธิ์" else "Redeem")
                    }
                }
            }
        }
    }

    if (embedded) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    } else {
        LedgerCard(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun RecommendedGearSection(
    items: List<RecommendedItemEntity>,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isThai = language == AppLanguage.TH
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(
                    if (isThai) "อุปกรณ์และตัวช่วยร้านค้าที่แนะนำ" else "Recommended Kitchen & POS Gear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (isThai) "คัดเฉพาะอุปกรณ์ช่วยคำนวณต้นทุนและงานหน้าร้าน (ไม่มีป๊อปอัปโฆษณา)"
                    else "Curated tools for accurate costing & POS (zero popups or ad banners)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items.forEach { gear ->
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                gear.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (gear.priceHint.isNotBlank()) {
                            Text(
                                gear.priceHint,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(gear.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        gear.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (gear.affiliateTag.isNotBlank()) "ref: ${gear.affiliateTag}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                val targetUri = buildTaggedUri(gear.externalUrl, gear.affiliateTag)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                                }
                            },
                            modifier = Modifier.height(40.dp).testTag("gear_open_${gear.id}")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (isThai) "ดูรายละเอียด" else "View Item")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecommendedGearDialog(
    items: List<RecommendedItemEntity>,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isThai = language == AppLanguage.TH
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isThai) "อุปกรณ์ที่แนะนำสำหรับร้านค้า" else "Recommended Shop Gear")
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    RecommendedGearSection(items = items, language = language)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isThai) "ปิด" else "Close")
            }
        }
    )
}

private fun buildTaggedUri(rawUrl: String, affiliateTag: String): Uri {
    val parsed = Uri.parse(rawUrl)
    return if (affiliateTag.isBlank()) {
        parsed
    } else {
        parsed.buildUpon().appendQueryParameter("utm_source", affiliateTag).build()
    }
}
