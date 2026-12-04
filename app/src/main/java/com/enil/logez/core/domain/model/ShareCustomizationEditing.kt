package com.enil.logez.core.domain.model

/**
 * W4-02: the small, pure edits the Share editor's controls make. Keeping them here (not inside the
 * composables) means the rules are unit-tested without a UI, and the controls only ever offer the
 * options the mock designs show: the four backgrounds, the two text tones, and the per-kind
 * metric and detail chips.
 */
fun ShareCustomization.withBackground(background: ShareBackground): ShareCustomization = copy(background = background)

fun ShareCustomization.withTextTone(tone: ShareTextTone): ShareCustomization = copy(textTone = tone)

fun ShareCustomization.withNumberMetric(metric: ShareMetric): ShareCustomization = copy(numberMetric = metric)

/** Adds the metric if it is off, removes it if it is on. */
fun ShareCustomization.withMetricToggled(metric: ShareMetric): ShareCustomization = copy(metrics = metrics.toggled(metric))

/** Adds the detail if it is off, removes it if it is on. */
fun ShareCustomization.withDetailToggled(detail: ShareDetail): ShareCustomization = copy(details = details.toggled(detail))

/**
 * Text tone only matters on the transparent (Clear) background, where the card sits on a photo.
 * Dark, Lime and Light each have one fixed readable ink, so the tone control is hidden for them:
 * every combination the user can pick keeps readable contrast.
 */
fun ShareBackground.usesTextTone(): Boolean = this == ShareBackground.CLEAR

/**
 * Reset action: puts every customization option back to its default for [kind] but keeps the
 * template the user picked, so tweaking colors and tapping Reset never switches the layout.
 */
fun ShareTemplateChoice.withDefaultCustomization(kind: WorkoutKind): ShareTemplateChoice = copy(customization = ShareTemplateRegistry.defaultChoice(kind).customization)

private fun <T> Set<T>.toggled(item: T): Set<T> = if (item in this) this - item else this + item
