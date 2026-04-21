package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap
import com.Darius.photoeditor.utils.AppLogger
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc
import kotlin.math.abs

class TemperatureOperation(private val value: Double) : EditOperation {
    override fun apply(bitmap: Bitmap): Bitmap {
        //AppLogger.d("TemperatureOperation: input bitmap hashCode=${bitmap.hashCode()}, value=$value")
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val bgr = Mat()
        val lab = Mat()
        val result = Mat()

        Imgproc.cvtColor(src, bgr, Imgproc.COLOR_RGBA2BGR)
        Imgproc.cvtColor(bgr, lab, Imgproc.COLOR_BGR2Lab)

        val channels = mutableListOf<Mat>()
        Core.split(lab, channels)
        val bChannel = channels[2].clone()
        val adjustment = Mat(bChannel.size(), bChannel.type(), Scalar(abs(value)))

        if (value >= 0) {
            Core.add(bChannel, adjustment, bChannel)
        }
        else {
            Core.subtract(bChannel, adjustment, bChannel)
        }
        Core.merge(listOf(channels[0], channels[1], bChannel), lab)

        Imgproc.cvtColor(lab, result, Imgproc.COLOR_Lab2BGR)
        Imgproc.cvtColor(result, result, Imgproc.COLOR_BGR2RGBA)

        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        bgr.release()
        lab.release()
        bChannel.release()
        adjustment.release()
        result.release()

        return resultBitamp
    }
}