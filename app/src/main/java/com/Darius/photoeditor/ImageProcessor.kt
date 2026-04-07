package com.Darius.photoeditor

import android.graphics.Bitmap

object ImageProcessor {
    fun applyAdjustments(original: Bitmap, adjustments: Map<OperationType, Float>): Bitmap {
        var result = original.copy(original.config ?: Bitmap.Config.ARGB_8888, true)
        adjustments[OperationType.BRIGHTNESS]?.let {
            result = BrightnessOperation(it.toDouble()).apply(result)
        }
        return result
    }
}