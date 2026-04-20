package com.Darius.photoeditor.models

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Filter
import androidx.compose.ui.graphics.vector.ImageVector

enum class TabType(val displayName: String, val displayIcon: ImageVector) {
    CROP("Crop", Icons.Default.Crop),
    EDITS("Edits", Icons.Default.Edit),
    FILTERS("Filters", Icons.Default.Filter)
}