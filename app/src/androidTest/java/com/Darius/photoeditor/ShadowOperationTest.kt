package com.Darius.photoeditor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.Darius.photoeditor.models.operations.ShadowOperation
import com.Darius.photoeditor.utils.AppLogger
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader

@RunWith(AndroidJUnit4::class)
class ShadowOperationTest {
    @Before
    fun setup() {
        OpenCVLoader.initLocal()
    }

    @Test
    fun shadowIncrease() {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(0, 0, Color.rgb(200, 200, 200))
        bitmap.setPixel(1, 1, Color.rgb(150, 150, 150))
        bitmap.setPixel(0, 1, Color.rgb(100, 100, 100))
        bitmap.setPixel(1, 0, Color.rgb(50, 50, 50))

        val result = ShadowOperation(50.0).apply(bitmap)

//        val pixel = result.getPixel(0, 0)
//        AppLogger.d("Result pixel (0,0): R=${Color.red(pixel)} G=${Color.green(pixel)} B=${Color.blue(pixel)}")
//        val pixel2 = result.getPixel(1, 1)
//        AppLogger.d("Result pixel (1,1): R=${Color.red(pixel2)} G=${Color.green(pixel2)} B=${Color.blue(pixel2)}")
//        val pixel3 = result.getPixel(0, 1)
//        AppLogger.d("Result pixel (0,1): R=${Color.red(pixel3)} G=${Color.green(pixel3)} B=${Color.blue(pixel3)}")
//        val pixel4 = result.getPixel(1, 0)
//        AppLogger.d("Result pixel (1,0): R=${Color.red(pixel4)} G=${Color.green(pixel4)} B=${Color.blue(pixel4)}")

        assert(Color.red(result.getPixel(0, 0)) == 211)
        assert(Color.red(result.getPixel(1, 1)) == 171)
        assert(Color.red(result.getPixel(0, 1)) == 130)
        assert(Color.red(result.getPixel(1, 0)) == 90)

    }

    @Test
    fun shadowDecrease() {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(0, 0, Color.rgb(200, 200, 200))
        bitmap.setPixel(1, 1, Color.rgb(150, 150, 150))
        bitmap.setPixel(0, 1, Color.rgb(100, 100, 100))
        bitmap.setPixel(1, 0, Color.rgb(50, 50, 50))

        val result = ShadowOperation(-50.0).apply(bitmap)

//        val pixel = result.getPixel(0, 0)
//        AppLogger.d("Result pixel (0,0): R=${Color.red(pixel)} G=${Color.green(pixel)} B=${Color.blue(pixel)}")
//        val pixel2 = result.getPixel(1, 1)
//        AppLogger.d("Result pixel (1,1): R=${Color.red(pixel2)} G=${Color.green(pixel2)} B=${Color.blue(pixel2)}")
//        val pixel3 = result.getPixel(0, 1)
//        AppLogger.d("Result pixel (0,1): R=${Color.red(pixel3)} G=${Color.green(pixel3)} B=${Color.blue(pixel3)}")
//        val pixel4 = result.getPixel(1, 0)
//        AppLogger.d("Result pixel (1,0): R=${Color.red(pixel4)} G=${Color.green(pixel4)} B=${Color.blue(pixel4)}")


        assert(Color.red(result.getPixel(0, 0)) == 189)
        assert(Color.red(result.getPixel(1, 1)) == 129)
        assert(Color.red(result.getPixel(0, 1)) == 70)
        assert(Color.red(result.getPixel(1, 0)) == 10)
    }
}