package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap
import com.Darius.photoeditor.utils.AppLogger
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

class BlurOperation(private val value: Double) : EditOperation {
    override fun apply(bitmap: Bitmap): Bitmap {
        //AppLogger.d("BlurOperation: input bitmap hashCode=${bitmap.hashCode()}, value=$value")
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val result = Mat()
        val kernelSize = (value / 3).toInt() * 2 + 1
        Imgproc.GaussianBlur(src, result, Size(kernelSize.toDouble(), kernelSize.toDouble()), 0.0)


        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        result.release()

        return resultBitamp
    }
}