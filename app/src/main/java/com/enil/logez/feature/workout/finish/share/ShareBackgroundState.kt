package com.enil.logez.feature.workout.finish.share

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

internal class ShareBackgroundState(
    val photo: ImageBitmap?,
    /** Copies the picked image in; the callback gets whether it worked. */
    val choose: (Uri, (Boolean) -> Unit) -> Unit,
    val remove: () -> Unit,
)

@Composable
internal fun rememberShareBackgroundState(): ShareBackgroundState {
    val context = LocalContext.current
    val controller =
        remember(context) {
            EntryPointAccessors
                .fromApplication(context.applicationContext, WorkoutShareEntryPoint::class.java)
                .shareBackgroundController()
        }
    val flow = remember(controller) { controller.photo() }
    val bitmap by flow.collectAsStateWithLifecycle(initialValue = null)
    // Wrapped once per bitmap, so the card is not redrawn on every recomposition.
    val photo = remember(bitmap) { bitmap?.asImageBitmap() }
    val scope = rememberCoroutineScope()
    return ShareBackgroundState(
        photo = photo,
        choose = { uri, onResult -> scope.launch { onResult(controller.choose(uri)) } },
        remove = { scope.launch { controller.remove() } },
    )
}
