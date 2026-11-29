package com.enil.logez.core.designsystem

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** W4-02: the summary's motion constants, kept together so the feel can be tuned in one place. */
object Motion {
    const val REVEAL_DURATION_MS = 320
    const val INDICATOR_DURATION_MS = 180

    /** How far a slide's content rises while it fades in. */
    val REVEAL_RISE = 16.dp

    /** What a page a full page away from the current one is drawn at. */
    const val PAGE_MIN_ALPHA = 0.55f
    const val PAGE_MIN_SCALE = 0.94f
}

/** Opacity of a page [distance] pages from the current one: 1 when settled, never below the floor. */
fun pageTransitionAlpha(distance: Float): Float = 1f - (1f - Motion.PAGE_MIN_ALPHA) * distance.coerceIn(0f, 1f)

/** Scale of a page [distance] pages from the current one: 1 when settled, never below the floor. */
fun pageTransitionScale(distance: Float): Float = 1f - (1f - Motion.PAGE_MIN_SCALE) * distance.coerceIn(0f, 1f)

/** [spec], or an instant change when the user has turned animations off. */
fun <T> motionSpec(
    reducedMotion: Boolean,
    spec: AnimationSpec<T>,
): AnimationSpec<T> = if (reducedMotion) snap() else spec

private fun animationsRemoved(resolver: ContentResolver): Boolean = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * True when the system's "Remove animations" / animator duration scale of 0 is on. Follows the
 * setting live, so turning it off while the app is open takes effect without a restart. Content
 * must stay fully usable when this is true: it only ever removes motion.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var reduced by remember { mutableStateOf(animationsRemoved(resolver)) }
    DisposableEffect(resolver) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reduced = animationsRemoved(resolver)
                }
            }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

/**
 * A fade-and-rise for whatever it is applied to, played once when this composition starts. It only
 * changes how the content is drawn (alpha and offset in the draw phase), so the content is already
 * laid out, readable by TalkBack and tappable while it plays. With reduced motion it is instant.
 */
@Composable
fun rememberRevealModifier(): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(Motion.REVEAL_DURATION_MS, easing = FastOutSlowInEasing))
        }
    }
    return Modifier.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * Motion.REVEAL_RISE.toPx()
    }
}
