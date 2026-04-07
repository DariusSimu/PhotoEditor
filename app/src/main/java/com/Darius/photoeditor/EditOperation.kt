package com.Darius.photoeditor

import android.graphics.Bitmap

interface EditOperation {
    fun apply(bitmap: Bitmap): Bitmap
}