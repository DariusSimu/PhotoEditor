package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap
import com.Darius.photoeditor.utils.AppLogger
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc
import kotlin.math.abs

class ShadowOperation(private val value: Double) : EditOperation {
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
        val vChannel = channels[2].clone()

        val mask = vChannel.clone()
        val scaledAdjustment = Mat()
        val adjustment = Mat(vChannel.size(), vChannel.type(), Scalar(abs(value)))
        val invertedMask = Mat()
        Core.bitwise_not(mask, invertedMask)
        Core.multiply(adjustment, invertedMask, scaledAdjustment, 1.0/255.0)

        if (value >= 0) {
            Core.add(vChannel, scaledAdjustment, vChannel)
        }
        else {
            Core.subtract(vChannel, scaledAdjustment, vChannel)
        }
        Core.merge(listOf(channels[0], channels[1], vChannel), hsv)

        Imgproc.cvtColor(hsv, result, Imgproc.COLOR_HSV2BGR)
        Imgproc.cvtColor(result, result, Imgproc.COLOR_BGR2RGBA)

        val resultBitamp = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        Utils.matToBitmap(result, resultBitamp)

        src.release()
        bgr.release()
        hsv.release()
        vChannel.release()
        mask.release()
        invertedMask.release()
        adjustment.release()
        result.release()

        return resultBitamp
    }
}