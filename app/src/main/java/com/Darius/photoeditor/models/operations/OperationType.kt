package com.Darius.photoeditor.models.operations

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Deblur
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class OperationType(val displayName: String, val displayIcon: ImageVector, val operation: (Float) -> EditOperation) {
    BRIGHTNESS("Brightness", Icons.Default.WbSunny, { BrightnessOperation(it.toDouble()) }),
    EXPOSURE("Exposure", Icons.Default.Exposure, { ExposureOperation(it.toDouble()) }),
    CONTRAST("Contrast", Icons.Default.Contrast, { NoOperation() }),
    HIGHLIGHT("Highlight", Icons.Default.Highlight, { NoOperation() }),
    SATURATION("Saturation",Icons.Default.Colorize, { NoOperation() }),
    COLOR("Color", Icons.Default.Colorize, { NoOperation() }),
    BLUR("Blur", Icons.Default.Deblur, { NoOperation() }),
    SHARPNESS("Sharpness", Icons.Default.Diamond, { NoOperation() })
}