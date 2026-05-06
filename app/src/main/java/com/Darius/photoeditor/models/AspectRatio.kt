package com.Darius.photoeditor.models

enum class AspectRatio(val displayName: String, val ratio: Float) {
    SQUARE("1:1", 1f),
    LANDSCAPE("4:3", 4f/3f),
    WIDESCREEN("16:9", 16f/9f),
    PORTRAIT("3:4", 3f/4f)
}