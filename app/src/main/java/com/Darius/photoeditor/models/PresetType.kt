package com.Darius.photoeditor.models

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Filter1
import androidx.compose.material.icons.filled.Filter2
import androidx.compose.material.icons.filled.Filter3
import androidx.compose.ui.graphics.vector.ImageVector
import com.Darius.photoeditor.models.operations.OperationType

enum class PresetType(val displayName: String, val displayIcon: ImageVector, val adjustments: Map<OperationType, Float>) {
    WARM(
        displayName = "Warm",
        displayIcon = Icons.Default.Filter1,
        adjustments = mapOf(
            OperationType.TEMPERATURE to 40f,
            OperationType.SATURATION to 20f,
            OperationType.EXPOSURE to 10f
        )
    ),
    COOL(
        displayName = "Cool",
        displayIcon = Icons.Default.Filter2,
        adjustments = mapOf(
            OperationType.TEMPERATURE to -40f,
            OperationType.SATURATION to 20f,
            OperationType.SHADOW to 15f
        )
    ),
    DRAMATIC(
        displayName = "Dramatic",
        displayIcon = Icons.Default.Filter3,
        adjustments = mapOf(
            OperationType.CONTRAST to 50f,
            OperationType.SATURATION to 30f,
            OperationType.SHADOW to -20f,
            OperationType.HIGHLIGHT to 20f
        )
    )
}