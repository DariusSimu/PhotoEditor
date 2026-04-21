package com.Darius.photoeditor.viewmodels

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.Darius.photoeditor.models.ButtonType
import com.Darius.photoeditor.models.EditorHistory
import com.Darius.photoeditor.models.EditorState
import com.Darius.photoeditor.models.ImageProcessor.applyAdjustments
import com.Darius.photoeditor.models.PresetType
import com.Darius.photoeditor.models.TabType
import com.Darius.photoeditor.models.operations.OperationType
import com.Darius.photoeditor.utils.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.invoke
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.temporal.TemporalAdjuster

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val initialState = EditorState(
        currentBitmap = null,
        currentOperationType = null,
        currentPresetType = null,
        activeTab = null,
        sliderValue = 0f,
        buttonState = emptyMap()
    )
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<EditorState> = _state.asStateFlow()
    private val editorHistory = EditorHistory()
    private var currentAdjustments = mutableMapOf<OperationType, Float>()
    private val manualAdjustments = mutableSetOf<OperationType>()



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
            manualAdjustments.clear()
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
        manualAdjustments.clear()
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

    fun saveImage() {
        val bitmap = _state.value.currentBitmap ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val filename = "PhotoEditor_${System.currentTimeMillis()}.jpg"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PhotoEditor")
                }
                val uri = getApplication<Application>().contentResolver
                    .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let {
                    getApplication<Application>().contentResolver.openOutputStream(it)?.use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
                    }
                }
            }
            else {
                val file = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "PhotoEditor/$filename"
                )
                file.parentFile?.mkdirs()
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
                }
                // notify gallery
                MediaScannerConnection.scanFile(getApplication(), arrayOf(file.absolutePath), null, null)
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(getApplication(), "Image saved", Toast.LENGTH_SHORT).show()
            }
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
            TabType.PRESETS -> { }
            null -> {}
        }
        when (_state.value.activeTab) {
            tabType -> _state.value = _state.value.copy(activeTab = null)
            else -> _state.value = _state.value.copy(activeTab = tabType)
        }
    }

    fun applyPreset(presetType: PresetType) {
        when (_state.value.currentPresetType) {
            presetType -> {
                AppLogger.i("Deactivate ${_state.value.currentPresetType}")
                // deactivate — remove preset adjustments
                presetType.adjustments.keys.forEach {
                    if (it !in manualAdjustments) {
                        currentAdjustments.remove(it)
                    }
                }
                editorHistory.pushEdit(currentAdjustments.toMap())
                _state.value = _state.value.copy(currentPresetType = null)
                render(currentAdjustments)
            }
            else -> {
                AppLogger.i("Remove ${_state.value.currentPresetType}")
                // remove previous preset's non-manual adjustments
                _state.value.currentPresetType?.adjustments?.keys?.forEach {
                    if (it !in manualAdjustments) {
                        currentAdjustments.remove(it)
                    }
                }
                // apply new preset, respecting manual adjustments
                presetType.adjustments.forEach { (operationType, value) ->
                    if (operationType !in manualAdjustments) {
                        currentAdjustments[operationType] = value
                    }
                }
                editorHistory.pushEdit(currentAdjustments.toMap())
                _state.value = _state.value.copy(currentPresetType = presetType)
                render(currentAdjustments)
            }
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
        manualAdjustments.add(operationType)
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