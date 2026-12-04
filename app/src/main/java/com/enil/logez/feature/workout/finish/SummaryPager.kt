package com.enil.logez.feature.workout.finish

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.enil.logez.R
import com.enil.logez.core.designsystem.LogEzMono
import com.enil.logez.core.designsystem.Motion
import com.enil.logez.core.designsystem.Spacing
import com.enil.logez.core.designsystem.motionSpec
import com.enil.logez.core.designsystem.pageTransitionAlpha
import com.enil.logez.core.designsystem.pageTransitionScale
import com.enil.logez.core.designsystem.rememberReducedMotion
import com.enil.logez.core.designsystem.rememberRevealModifier
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val SUMMARY_PAGER_TAG = "summary_pager"
internal const val SUMMARY_PAGE_INDICATOR_TAG = "summary_page_indicator"
internal const val SUMMARY_PAGE_PREVIOUS_TAG = "summary_page_previous"
internal const val SUMMARY_PAGE_NEXT_TAG = "summary_page_next"

/**
 * W3-02a: the summary as a horizontal pager, one [SummarySlide] per page, with a page indicator
 * underneath. Compose Foundation's own pager, no third-party library.
 *
 * The current page lives in [rememberPagerState], which is saveable, so it survives rotation and
 * process recreation. Each slide fills the page and draws its own content; [slideContent] is
 * responsible for scrolling vertically when that content is taller than the page.
 */
@Composable
internal fun SummaryPager(
    slides: List<SummarySlide>,
    modifier: Modifier = Modifier,
    /**
     * W4-02: whether a slide gets the swipe transition and entrance reveal. A slide with a live map
     * says no: a map view is a surface that can't fade or scale with its page.
     */
    animateSlide: (SummarySlide) -> Boolean = { true },
    slideContent: @Composable (SummarySlide) -> Unit,
) {
    // pageCount is read lazily, so a slide that appears later (heart rate arriving from Health
    // Connect after Save) is picked up without resetting the page the user is on.
    val pagerState = rememberPagerState(initialPage = 0) { slides.size }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val current = pagerState.currentPage.coerceIn(0, slides.lastIndex)

    // Relative to where the pager is heading, so quick taps on Next move one slide each instead of
    // all aiming at the same one. With animations removed the jump is instant.
    fun goTo(page: Int) {
        val target = page.coerceIn(0, slides.lastIndex)
        scope.launch {
            if (reducedMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
        }
    }

    Column(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag(SUMMARY_PAGER_TAG),
            key = { page -> slides[page].name },
        ) { page ->
            val slide = slides[page]
            val animated = animateSlide(slide)
            // Draw-phase only: a pure function of the pager's own position, so it cannot be left
            // half-applied by a fast swipe, and it is exactly 1 on the settled page.
            val transition =
                if (animated && !reducedMotion) {
                    Modifier.graphicsLayer {
                        val distance = abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        alpha = pageTransitionAlpha(distance)
                        scaleX = pageTransitionScale(distance)
                        scaleY = pageTransitionScale(distance)
                    }
                } else {
                    Modifier
                }
            val reveal = if (animated) rememberRevealModifier() else Modifier
            Box(Modifier.fillMaxSize().then(transition).then(reveal)) { slideContent(slide) }
        }
        if (slides.size > 1) {
            PageIndicator(
                current = current,
                total = slides.size,
                onPrevious = { goTo(pagerState.targetPage - 1) },
                onNext = { goTo(pagerState.targetPage + 1) },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.xs),
            )
        }
    }
}

/**
 * W3-02b: previous/next buttons around the dots and "2 / 4". The dots and counter are one polite
 * live region with a single description, so TalkBack announces "Slide 2 of 4" when the page
 * changes and does not also read the visible counter. The buttons give a way to change slides
 * without a swipe. Hidden by the caller when there is only one slide, where it says nothing.
 *
 * W4-02: pages dim and shrink slightly while swiping and each slide fades in on first appearing,
 * all in the draw phase and skipped when the system has animations removed (see [Motion]).
 */
@Composable
private fun PageIndicator(
    current: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.summary_page_indicator_description, current + 1, total)
    val reducedMotion = rememberReducedMotion()
    val selectedColor = MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.outlineVariant
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onPrevious,
            enabled = current > 0,
            modifier = Modifier.testTag(SUMMARY_PAGE_PREVIOUS_TAG),
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.summary_page_previous),
            )
        }
        Row(
            modifier =
                Modifier.clearAndSetSemantics {
                    testTag = SUMMARY_PAGE_INDICATOR_TAG
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(total) { index ->
                val selected = index == current
                val dotSize by animateDpAsState(
                    targetValue = if (selected) 8.dp else 6.dp,
                    animationSpec = motionSpec(reducedMotion, tween(Motion.INDICATOR_DURATION_MS)),
                    label = "dotSize",
                )
                val dotColor by animateColorAsState(
                    targetValue = if (selected) selectedColor else idleColor,
                    animationSpec = motionSpec(reducedMotion, tween(Motion.INDICATOR_DURATION_MS)),
                    label = "dotColor",
                )
                Box(Modifier.size(dotSize).background(dotColor, CircleShape))
            }
            Text(
                stringResource(R.string.summary_page_indicator, current + 1, total),
                style = LogEzMono.dataSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Spacing.xs),
            )
        }
        IconButton(
            onClick = onNext,
            enabled = current < total - 1,
            modifier = Modifier.testTag(SUMMARY_PAGE_NEXT_TAG),
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.summary_page_next),
            )
        }
    }
}
