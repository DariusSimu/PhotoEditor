package com.Darius.photoeditor

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Scalar

class BrightnessOperation(private val value: Double) : EditOperation {
    override fun apply(bitmap: Bitmap): Bitmap {
        AppLogger.d("BrightnessOperation: input bitmap hashCode=${bitmap.hashCode()}, value=$value")
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val result = Mat()
        if (value >= 0) {
            Core.add(src, Scalar(value, value, value, 0.0), result)
        }
        else {
            Core.subtract(src, Scalar(-value, -value, -value, 0.0), result)
        }

        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        result.release()

        AppLogger.d("BrightnessOperation applied with value: $value")
        return resultBitamp
    }
}