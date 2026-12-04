package com.enil.logez.feature.workout.finish.share

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.enil.logez.R
import com.enil.logez.core.designsystem.Spacing
import com.enil.logez.core.domain.model.ShareBackground
import com.enil.logez.core.domain.model.ShareCustomization
import com.enil.logez.core.domain.model.ShareDetail
import com.enil.logez.core.domain.model.ShareMetric
import com.enil.logez.core.domain.model.ShareTemplate
import com.enil.logez.core.domain.model.ShareTemplateChoice
import com.enil.logez.core.domain.model.ShareTemplateRegistry
import com.enil.logez.core.domain.model.ShareTextTone
import com.enil.logez.core.domain.model.WorkoutKind
import com.enil.logez.core.domain.model.usesTextTone
import com.enil.logez.core.domain.model.withBackground
import com.enil.logez.core.domain.model.withDetailToggled
import com.enil.logez.core.domain.model.withMetricToggled
import com.enil.logez.core.domain.model.withNumberMetric
import com.enil.logez.core.domain.model.withTextTone

internal const val SHARE_CUSTOMIZATION_RESET_TAG = "share_customization_reset"

internal fun shareBackgroundTag(background: ShareBackground) = "share_bg_${background.name}"

internal fun shareToneTag(tone: ShareTextTone) = "share_tone_${tone.name}"

internal fun shareMetricTag(metric: ShareMetric) = "share_metric_${metric.name}"

internal fun shareDetailTag(detail: ShareDetail) = "share_detail_${detail.name}"

internal fun shareNumberTag(metric: ShareMetric) = "share_number_${metric.name}"

/**
 * W4-02: the Share editor's customization controls. Only the options the mock designs show:
 * background (Dark, Lime, Light, Clear), text tone (Clear only), which metrics and details the card
 * shows, and, for the Number template, which metric is the big number. Every change goes straight
 * to [onCustomize], so the card above previews it live, and [onReset] restores the defaults.
 */
@Composable
internal fun ShareCustomizationControls(
    kind: WorkoutKind,
    choice: ShareTemplateChoice,
    onCustomize: (ShareCustomization) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    /** W5-01: a background photo is in use, so the text colour matters whatever the ground is. */
    hasPhoto: Boolean = false,
) {
    val customization = choice.customization
    val isDefault = customization == ShareTemplateRegistry.defaultChoice(kind).customization
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ChipSection(R.string.share_custom_background) {
            ShareBackground.entries.forEach { background ->
                FilterChip(
                    selected = customization.background == background,
                    onClick = { onCustomize(customization.withBackground(background)) },
                    label = { Text(stringResource(background.labelRes())) },
                    modifier = Modifier.testTag(shareBackgroundTag(background)),
                )
            }
        }

        if (customization.background.usesTextTone() || hasPhoto) {
            ChipSection(R.string.share_custom_text) {
                ShareTextTone.entries.forEach { tone ->
                    FilterChip(
                        selected = customization.textTone == tone,
                        onClick = { onCustomize(customization.withTextTone(tone)) },
                        label = { Text(stringResource(tone.labelRes())) },
                        modifier = Modifier.testTag(shareToneTag(tone)),
                    )
                }
            }
        }

        ChipSection(R.string.share_custom_show) {
            ShareMetric.forKind(kind).forEach { metric ->
                FilterChip(
                    selected = metric in customization.metrics,
                    onClick = { onCustomize(customization.withMetricToggled(metric)) },
                    label = { Text(stringResource(metric.labelRes())) },
                    modifier = Modifier.testTag(shareMetricTag(metric)),
                )
            }
        }

        ChipSection(R.string.share_custom_details) {
            ShareDetail.forKind(kind).forEach { detail ->
                FilterChip(
                    selected = detail in customization.details,
                    onClick = { onCustomize(customization.withDetailToggled(detail)) },
                    label = { Text(stringResource(detail.labelRes())) },
                    modifier = Modifier.testTag(shareDetailTag(detail)),
                )
            }
        }

        if (choice.template == ShareTemplate.NUMBER) {
            ChipSection(R.string.share_custom_number) {
                ShareMetric.forKind(kind).forEach { metric ->
                    FilterChip(
                        selected = customization.numberMetric == metric,
                        onClick = { onCustomize(customization.withNumberMetric(metric)) },
                        label = { Text(stringResource(metric.labelRes())) },
                        modifier = Modifier.testTag(shareNumberTag(metric)),
                    )
                }
            }
        }

        TextButton(
            onClick = onReset,
            enabled = !isDefault,
            modifier = Modifier.testTag(SHARE_CUSTOMIZATION_RESET_TAG),
        ) {
            Text(stringResource(R.string.share_custom_reset))
        }
    }
}

@Composable
private fun ChipSection(
    @StringRes titleRes: Int,
    chips: @Composable () -> Unit,
) {
    Text(
        stringResource(titleRes),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Spacing.xs),
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        chips()
    }
}

@StringRes
private fun ShareBackground.labelRes(): Int =
    when (this) {
        ShareBackground.DARK -> R.string.share_bg_dark
        ShareBackground.LIME -> R.string.share_bg_lime
        ShareBackground.LIGHT -> R.string.share_bg_light
        ShareBackground.CLEAR -> R.string.share_bg_clear
    }

@StringRes
private fun ShareTextTone.labelRes(): Int =
    when (this) {
        ShareTextTone.LIGHT -> R.string.share_tone_light
        ShareTextTone.DARK -> R.string.share_tone_dark
    }

@StringRes
private fun ShareMetric.labelRes(): Int =
    when (this) {
        ShareMetric.VOLUME -> R.string.summary_volume
        ShareMetric.TIME -> R.string.summary_duration
        ShareMetric.SETS -> R.string.summary_sets
        ShareMetric.REPS -> R.string.summary_reps
        ShareMetric.DISTANCE -> R.string.summary_distance
        ShareMetric.PACE -> R.string.share_metric_pace
        ShareMetric.AVG_BPM -> R.string.share_card_avg_bpm
    }

@StringRes
private fun ShareDetail.labelRes(): Int =
    when (this) {
        ShareDetail.DATE -> R.string.share_detail_date
        ShareDetail.START_TIME -> R.string.share_detail_start_time
        ShareDetail.RECORDS -> R.string.share_detail_records
        ShareDetail.EXERCISES -> R.string.share_detail_exercises
        ShareDetail.LOGEZ_MARK -> R.string.share_detail_logez_mark
        ShareDetail.HIDE_ROUTE_ENDS -> R.string.share_detail_hide_route_ends
    }
