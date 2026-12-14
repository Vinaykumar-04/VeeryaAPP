// File: app/src/main/java/com/example/ui/components/FreeVsProComparisonSection.kt
package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme

private sealed interface TierCell {
    data object Included : TierCell
    data object Unavailable : TierCell
    data class Badge(val label: String, val highlight: Boolean = false) : TierCell
}

private data class PlanComparisonRow(
    val feature: String,
    val detail: String,
    val free: TierCell,
    val pro: TierCell
)

private data class ComparisonCategory(
    val title: String,
    val rows: List<PlanComparisonRow>
)

private val comparisonCategories = listOf(
    ComparisonCategory(
        title = "CORE TRACKING",
        rows = listOf(
            PlanComparisonRow(
                feature = "Charya Habits & Streaks",
                detail = "Daily rituals, streak tracking & discipline heatmaps",
                free = TierCell.Included,
                pro = TierCell.Included
            ),
            PlanComparisonRow(
                feature = "Fuel Calorie & Macro Logging",
                detail = "Katch-McArdle targets & manual meal tracking",
                free = TierCell.Included,
                pro = TierCell.Included
            ),
            PlanComparisonRow(
                feature = "Train Workouts & Daily Steps",
                detail = "Active session logger, set memory & step goals",
                free = TierCell.Included,
                pro = TierCell.Included
            ),
            PlanComparisonRow(
                feature = "Wellness Check-Ins",
                detail = "Sleep bedtime logs, hydration litres & daily mood",
                free = TierCell.Included,
                pro = TierCell.Included
            )
        )
    ),
    ComparisonCategory(
        title = "AI & COACHING",
        rows = listOf(
            PlanComparisonRow(
                feature = "Fuel AI Macro Estimator",
                detail = "Instant meal portion & macro breakdown",
                free = TierCell.Badge("5 free"),
                pro = TierCell.Badge("Unlimited", highlight = true)
            ),
            PlanComparisonRow(
                feature = "AI Session & Split Builder",
                detail = "11-question personalized weekly split generator",
                free = TierCell.Badge("3 / day"),
                pro = TierCell.Badge("Unlimited", highlight = true)
            ),
            PlanComparisonRow(
                feature = "Training Discipline Modes",
                detail = "Calisthenics, Hypertrophy & Strength programming",
                free = TierCell.Badge("Core"),
                pro = TierCell.Badge("All 3", highlight = true)
            )
        )
    ),
    ComparisonCategory(
        title = "PERFORMANCE & RECOVERY",
        rows = listOf(
            PlanComparisonRow(
                feature = "3D Muscle Readiness Map",
                detail = "Weekly muscle load & recovery guidance",
                free = TierCell.Badge("Preview"),
                pro = TierCell.Badge("Full Map", highlight = true)
            ),
            PlanComparisonRow(
                feature = "Watch Sleep & Readiness",
                detail = "Health Connect wearables & daily Readiness Score",
                free = TierCell.Unavailable,
                pro = TierCell.Included
            ),
            PlanComparisonRow(
                feature = "PR Trophy Wall & Deep Insights",
                detail = "Automatic e1RM records & 7-day trend curves",
                free = TierCell.Unavailable,
                pro = TierCell.Included
            )
        )
    ),
    ComparisonCategory(
        title = "SYNC & PERSONALIZATION",
        rows = listOf(
            PlanComparisonRow(
                feature = "Data Sync & Backup",
                detail = "Cloud Firestore sync across sessions & reinstalls",
                free = TierCell.Badge("Local-first"),
                pro = TierCell.Badge("Cloud Sync", highlight = true)
            ),
            PlanComparisonRow(
                feature = "Themes, Glass & Tapasya Gold",
                detail = "Custom accent colors, glass optics & gold finish",
                free = TierCell.Badge("Default"),
                pro = TierCell.Badge("All Studios", highlight = true)
            ),
            PlanComparisonRow(
                feature = "Home Screen Widgets",
                detail = "Steps, Fuel, Hydration, Checklist & Priority Hub",
                free = TierCell.Badge("Basic"),
                pro = TierCell.Badge("All Widgets", highlight = true)
            )
        )
    )
)

@Composable
fun FreeVsProOverviewCards(
    proActive: Boolean,
    trialUsed: Boolean,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("free_vs_pro_overview_cards"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Veerya Free summary card
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(vc.surfaceElevated)
                .border(
                    BorderStroke(1.dp, if (!proActive) vc.foreground.copy(alpha = 0.28f) else vc.border),
                    RoundedCornerShape(18.dp)
                )
                .padding(14.dp)
                .testTag("comparison_free_summary_card"),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CORE PLAN",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    color = vc.muted,
                    fontWeight = FontWeight.Bold
                )
                if (!proActive) {
                    Text(
                        text = "CURRENT",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(vc.border)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Veerya Free",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground
            )
            Text(
                text = "₹0",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = vc.foreground
            )
            Text(
                text = "Free forever · Core habits, manual meals, workouts & 5 AI macro estimates.",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = vc.muted
            )
        }

        // Veerya Pro summary card
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            vc.accent.copy(alpha = if (vc.isDark) 0.22f else 0.12f),
                            vc.surfaceElevated
                        )
                    )
                )
                .border(
                    BorderStroke(1.3.dp, vc.accent.copy(alpha = 0.72f)),
                    RoundedCornerShape(18.dp)
                )
                .padding(14.dp)
                .testTag("comparison_pro_summary_card"),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "FULL EDGE",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        color = vc.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (proActive) {
                    Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = vc.onAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(vc.accent)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Veerya Pro",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground
            )
            Text(
                text = if (!trialUsed && !proActive) "From ₹42/mo" else "₹42/mo",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = vc.foreground
            )
            Text(
                text = "Unlimited AI macros & splits, Watch sync, Cloud backup & Tapasya Gold.",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = vc.muted
            )
        }
    }
}

@Composable
fun FreeVsProComparisonTable(
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(vc.surfaceElevated)
            .border(BorderStroke(1.dp, vc.border), cardShape)
            .testTag("free_vs_pro_comparison_table")
    ) {
        // Table Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(vc.accent.copy(alpha = if (vc.isDark) 0.14f else 0.09f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Free vs Veerya Pro",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                modifier = Modifier.weight(1.45f)
            )
            Text(
                text = "FREE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = vc.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(66.dp)
            )
            Text(
                text = "PRO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = vc.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(74.dp)
            )
        }

        comparisonCategories.forEachIndexed { catIndex, category ->
            if (catIndex > 0) {
                HorizontalDivider(thickness = 0.8.dp, color = vc.border)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(vc.background.copy(alpha = 0.75f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.Bold,
                    color = vc.muted
                )
            }

            category.rows.forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = vc.border.copy(alpha = 0.65f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.45f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = row.feature,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground
                        )
                        Text(
                            text = row.detail,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = vc.muted
                        )
                    }
                    Box(
                        modifier = Modifier.width(66.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TierCellBadge(cell = row.free, isProColumn = false)
                    }
                    Box(
                        modifier = Modifier.width(74.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TierCellBadge(cell = row.pro, isProColumn = true)
                    }
                }
            }
        }
    }
}

@Composable
fun FreeVsProTrustFooter(
    proActive: Boolean,
    onContinueFree: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(vc.surfaceElevated)
                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
                .padding(14.dp)
                .testTag("free_vs_pro_trust_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = vc.green,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Transparent & Risk-Free Pricing",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
            }
            val guarantees = listOf(
                "Final INR prices with zero hidden charges: ₹79/month, ₹499/year (Save 47%), ₹1,199 Lifetime, or ₹10 7-Day Pass.",
                "The ₹10 7-Day Pass is a one-time payment — it never auto-renews or auto-debits.",
                "Core tracking (Charya habits, manual meals, workouts, sleep & steps) remains free forever.",
                "Processed securely via Razorpay (UPI, Cards, Netbanking) and synced directly to your account."
            )
            guarantees.forEach { line ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = vc.green,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(13.dp)
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = vc.muted
                    )
                }
            }
        }

        if (!proActive) {
            Surface(
                onClick = onContinueFree,
                shape = RoundedCornerShape(14.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("paywall_continue_free_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue with Veerya Free (₹0)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun TierCellBadge(
    cell: TierCell,
    isProColumn: Boolean
) {
    val vc = VeeryaTheme.colors
    when (cell) {
        TierCell.Included -> {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isProColumn) vc.accent.copy(alpha = 0.18f)
                        else vc.green.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Included",
                    tint = if (isProColumn) vc.accent else vc.green,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        TierCell.Unavailable -> {
            Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = "Not included",
                tint = vc.muted.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
        is TierCell.Badge -> {
            val bg = if (cell.highlight) vc.accent.copy(alpha = 0.16f) else vc.border.copy(alpha = 0.45f)
            val fg = if (cell.highlight) vc.accent else vc.muted
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bg)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = cell.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    fontWeight = if (cell.highlight) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private const val VEERYA_SUPPORT_EMAIL = "vinayvadla2580@gmail.com"

private data class ProFaqItem(
    val question: String,
    val answer: String
)

private val proFaqs = listOf(
    ProFaqItem(
        question = "What stays free forever vs. Veerya Pro?",
        answer = "Charya habits, manual Fuel calorie/macro logging, Train workout & step tracking, and Wellness check-ins stay free forever — plus 5 free AI macro estimates and 3/day session builds. Veerya Pro unlocks unlimited AI estimates & splits, Watch sleep sync, 3D Muscle Readiness Map, PR Trophy Wall, Cloud sync, and Tapasya Gold themes."
    ),
    ProFaqItem(
        question = "Does the ₹10 7-Day Pass auto-renew?",
        answer = "No. The ₹10 7-Day Pass is a one-time pass with zero auto-debit. After 7 days, you can pick Monthly (₹79/mo), Annual (₹499/yr), Lifetime (₹1,199), or continue on Veerya Free."
    ),
    ProFaqItem(
        question = "How do Monthly, Annual, and Lifetime tiers work?",
        answer = "Monthly (₹79/month) gives full flexibility with cancel-anytime control. Annual (₹499/year — ₹42/mo) saves 47%. Lifetime (₹1,199 one-time) unlocks Veerya Pro permanently with no recurring charges."
    ),
    ProFaqItem(
        question = "How are payments and my personal data protected?",
        answer = "Core tracking works local-first on your device. Signed-in accounts sync securely over HTTPS/TLS to Cloud Firestore. Payments are processed by Razorpay (UPI, Cards, Netbanking) without storing raw payment credentials on our servers."
    ),
    ProFaqItem(
        question = "How do I request billing support, refunds, or data deletion?",
        answer = "Email us directly at $VEERYA_SUPPORT_EMAIL using the Support button below. Verified billing or data-deletion requests are handled within 7 business days."
    )
)

@Composable
fun VeeryaProFaqAndSupportSection(
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalVeeryaHaptics.current
    var expandedIndex by remember { mutableIntStateOf(0) }
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("paywall_faq_support_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Expandable FAQs Accordion
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(vc.surfaceElevated)
                .border(BorderStroke(1.dp, vc.border), cardShape)
                .testTag("paywall_faq_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(vc.background.copy(alpha = 0.7f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = null,
                    tint = vc.accent,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Frequently Asked Questions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
            }

            proFaqs.forEachIndexed { index, faq ->
                HorizontalDivider(thickness = 0.7.dp, color = vc.border.copy(alpha = 0.7f))
                val isExpanded = expandedIndex == index
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.select()
                            expandedIndex = if (isExpanded) -1 else index
                        }
                        .testTag("paywall_faq_item_$index")
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = faq.question,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse answer" else "Expand answer",
                            tint = if (isExpanded) vc.accent else vc.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = faq.answer,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp,
                            color = vc.muted,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Reachable Support Email Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(vc.surfaceElevated)
                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
                .padding(14.dp)
                .testTag("paywall_support_email_card"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(vc.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Questions? Reach Support Directly",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = VEERYA_SUPPORT_EMAIL,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.accent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse(
                                "mailto:$VEERYA_SUPPORT_EMAIL?subject=${Uri.encode("Veerya Pro Support")}"
                            )
                        }
                        val opened = runCatching {
                            context.startActivity(intent)
                        }.isSuccess
                        if (!opened) {
                            clipboardManager.setText(AnnotatedString(VEERYA_SUPPORT_EMAIL))
                            onShowMessage("No email app found · Copied $VEERYA_SUPPORT_EMAIL")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = vc.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("paywall_email_support_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = "Email support",
                            tint = vc.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Box(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Email Support",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.accent
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.select()
                        clipboardManager.setText(AnnotatedString(VEERYA_SUPPORT_EMAIL))
                        onShowMessage("Copied $VEERYA_SUPPORT_EMAIL")
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = vc.background,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("paywall_copy_support_email_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy support email",
                            tint = vc.muted,
                            modifier = Modifier.size(15.dp)
                        )
                        Box(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = vc.foreground
                        )
                    }
                }
            }
        }
    }
}
