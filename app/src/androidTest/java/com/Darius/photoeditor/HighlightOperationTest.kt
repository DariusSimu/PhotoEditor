package com.Darius.photoeditor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.get
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.Darius.photoeditor.models.operations.HighlightOperation
import com.Darius.photoeditor.utils.AppLogger
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader

@RunWith(AndroidJUnit4::class)
class HighlightOperationTest {
    @Before
    fun setup() {
        OpenCVLoader.initLocal()
    }

    @Test
    fun highlightIncrease() {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(0, 0, Color.rgb(200, 200, 200))
        bitmap.setPixel(1, 1, Color.rgb(150, 150, 150))
        bitmap.setPixel(0, 1, Color.rgb(100, 100, 100))
        bitmap.setPixel(1, 0, Color.rgb(50, 50, 50))

        val result = HighlightOperation(50.0).apply(bitmap)

//        val pixel = result.getPixel(0, 0)
//        AppLogger.d("Result pixel (0,0): R=${Color.red(pixel)} G=${Color.green(pixel)} B=${Color.blue(pixel)}")
//        val pixel2 = result.getPixel(1, 1)
//        AppLogger.d("Result pixel (1,1): R=${Color.red(pixel2)} G=${Color.green(pixel2)} B=${Color.blue(pixel2)}")
//        val pixel3 = result.getPixel(0, 1)
//        AppLogger.d("Result pixel (0,1): R=${Color.red(pixel3)} G=${Color.green(pixel3)} B=${Color.blue(pixel3)}")
//        val pixel4 = result.getPixel(1, 0)
//        AppLogger.d("Result pixel (1,0): R=${Color.red(pixel4)} G=${Color.green(pixel4)} B=${Color.blue(pixel4)}")

        assert(Color.red(result.getPixel(0, 0)) == 239)
        assert(Color.red(result.getPixel(1, 1)) == 179)
        assert(Color.red(result.getPixel(0, 1)) == 120)
        assert(Color.red(result.getPixel(1, 0)) == 60)

    }

    @Test
    fun highlightDecrease() {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(0, 0, Color.rgb(255, 255, 255))
        bitmap.setPixel(1, 1, Color.rgb(150, 150, 150))
        bitmap.setPixel(0, 1, Color.rgb(100, 100, 100))
        bitmap.setPixel(1, 0, Color.rgb(50, 50, 50))

        val result = HighlightOperation(-50.0).apply(bitmap)

//        val pixel = result.getPixel(0, 0)
//        AppLogger.d("Result pixel (0,0): R=${Color.red(pixel)} G=${Color.green(pixel)} B=${Color.blue(pixel)}")
//        val pixel2 = result.getPixel(1, 1)
//        AppLogger.d("Result pixel (1,1): R=${Color.red(pixel2)} G=${Color.green(pixel2)} B=${Color.blue(pixel2)}")
//        val pixel3 = result.getPixel(0, 1)
//        AppLogger.d("Result pixel (0,1): R=${Color.red(pixel3)} G=${Color.green(pixel3)} B=${Color.blue(pixel3)}")
//        val pixel4 = result.getPixel(1, 0)
//        AppLogger.d("Result pixel (1,0): R=${Color.red(pixel4)} G=${Color.green(pixel4)} B=${Color.blue(pixel4)}")


        assert(Color.red(result.getPixel(0, 0)) == 205)
        assert(Color.red(result.getPixel(1, 1)) == 121)
        assert(Color.red(result.getPixel(0, 1)) == 80)
        assert(Color.red(result.getPixel(1, 0)) == 40)
    }
}