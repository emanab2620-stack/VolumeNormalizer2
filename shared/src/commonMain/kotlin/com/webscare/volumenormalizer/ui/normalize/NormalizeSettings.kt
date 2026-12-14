package com.webscare.volumenormalizer.ui.normalize

data class NormalizeSettings(
    val preset: NormalizePreset = NormalizePreset.Podcast,
    val targetLufs: Double = (NormalizePreset.Podcast.defaultTargetLufs ?: -16).toDouble(),
    val peakProtection: Boolean = true,
    val ceilingDbtp: Double = -1.0
) {
    fun withPreset(selected: NormalizePreset): NormalizeSettings =
        copy(
            preset = selected,
            targetLufs = selected.defaultTargetLufs?.toDouble() ?: targetLufs
        )

    fun withTarget(newTarget: Double): NormalizeSettings =
        if (newTarget == targetLufs) this
        else copy(targetLufs = newTarget, preset = NormalizePreset.Custom)
}