package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap
import com.Darius.photoeditor.utils.AppLogger
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

class SharpnessOperation(private val value: Double) : EditOperation {
    override fun apply(bitmap: Bitmap): Bitmap {
        //AppLogger.d("BlurOperation: input bitmap hashCode=${bitmap.hashCode()}, value=$value")
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val result = Mat()
        val blurred = Mat()
        val edges = Mat()
        val kernelSize = 5
        Imgproc.GaussianBlur(src, blurred, Size(kernelSize.toDouble(), kernelSize.toDouble()), 0.0)
        Core.subtract(src, blurred, edges)
        Core.addWeighted(src, 1.0, edges, (value / 10), 0.0, result)

        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        blurred.release()
        edges.release()
        result.release()

        return resultBitamp
    }
}