package com.Darius.photoeditor.models

import android.graphics.Bitmap
import com.Darius.photoeditor.models.operations.BrightnessOperation
import com.Darius.photoeditor.models.operations.OperationType

object ImageProcessor {
    fun applyAdjustments(original: Bitmap, adjustments: Map<OperationType, Float>): Bitmap {
        var result = original.copy(original.config ?: Bitmap.Config.ARGB_8888, true)
        for ((operationType, value) in adjustments) {
            if (value != 0f){
                result = operationType.operation(value).apply(result)
            }
        }
        return result
    }
}