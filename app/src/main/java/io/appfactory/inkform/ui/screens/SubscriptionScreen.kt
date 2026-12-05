package io.appfactory.inkform.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.BuildConfig
import io.appfactory.inkform.R
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.DistributionInfo
import io.appfactory.inkform.ui.SettingsLegalDocument
import io.appfactory.inkform.ui.SettingsUiState
import io.appfactory.inkform.ui.theme.TabularSpecTextStyle
import io.appfactory.inkform.ui.theme.highContrastBrassInk

private enum class BillingPlanOption(
    val title: String,
    val priceLabel: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY("Monthly", "$3.99 / mo", "Flexible monthly access", null),
    YEARLY("Yearly", "$24.99 / yr", "Best value for everyday paperwork", "Save 48%"),
    LIFETIME("Lifetime", "$49.99 once", "Pay once, keep offline Pro forever", "One-Time"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_title
                YEARLY -> R.string.plan_yearly_title
                LIFETIME -> R.string.plan_lifetime_title
            }

    @get:StringRes
    val priceLabelRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_price
                YEARLY -> R.string.plan_yearly_price
                LIFETIME -> R.string.plan_lifetime_price
            }

    @get:StringRes
    val subtitleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_subtitle
                YEARLY -> R.string.plan_yearly_subtitle
                LIFETIME -> R.string.plan_lifetime_subtitle
            }

    @get:StringRes
    val badgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.plan_yearly_badge
                LIFETIME -> R.string.plan_lifetime_badge
            }
}

private data class FeatureComparisonRow(
    @StringRes val featureRes: Int,
    @StringRes val freeLabelRes: Int,
    @StringRes val proLabelRes: Int,
)

private val comparisonRows =
    listOf(
        FeatureComparisonRow(R.string.comp_studio, R.string.comp_included, R.string.comp_included),
        FeatureComparisonRow(R.string.comp_sig_pad, R.string.comp_sig_wells, R.string.comp_sig_wells),
        FeatureComparisonRow(R.string.comp_scanner, R.string.comp_included, R.string.comp_included),
        FeatureComparisonRow(R.string.comp_watermarks, R.string.comp_included, R.string.comp_included),
        FeatureComparisonRow(R.string.comp_profiles, R.string.comp_profiles_free, R.string.comp_profiles_pro),
        FeatureComparisonRow(R.string.comp_vision, R.string.comp_vision_free, R.string.comp_vision_pro),
        FeatureComparisonRow(R.string.comp_batch, R.string.comp_dash, R.string.comp_included),
        FeatureComparisonRow(R.string.comp_biometric, R.string.comp_dash, R.string.comp_included),
    )

@Composable
fun SubscriptionScreen(
    settingsState: SettingsUiState,
    onBack: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenLegal: (SettingsLegalDocument) -> Unit,
    onReportStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPro = settingsState.tier == AppTier.PRO
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }

    Surface(
        modifier = modifier.fillMaxSize().testTag("subscription_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            SubscriptionTopBar(onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item { PlanStatusHeaderCard(isPro = isPro, isBillingLive = settingsState.isBillingLive) }
                item { FreeVsProComparisonCard() }
                if (!DistributionInfo.IS_FOSS) {
                    item {
                        PlanOptionsCard(
                            selectedPlan = selectedPlan,
                            onSelectPlan = { selectedPlan = it },
                        )
                    }
                }
                item {
                    SubscriptionActionsSection(
                        isPro = isPro,
                        isBillingLive = settingsState.isBillingLive,
                        selectedPlan = selectedPlan,
                        onToggleProPreview = onToggleProPreview,
                        onRestorePurchases = onRestorePurchases,
                        onManagePlaySubscription = { openPlaySubscriptions(context, onReportStatus) },
                    )
                }
                item { LegalLinksRow(onOpenLegal = onOpenLegal) }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_btn")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.auth_cd_back))
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.sub_title),
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlanStatusHeaderCard(
    isPro: Boolean,
    isBillingLive: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isPro) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
        border =
        BorderStroke(
            width = 1.dp,
            color =
            if (isPro) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            },
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isPro) Icons.Outlined.AutoAwesome else Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint =
                    if (isPro) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(if (isPro) R.string.sub_header_pro else R.string.free_plan_title),
                    style = MaterialTheme.typography.titleLarge,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
            }
            Text(
                text =
                stringResource(
                    when {
                        isPro -> R.string.sub_desc_pro
                        isBillingLive -> R.string.sub_desc_free_live
                        else -> R.string.sub_desc_free_preview
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                },
            )
        }
    }
}

@Composable
private fun FreeVsProComparisonCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.sub_comparison_title), style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.sub_col_capability),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.4f),
                )
                Text(
                    text = stringResource(R.string.sub_col_free),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.7f),
                )
                Text(
                    text = stringResource(R.string.sub_col_pro),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = highContrastBrassInk(),
                    modifier = Modifier.weight(0.8f),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            comparisonRows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(row.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1.4f).padding(end = 6.dp),
                    )
                    Text(
                        text = stringResource(row.freeLabelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.7f),
                    )
                    Text(
                        text = stringResource(row.proLabelRes),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                if (idx < comparisonRows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun PlanOptionsCard(
    selectedPlan: BillingPlanOption,
    onSelectPlan: (BillingPlanOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { plan ->
            PlanOptionItemCard(
                plan = plan,
                selected = plan == selectedPlan,
                onSelect = { onSelectPlan(plan) },
            )
        }
    }
}

@Composable
private fun PlanOptionItemCard(
    plan: BillingPlanOption,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border =
        BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleSmall)
                    plan.badgeRes?.let { badgeRes ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(plan.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(plan.priceLabelRes),
                style = TabularSpecTextStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
                color = MaterialTheme.colorScheme.primary,
            )
            if (selected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.sub_cd_selected_plan),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun SubscriptionActionsSection(
    isPro: Boolean,
    isBillingLive: Boolean,
    selectedPlan: BillingPlanOption,
    onToggleProPreview: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onManagePlaySubscription: () -> Unit,
) {
    val planTitle = stringResource(selectedPlan.titleRes)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if ((isBillingLive && !isPro) || BuildConfig.DEBUG) {
            Button(
                onClick = { onToggleProPreview(!isPro) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("subscription_upgrade_btn"),
            ) {
                Text(
                    text =
                    when {
                        isPro -> stringResource(R.string.sub_btn_switch_free)
                        DistributionInfo.IS_FOSS -> stringResource(R.string.sub_btn_enable_foss)
                        isBillingLive -> stringResource(R.string.sub_btn_continue_format, planTitle)
                        else -> stringResource(R.string.sub_btn_unlock_preview_format, planTitle)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!DistributionInfo.IS_FOSS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("subscription_restore_btn"),
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onManagePlaySubscription,
                    modifier = Modifier.weight(1.3f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.sub_btn_manage_play), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun LegalLinksRow(onOpenLegal: (SettingsLegalDocument) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = { onOpenLegal(SettingsLegalDocument.TERMS_OF_SERVICE) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.legal_terms_title))
        }
        Text("•", color = MaterialTheme.colorScheme.outline)
        TextButton(
            onClick = { onOpenLegal(SettingsLegalDocument.PRIVACY_POLICY) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.legal_privacy_title))
        }
    }
}

private fun openPlaySubscriptions(
    context: Context,
    onReportStatus: (String) -> Unit,
) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions"))
        context.startActivity(intent)
    }.onFailure {
        onReportStatus(context.getString(R.string.sub_play_manage_hint))
    }
}
