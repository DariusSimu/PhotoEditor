package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap
import com.Darius.photoeditor.utils.AppLogger
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.math.acos

class TintOperation(private val value: Double) : EditOperation {
    override fun apply(bitmap: Bitmap): Bitmap {
        //AppLogger.d("TintOperation: input bitmap hashCode=${bitmap.hashCode()}, value=$value")
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val bgr = Mat()
        val lab = Mat()
        val result = Mat()

        Imgproc.cvtColor(src, bgr, Imgproc.COLOR_RGBA2BGR)
        Imgproc.cvtColor(bgr, lab, Imgproc.COLOR_BGR2Lab)

        val channels = mutableListOf<Mat>()
        Core.split(lab, channels)
        val aChannel = channels[1].clone()
        val adjustment = Mat(aChannel.size(), aChannel.type(), Scalar(abs(value)))

        if (value >= 0) {
            Core.add(aChannel, adjustment, aChannel)
        }
        else {
            Core.subtract(aChannel, adjustment, aChannel)
        }
        Core.merge(listOf(channels[0], aChannel, channels[2]), lab)

        Imgproc.cvtColor(lab, result, Imgproc.COLOR_Lab2BGR)
        Imgproc.cvtColor(result, result, Imgproc.COLOR_BGR2RGBA)

        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        bgr.release()
        lab.release()
        aChannel.release()
        adjustment.release()
        result.release()

        return resultBitamp
    }
}