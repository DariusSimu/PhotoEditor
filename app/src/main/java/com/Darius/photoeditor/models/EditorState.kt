package com.Darius.photoeditor.models

import android.graphics.Bitmap
import com.Darius.photoeditor.models.operations.OperationType

data class EditorState(
    val currentBitmap: Bitmap?,
    val currentOperationType: OperationType?,
    val activeTab: TabType?,
    val sliderValue: Float,
    val buttonState: Map<ButtonType, Boolean>
)