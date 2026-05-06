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
import com.Darius.photoeditor.models.AspectRatio
import com.Darius.photoeditor.models.ButtonType
import com.Darius.photoeditor.models.CropState
import com.Darius.photoeditor.models.EditorHistory
import com.Darius.photoeditor.models.EditorState
import com.Darius.photoeditor.models.ImageBounds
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
import kotlin.math.abs
import kotlin.math.min

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val initialState = EditorState(
        currentBitmap = null,
        currentOperationType = null,
        currentPresetType = null,
        activeTab = null,
        sliderValue = 0f,
        buttonState = emptyMap(),
        displayBitmap = null
    )
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<EditorState> = _state.asStateFlow()
    private val editorHistory = EditorHistory()
    private var currentAdjustments = mutableMapOf<OperationType, Float>()
    private val manualAdjustments = mutableSetOf<OperationType>()
    private val _cropState = MutableStateFlow<CropState?>(null)
    val cropState: StateFlow<CropState?> = _cropState.asStateFlow()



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
                displayBitmap = bitmap,
                buttonState = mapOf(
                    ButtonType.CANCEL to true,
                    ButtonType.UNDO to false,
                    ButtonType.REDO to false,
                    ButtonType.SAVE to false
                )
            )
            _cropState.value = null
        }
    }

    fun cancel() {
        editorHistory.reset()
        currentAdjustments = mutableMapOf()
        manualAdjustments.clear()
        _state.value = initialState
        _cropState.value = null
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
        val bitmap = _cropState.value?.let { crop ->
            cropBitmap(_state.value.currentBitmap ?: return, crop)
        } ?: _state.value.currentBitmap ?: return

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
                _state.value = _state.value.copy(
                    activeTab = if (_state.value.activeTab == tabType) null else tabType
                )
            }
            TabType.CROP -> {
                val current = _state.value.currentBitmap ?: return
                val newActiveTab = if (_state.value.activeTab == tabType) null else tabType
                _cropState.value?.let { crop ->
                    viewModelScope.launch(Dispatchers.Default) {
                        val display = cropBitmap(current, crop)
                        _state.value = _state.value.copy(
                            displayBitmap = display,
                            activeTab = newActiveTab
                        )
                    }
                } ?: run {
                    _state.value = _state.value.copy(activeTab = newActiveTab)
                }
            }
            TabType.PRESETS -> {
                _state.value = _state.value.copy(
                    activeTab = if (_state.value.activeTab == tabType) null else tabType
                )
            }
            null -> {
                _state.value = _state.value.copy(activeTab = tabType)
            }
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
            val displayBitmap = _cropState.value?.let { crop ->
                cropBitmap(result, crop)
            } ?: result
            _state.value = _state.value.copy(
                currentBitmap = result,
                displayBitmap = displayBitmap,
                buttonState = mapOf(
                    ButtonType.CANCEL to true,
                    ButtonType.UNDO to (editorHistory.canUndo() && _state.value.currentOperationType == null),
                    ButtonType.REDO to (editorHistory.canRedo() && _state.value.currentOperationType == null),
                    ButtonType.SAVE to (editorHistory.current()?.isNotEmpty() == true)
                )
            )
        }
    }

    fun initCrop(composableWidth: Float, composableHeight: Float) {
        val bitmap = _state.value.currentBitmap ?: return
        val bitmapWidth = bitmap.width.toFloat()
        val bitmapHeight = bitmap.height.toFloat()

        val scale = min(composableWidth / bitmapWidth, composableHeight / bitmapHeight)

        val displayedWidth = bitmapWidth * scale
        val displayedHeight = bitmapHeight * scale

        val horizontalOffset = (composableWidth - displayedWidth) / 2
        val verticalOffset = (composableHeight - displayedHeight) / 2

        val imageBounds = ImageBounds(
            left = horizontalOffset,
            top = verticalOffset,
            right = horizontalOffset + displayedWidth,
            bottom = verticalOffset + displayedHeight
        )

        val existing = _cropState.value
        if (existing != null) {
            val oldBounds = existing.imageBounds
            val leftRatio = (existing.left - oldBounds.left) / (oldBounds.right - oldBounds.left)
            val topRatio = (existing.top - oldBounds.top) / (oldBounds.bottom - oldBounds.top)
            val rightRatio = (existing.right - oldBounds.left) / (oldBounds.right - oldBounds.left)
            val bottomRatio = (existing.bottom - oldBounds.top) / (oldBounds.bottom - oldBounds.top)

            _cropState.value = CropState(
                left = imageBounds.left + leftRatio * (imageBounds.right - imageBounds.left),
                top = imageBounds.top + topRatio * (imageBounds.bottom - imageBounds.top),
                right = imageBounds.left + rightRatio * (imageBounds.right - imageBounds.left),
                bottom = imageBounds.top + bottomRatio * (imageBounds.bottom - imageBounds.top),
                aspectRatio = existing.aspectRatio,
                imageBounds = imageBounds
            )
            return
        }
        _cropState.value = CropState(
            left = horizontalOffset,
            top = verticalOffset,
            right = horizontalOffset + displayedWidth,
            bottom = verticalOffset + displayedHeight,
            aspectRatio = null,
            imageBounds = imageBounds
        )
    }

    fun updateCrop(left: Float, top: Float, right: Float, bottom: Float) {
        val bounds = _cropState.value?.imageBounds ?: return
        val minSize = 50f
        _cropState.value = _cropState.value?.copy(
            left = left.coerceIn(bounds.left, right - minSize),
            top = top.coerceIn(bounds.top, bottom - minSize),
            right = right.coerceIn(left + minSize, bounds.right),
            bottom = bottom.coerceIn(top + minSize, bounds.bottom)
        )
    }

    private fun cropBitmap(bitmap: Bitmap, cropState: CropState): Bitmap {
        val bounds = cropState.imageBounds
        val scaleX = bitmap.width / (bounds.right - bounds.left)
        val scaleY = bitmap.height / (bounds.bottom - bounds.top)

        val left = ((cropState.left - bounds.left) * scaleX).toInt()
        val top = ((cropState.top - bounds.top) * scaleY).toInt()
        val width = ((cropState.right - cropState.left) * scaleX).toInt()
        val height = ((cropState.bottom - cropState.top) * scaleY).toInt()

        return Bitmap.createBitmap(bitmap, left, top, width, height)
    }

    fun selectAspectRatio(aspectRatio: AspectRatio) {
        val crop = _cropState.value ?: return
        val bounds = crop.imageBounds

        val currentWidth = crop.right - crop.left
        val currentHeight = crop.bottom - crop.top
        val centerX = (crop.left + crop.right) / 2
        val centerY = (crop.top + crop.bottom) / 2

        // calculate new dimensions maintaining ratio
        // use min dimension as the base
        val newWidth: Float
        val newHeight: Float
        if (currentWidth / currentHeight > aspectRatio.ratio) {
            // too wide, reduce width
            newHeight = currentHeight
            newWidth = currentHeight * aspectRatio.ratio
        } else {
            // too tall, reduce height
            newWidth = currentWidth
            newHeight = currentWidth / aspectRatio.ratio
        }

        // center the new rectangle
        val newLeft = centerX - newWidth / 2
        val newTop = centerY - newHeight / 2
        val newRight = centerX + newWidth / 2
        val newBottom = centerY + newHeight / 2

        _cropState.value = crop.copy(
            left = newLeft.coerceIn(bounds.left, bounds.right),
            top = newTop.coerceIn(bounds.top, bounds.bottom),
            right = newRight.coerceIn(bounds.left, bounds.right),
            bottom = newBottom.coerceIn(bounds.top, bounds.bottom),
            aspectRatio = aspectRatio
        )
    }
}