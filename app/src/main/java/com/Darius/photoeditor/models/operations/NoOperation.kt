package com.Darius.photoeditor.models.operations

import android.graphics.Bitmap

class NoOperation : EditOperation {
    override fun apply(bitmap: Bitmap) : Bitmap {
        return bitmap
    }
}