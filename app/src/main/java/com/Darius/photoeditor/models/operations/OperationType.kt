package com.Darius.photoeditor.models.operations

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Deblur
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class OperationType(val displayName: String, val displayIcon: ImageVector, val operation: (Float) -> EditOperation) {
    BRIGHTNESS("Brightness", Icons.Default.WbSunny, { BrightnessOperation(it.toDouble()) }),
    EXPOSURE("Exposure", Icons.Default.Exposure, { ExposureOperation(it.toDouble()) }),
    CONTRAST("Contrast", Icons.Default.Contrast, { ContrastOperation(it.toDouble()) }),
    HIGHLIGHT("Highlight", Icons.Default.Highlight, { HighlightOperation(it.toDouble()) }),
    SHADOW("Shadow", Icons.Default.Circle, { ShadowOperation(it.toDouble()) }),
    SATURATION("Saturation",Icons.Default.Colorize, { SaturationOperation(it.toDouble()) }),
    TINT("Tint", Icons.Default.WaterDrop, { TintOperation(it.toDouble()) }),
    TEMPERATURE("Temperature", Icons.Default.Thermostat, { TemperatureOperation(it.toDouble()) }),
    SHARPNESS("Sharpness", Icons.Default.Diamond, { SharpnessOperation(it.toDouble()) }),
    BLUR("Blur", Icons.Default.Deblur, { BlurOperation(it.toDouble()) })
}