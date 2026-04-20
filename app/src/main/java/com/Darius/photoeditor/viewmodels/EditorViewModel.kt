package com.Darius.photoeditor.viewmodels

import android.app.Application
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.Darius.photoeditor.models.ButtonType
import com.Darius.photoeditor.models.EditorHistory
import com.Darius.photoeditor.models.EditorState
import com.Darius.photoeditor.models.ImageProcessor.applyAdjustments
import com.Darius.photoeditor.models.TabType
import com.Darius.photoeditor.models.operations.OperationType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.temporal.TemporalAdjuster

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val initialState = EditorState(
        currentBitmap = null,
        currentOperationType = null,
        activeTab = null,
        sliderValue = 0f,
        buttonState = emptyMap()
    )
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<EditorState> = _state.asStateFlow()
    private val editorHistory = EditorHistory()
    private var currentAdjustments = mutableMapOf<OperationType, Float>()



    fun loadImage(imageUri: Uri) {
        viewModelScope.launch(Dispatchers.Default) {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(getApplication<Application>().contentResolver, imageUri)
                ) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                MediaStore.Images.Media.getBitmap(getApplication<Application>().contentResolver, imageUri)
            }
            editorHistory.initialize(bitmap)
            _state.value = _state.value.copy(
                currentBitmap = bitmap,
                buttonState = mapOf(
                    ButtonType.CANCEL to true,
                    ButtonType.UNDO to false,
                    ButtonType.REDO to false,
                    ButtonType.SAVE to false
                )
            )
        }
    }

    fun cancel() {
        editorHistory.reset()
        currentAdjustments = mutableMapOf()
        _state.value = initialState
    }

    fun undo() {
        if (editorHistory.canUndo()) {
            render(editorHistory.undo() ?: return)
            currentAdjustments = editorHistory.current()?.toMutableMap() ?: mutableMapOf()
        }
    }

    fun redo() {
        if (editorHistory.canRedo()) {
            render(editorHistory.redo() ?: return)
            currentAdjustments = editorHistory.current()?.toMutableMap() ?: mutableMapOf()
        }
    }

    fun selectTab(tabType: TabType) {
        when (_state.value.activeTab) {
            TabType.EDITS -> {
                _state.value.currentOperationType?.let {
                    commitCurrentOperation(it)
                }
            }
            TabType.CROP -> { }
            TabType.FILTERS -> { }
            null -> {}
        }
        when (_state.value.activeTab) {
            tabType -> _state.value = _state.value.copy(activeTab = null)
            else -> _state.value = _state.value.copy(activeTab = tabType)
        }
    }

    fun chooseOperation(operationType: OperationType) {
        when (_state.value.currentOperationType) {
            null -> {
                openOperation(operationType)
            }
            operationType -> {
                commitCurrentOperation(operationType)
            }
            else -> {
                commitCurrentOperation(_state.value.currentOperationType!!)
                openOperation(operationType)
            }
        }
    }

    private fun openOperation(operationType: OperationType) {
        _state.value = _state.value.copy(
            currentOperationType = operationType,
            sliderValue = currentAdjustments[operationType]?: 0f,
            buttonState = mapOf(
                ButtonType.CANCEL to true,
                ButtonType.UNDO to false,
                ButtonType.REDO to false,
                ButtonType.SAVE to (editorHistory.current()?.isNotEmpty() == true)
            )
        )
    }
    private fun commitCurrentOperation(operationType: OperationType) {
        if (currentAdjustments[operationType] != editorHistory.current()?.get(operationType)) {
            editorHistory.pushEdit(currentAdjustments.toMap())
        }
        _state.value = _state.value.copy(currentOperationType = null)
        render(currentAdjustments)
    }

    fun updateSliderValue(value: Float) {
        val operationType = _state.value.currentOperationType ?: return
        currentAdjustments[operationType] = value
        render(currentAdjustments)
        _state.value = _state.value.copy(
            sliderValue = value,
        )
    }

    private fun render(adjustments: Map<OperationType, Float>) {
        viewModelScope.launch(Dispatchers.Default) {
            val original = editorHistory.originalBitmap ?: return@launch
            val result = applyAdjustments(original, adjustments)
            _state.value = _state.value.copy(
                currentBitmap = result,
                buttonState = mapOf(
                    ButtonType.CANCEL to true,
                    ButtonType.UNDO to (editorHistory.canUndo() && _state.value.currentOperationType == null),
                    ButtonType.REDO to (editorHistory.canRedo() && _state.value.currentOperationType == null),
                    ButtonType.SAVE to (editorHistory.current()?.isNotEmpty() == true)
                )
            )
        }
    }

}