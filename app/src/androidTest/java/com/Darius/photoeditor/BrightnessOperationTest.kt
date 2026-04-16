package com.Darius.photoeditor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.Darius.photoeditor.models.operations.BrightnessOperation
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader

@RunWith(AndroidJUnit4::class)
class BrightnessOperationTest {
    @Before
    fun setup() {
        OpenCVLoader.initLocal()
    }

    @Test
    fun brightnessIncrease_brightensPixels() {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(0, 0, Color.rgb(100, 100, 100))
        val result = BrightnessOperation(50.0).apply(bitmap)
        val pixel = result.getPixel(0, 0)
        assert(Color.red(pixel) == 150)
    }

    @Test
    fun brightnessDecrease_darkensPixels() {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        bitmap.setPixel(0, 0, Color.rgb(100, 100, 100))
        val result = BrightnessOperation(-50.0).apply(bitmap)
        val pixel = result.getPixel(0, 0)
        assert(Color.red(pixel) == 50)
    }
}