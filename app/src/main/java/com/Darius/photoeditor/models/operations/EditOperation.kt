package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap

interface EditOperation {
    fun apply(bitmap: Bitmap): Bitmap
}