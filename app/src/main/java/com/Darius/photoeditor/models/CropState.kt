package com.Darius.photoeditor.models

data class CropState(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val aspectRatio: AspectRatio?,
    val imageBounds: ImageBounds
)