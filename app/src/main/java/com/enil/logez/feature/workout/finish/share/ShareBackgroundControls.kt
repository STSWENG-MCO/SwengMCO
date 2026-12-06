package com.enil.logez.feature.workout.finish.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.enil.logez.R
import com.enil.logez.core.designsystem.Spacing

internal const val SHARE_BACKGROUND_CHOOSE_TAG = "share_background_choose"
internal const val SHARE_BACKGROUND_REMOVE_TAG = "share_background_remove"

/**
 * W5-01: choose, replace or remove the background photo. Stateless: the picker itself is launched by
 * the caller, so this can be tested without an activity.
 *
 * @param appliesToTemplate whether the layout in use can draw a photo; when it cannot, a hint says
 * the photo is kept but this layout stays plain.
 */
@Composable
internal fun ShareBackgroundControls(
    hasPhoto: Boolean,
    appliesToTemplate: Boolean,
    failed: Boolean,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.share_background_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.padding(top = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            OutlinedButton(onClick = onChoose, modifier = Modifier.testTag(SHARE_BACKGROUND_CHOOSE_TAG)) {
                Text(stringResource(if (hasPhoto) R.string.share_background_replace else R.string.share_background_choose))
            }
            if (hasPhoto) {
                TextButton(onClick = onRemove, modifier = Modifier.testTag(SHARE_BACKGROUND_REMOVE_TAG)) {
                    Text(stringResource(R.string.share_background_remove))
                }
            }
        }
        if (failed) {
            Text(
                stringResource(R.string.share_background_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = Spacing.xs).semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else if (hasPhoto) {
            Text(
                stringResource(if (appliesToTemplate) R.string.share_background_covers else R.string.share_background_not_applied),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}
