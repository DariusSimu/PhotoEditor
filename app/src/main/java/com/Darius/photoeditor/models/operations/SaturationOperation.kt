package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap
import com.Darius.photoeditor.utils.AppLogger
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc
import kotlin.math.abs

class SaturationOperation(private val value: Double) : EditOperation {
    override fun apply(bitmap: Bitmap): Bitmap {
        //AppLogger.d("SaturationOperation: input bitmap hashCode=${bitmap.hashCode()}, value=$value")
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val bgr = Mat()
        val hsv = Mat()
        val result = Mat()

        Imgproc.cvtColor(src, bgr, Imgproc.COLOR_RGBA2BGR)
        Imgproc.cvtColor(bgr, hsv, Imgproc.COLOR_BGR2HSV)

        val channels = mutableListOf<Mat>()
        Core.split(hsv, channels)
        val sChannel = channels[1].clone()

        val adjustment = Mat(sChannel.size(), sChannel.type(), Scalar(abs(value)))
        if (value >= 0) {
            Core.add(sChannel, adjustment, sChannel)
        }
        else {
            Core.subtract(sChannel, adjustment, sChannel)
        }
        Core.merge(listOf(channels[0], sChannel, channels[2]), hsv)

        Imgproc.cvtColor(hsv, result, Imgproc.COLOR_HSV2BGR)
        Imgproc.cvtColor(result, result, Imgproc.COLOR_BGR2RGBA)

        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        bgr.release()
        hsv.release()
        sChannel.release()
        adjustment.release()
        result.release()

        return resultBitamp
    }
}