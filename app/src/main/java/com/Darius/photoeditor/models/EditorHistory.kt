package com.Darius.photoeditor.models

import android.graphics.Bitmap
import com.Darius.photoeditor.models.operations.OperationType
import com.Darius.photoeditor.utils.AppLogger

class EditorHistory {
    private val history = ArrayDeque<Map<OperationType, Float>>()
    private var currentIndex = -1
    var originalBitmap: Bitmap? = null
        private set

    fun initialize(bitmap: Bitmap) {
        AppLogger.d("EditorState initialized")
        history.clear()
        currentIndex = -1
        originalBitmap = bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, true)
        pushEdit(emptyMap())
    }

    fun reset() {
        AppLogger.d("EditorState reset")
        history.clear()
        currentIndex = -1
        originalBitmap = null
    }

    fun pushEdit(adjustments: Map<OperationType, Float>) {
        AppLogger.d("EditorState pushEdit: $adjustments")
        while (history.size > currentIndex + 1) {
            history.removeLast()
        }
        if (history.size == 5) {
            history.removeFirst()
            currentIndex--
        }
        history.addLast(adjustments)
        currentIndex++
    }

    fun undo(): Map<OperationType, Float>? {
        if (currentIndex <= 0) return null
        currentIndex--
        AppLogger.d("EditorState Undo | Current Index: $currentIndex")
        return history[currentIndex]
    }

    fun redo(): Map<OperationType, Float>? {
        if (currentIndex >= history.size - 1) return null
        currentIndex++
        AppLogger.d("EditorState Redo | Current Index: $currentIndex")
        return history[currentIndex]
    }

    fun current(): Map<OperationType, Float>? {
        if (currentIndex < 0) return null
        return history[currentIndex]
    }

    fun canUndo() = currentIndex > 0
    fun canRedo() = currentIndex < history.size - 1
}