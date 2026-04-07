package com.Darius.photoeditor

import android.graphics.Bitmap

data class EditorSnapshot(
    val bitmap: Bitmap,
    val adjustments: Map<OperationType, Float>
)
