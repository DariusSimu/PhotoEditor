package com.Darius.photoeditor.views

import android.Manifest
import android.R
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle.Companion.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.Darius.photoeditor.models.AspectRatio
import com.Darius.photoeditor.models.ButtonType
import com.Darius.photoeditor.models.CropState
import com.Darius.photoeditor.models.DragHandle
import com.Darius.photoeditor.utils.AppLogger
import com.Darius.photoeditor.models.EditorHistory
import com.Darius.photoeditor.models.ImageProcessor
import com.Darius.photoeditor.models.PresetType
import com.Darius.photoeditor.models.TabType
import com.Darius.photoeditor.models.operations.OperationType
import com.Darius.photoeditor.viewmodels.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.time.delay
import kotlinx.coroutines.withContext
import org.opencv.android.OpenCVLoader
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!OpenCVLoader.initLocal()) {
            AppLogger.e("OpenCV initialization failed.")
        }
        else {
            AppLogger.i("OpenCV initialization succeeded.")
        }
        enableEdgeToEdge()
        setContent {
                PhotoEditorApp()
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorApp() {
    val viewModel: EditorViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val cropState by viewModel.cropState.collectAsState()
    var composableSize by remember { mutableStateOf(IntSize.Zero) }

    val listStateEdits = rememberLazyListState()
    val listStatePresets = rememberLazyListState()
    val listStateCrops = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showCancelDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.saveImage()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            viewModel.loadImage(it)
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("All edits will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelDialog = false
                    viewModel.cancel()
                }) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Photo Editor") },
                actions = {
                    // Cancel Button
                    IconButton(
                        onClick = { showCancelDialog = true },
                        enabled = state.buttonState[ButtonType.CANCEL] == true
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                    // Undo Button
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = state.buttonState[ButtonType.UNDO] == true
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Undo")
                    }
                    // Redo Button
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = state.buttonState[ButtonType.REDO] == true
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Redo")
                    }
                    // Save Button
                    IconButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } else {
                                viewModel.saveImage()
                            }
                        }, enabled = state.buttonState[ButtonType.SAVE] == true
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                }
            )
        },
        bottomBar = {
            val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
            val buttonSizeDp = 48.dp
            val horizontalPadding = (screenWidthDp - buttonSizeDp) / 2
            Column (
                modifier = Modifier.navigationBarsPadding()
            ){
                // Slider
                when (state.currentOperationType) {
                    OperationType.SHARPNESS, OperationType.BLUR -> {
                        OperationSlider(
                            operationType = state.currentOperationType!!,
                            lowerBound = 0,
                            upperBound = 100,
                            sliderValue = state.sliderValue,
                            onValueChange = { viewModel.updateSliderValue(it) }
                        )
                    }
                    else -> {
                        state.currentOperationType?.let { currentOperationType ->
                            OperationSlider(
                                operationType = currentOperationType,
                                sliderValue = state.sliderValue,
                                onValueChange = { viewModel.updateSliderValue(it) }
                            )
                        }
                    }
                }

                // Tab titles
                if (state.activeTab != null && state.currentOperationType == null) {
                    Text(
                        text = state.activeTab!!.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                // Crop buttons
                if (state.activeTab == TabType.CROP) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = horizontalPadding),
                        state = listStateCrops
                    ) {
                        items(AspectRatio.entries) { aspectRatio ->
                            AspectRatioButton(
                                aspectRatio = aspectRatio,
                                isActive = cropState?.aspectRatio == aspectRatio,
                                onClick = {
                                    viewModel.selectAspectRatio(aspectRatio)
                                    scope.launch {
                                        listStateCrops.animateScrollToItem(aspectRatio.ordinal)
                                    }
                                }
                            )
                        }
                    }
                }

                // Presets buttons
                if (state.activeTab == TabType.PRESETS) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = horizontalPadding),
                        state = listStatePresets
                    ) {
                        items(PresetType.entries) { presetType ->
                            PresetButton(
                                presetType = presetType,
                                icon = presetType.displayIcon,
                                enabled = state.currentBitmap != null,
                                isActive = presetType == state.currentPresetType,
                                onClick = {
                                    viewModel.applyPreset(presetType)
                                    scope.launch {
                                        listStatePresets.animateScrollToItem(presetType.ordinal)
                                    }
                                }
                            )
                        }
                    }
                }

                // Operations buttons
                if (state.activeTab == TabType.EDITS) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = horizontalPadding),
                        state = listStateEdits
                    ) {
                        items(OperationType.entries) { operationType ->
                            OperationButton(
                                operationType = operationType,
                                icon = operationType.displayIcon,
                                enabled = state.currentBitmap != null,
                                isActive = operationType == state.currentOperationType,
                                onClick = {
                                    viewModel.chooseOperation(operationType)
                                    scope.launch {
                                        listStateEdits.animateScrollToItem(operationType.ordinal)
                                    }
                                }
                            )
                        }
                    }
                }

                // Tab buttons
                if (state.currentBitmap != null) {
                    val orderedTabs = TabType.entries.toMutableList().apply {
                        state.activeTab?.let {
                            remove(it)
                            add(size / 2, it)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        orderedTabs.forEach { tabType ->
                            TabButton(
                                tabType = tabType,
                                isActive = tabType == state.activeTab,
                                onClick = { viewModel.selectTab(tabType) }
                            )
                        }

                    }
                }
            }
        },
//        floatingActionButton = {
//            if (state.currentBitmap != null) {
//                FloatingActionButton(
//                    onClick = { } // required but unused
//                ) {
//                    Box(
//                        modifier = Modifier.pointerInput(Unit) {
//                            detectTapGestures(
//                                onPress = {
//                                    showingOriginal = true
//                                    tryAwaitRelease()
//                                    showingOriginal = false
//                                }
//                            )
//                        }
//                    ) {
//                        Icon(Icons.Default.Info, contentDescription = "Show Original")
//                    }
//                }
//            }
//        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(enabled = state.currentBitmap == null) {
                    launcher.launch(PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (state.currentBitmap == null) {
                Text(text = "Select a photo")
            } else {
                val displayBitmap = if (state.activeTab == TabType.CROP) {
                    state.currentBitmap
                } else {
                    state.displayBitmap ?: state.currentBitmap
                }

                displayBitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Selected Photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { cords ->
                                composableSize = cords.size
                                viewModel.initCrop(
                                    composableSize.width.toFloat(),
                                    composableSize.height.toFloat()
                                )
                            },
                        contentScale = ContentScale.Fit
                    )
                    if (state.activeTab == TabType.CROP) {
                        cropState?.let { crop ->
                            CropOverlay(
                                getCropState = { crop },
                                onCropChange = { left, top, right, bottom ->
                                    viewModel.updateCrop(left, top, right, bottom)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OperationSlider(operationType: OperationType, upperBound: Int = 100, lowerBound: Int = -100, sliderValue: Float, onValueChange: (Float) -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(lowerBound.toString(), style = MaterialTheme.typography.bodySmall)
                Text(
                    "${operationType.displayName}: ${sliderValue.toInt()}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(upperBound.toString(), style = MaterialTheme.typography.bodySmall)
            }
            Slider(
                value = sliderValue,
                onValueChange = { onValueChange(it) },
                valueRange = lowerBound.toFloat()..upperBound.toFloat(),
                modifier = Modifier.height(24.dp)
            )
        }
    }
}

@Composable
fun AspectRatioButton(
    aspectRatio: AspectRatio,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Button(
            onClick = onClick,
            shape = CircleShape,
            modifier = Modifier.size(36.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent,
                contentColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                    alpha = 0.5f
                )
            ),
            border = if (isActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(text = aspectRatio.displayName)
        }
    }
}
@Composable
fun PresetButton(presetType: PresetType, icon: ImageVector, enabled: Boolean, isActive: Boolean = false, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
        ) {
            Icon(
                icon,
                contentDescription = presetType.displayName,
                modifier = Modifier.size(if (isActive) 36.dp else 24.dp),
                tint = if (isActive) MaterialTheme.colorScheme.primary else LocalContentColor.current
            )
        }
    }
}

@Composable
fun OperationButton(operationType: OperationType, icon: ImageVector, enabled: Boolean, isActive: Boolean = false, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
        ) {
            Icon(
                icon,
                contentDescription = operationType.displayName,
                modifier = Modifier.size(if (isActive) 36.dp else 24.dp),
                tint = if (isActive) MaterialTheme.colorScheme.primary else LocalContentColor.current
            )
        }
    }
}

@Composable
fun TabButton(tabType: TabType, isActive: Boolean = false, onClick: () -> Unit) {
    IconButton(
        onClick = onClick
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
        ) {
            Icon(
                tabType.displayIcon,
                contentDescription = tabType.displayName,
                modifier = Modifier.size(if (isActive) 36.dp else 24.dp),
                tint = if (isActive) MaterialTheme.colorScheme.primary else LocalContentColor.current
            )
        }
    }
}

@Composable
fun CropOverlay(getCropState: () -> CropState, onCropChange: (Float, Float, Float, Float) -> Unit) {
    val dragThreshold = 40f
    var currentHandle by remember { mutableStateOf(DragHandle.NONE) }
    val currentCropState by rememberUpdatedState(getCropState())
    Canvas(modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { offset ->
                    val corners = listOf(
                        DragHandle.TOP_LEFT to Offset(currentCropState.left, currentCropState.top),
                        DragHandle.TOP_RIGHT to Offset(currentCropState.right, currentCropState.top),
                        DragHandle.BOTTOM_LEFT to Offset(currentCropState.left, currentCropState.bottom),
                        DragHandle.BOTTOM_RIGHT to Offset(currentCropState.right, currentCropState.bottom)
                    )
                    for ((handle, corner) in corners) {
                        if (getDistance(offset.x, offset.y, corner.x, corner.y) < dragThreshold) {
                            currentHandle = handle
                            return@detectDragGestures
                        }
                    }
                    // Check edges
                    when {
                        abs(offset.y - currentCropState.top) < dragThreshold && offset.x in currentCropState.left..currentCropState.right ->
                            currentHandle = DragHandle.TOP
                        abs(offset.y - currentCropState.bottom) < dragThreshold && offset.x in currentCropState.left..currentCropState.right ->
                            currentHandle = DragHandle.BOTTOM
                        abs(offset.x - currentCropState.left) < dragThreshold && offset.y in currentCropState.top..currentCropState.bottom ->
                            currentHandle = DragHandle.LEFT
                        abs(offset.x - currentCropState.right) < dragThreshold && offset.y in currentCropState.top..currentCropState.bottom ->
                            currentHandle = DragHandle.RIGHT
                        offset.x in currentCropState.left..currentCropState.right && offset.y in currentCropState.top..currentCropState.bottom ->
                            currentHandle = DragHandle.MOVE
                        else -> currentHandle = DragHandle.NONE
                    }
                },
                onDrag = { change, dragAmount ->
                        val dx = dragAmount.x
                        val dy = dragAmount.y
                        val newLeft = currentCropState.left + if (currentHandle in listOf(DragHandle.TOP_LEFT, DragHandle.BOTTOM_LEFT, DragHandle.LEFT, DragHandle.MOVE)) dx else 0f
                        val newTop = currentCropState.top + if (currentHandle in listOf(DragHandle.TOP_LEFT, DragHandle.TOP_RIGHT, DragHandle.TOP, DragHandle.MOVE)) dy else 0f
                        val newRight = currentCropState.right + if (currentHandle in listOf(DragHandle.TOP_RIGHT, DragHandle.BOTTOM_RIGHT, DragHandle.RIGHT, DragHandle.MOVE)) dx else 0f
                        val newBottom = currentCropState.bottom + if (currentHandle in listOf(DragHandle.BOTTOM_LEFT, DragHandle.BOTTOM_RIGHT, DragHandle.BOTTOM, DragHandle.MOVE)) dy else 0f
                        onCropChange(newLeft, newTop, newRight, newBottom)
                    }
            )
        }
    ) {
        val left = currentCropState.left
        val right = currentCropState.right
        val top = currentCropState.top
        val bottom = currentCropState.bottom
        AppLogger.d("Canvas size: ${size.width}x${size.height}")
        AppLogger.d("CropOverlay: left=$left, right=$right, top=$top, bottom=$bottom")
        AppLogger.d("Drawing lines: horizontal at ${top + (bottom-top)/3} and ${top + (bottom-top)*2/3}")

        // Top
        drawRect(color = Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, 0f), size = Size(size.width, top))
        // Bottom
        drawRect(color = Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, bottom), size = Size(size.width, size.height - bottom))
        // Left
        drawRect(color = Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, top), size = Size(left, bottom - top))
        // Right
        drawRect(color = Color.Black.copy(alpha = 0.5f), topLeft = Offset(right, top), size = Size(size.width - right, bottom - top))

        // Border shadow
        drawRect(
            color = Color.Black.copy(alpha = 0.5f),
            style = Stroke(width = 4f),
            topLeft = Offset(left + 1, top + 1),
            size = Size(right - left, bottom - top)
        )
        // Border white
        drawRect(
            color = Color.White.copy(alpha = 0.9f),
            style = Stroke(width = 2f),
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top)
        )

        // Horizontal line 1
        drawLine(
            color = Color.Black.copy(alpha = 0.5f),
            strokeWidth = 3f,
            start = Offset(left, top + (bottom - top) / 3 + 1),
            end = Offset(right, top + (bottom - top) / 3 + 1)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.8f),
            strokeWidth = 1.5f,
            start = Offset(left, top + (bottom - top) / 3),
            end = Offset(right, top + (bottom - top) / 3)
        )

        // Horizontal line 2
        drawLine(
            color = Color.Black.copy(alpha = 0.5f),
            strokeWidth = 3f,
            start = Offset(left, top + (bottom - top) * 2 / 3 + 1),
            end = Offset(right, top + (bottom - top) * 2 / 3 + 1)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.8f),
            strokeWidth = 1.5f,
            start = Offset(left, top + (bottom - top) * 2 / 3),
            end = Offset(right, top + (bottom - top) * 2 / 3)
        )
        // Vertical line 1
        drawLine(
            color = Color.Black.copy(alpha = 0.5f),
            strokeWidth = 3f,
            start = Offset(left + (right - left) / 3 + 1, top),
            end = Offset(left + (right - left) / 3 + 1, bottom)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.8f),
            strokeWidth = 1.5f,
            start = Offset(left + (right - left) / 3, top),
            end = Offset(left + (right - left) / 3, bottom)
        )

        // Vertical line 2
        drawLine(
            color = Color.Black.copy(alpha = 0.5f),
            strokeWidth = 3f,
            start = Offset(left + (right - left) * 2 / 3 + 1, top),
            end = Offset(left + (right - left) * 2 / 3 + 1, bottom)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.8f),
            strokeWidth = 1.5f,
            start = Offset(left + (right - left) * 2 / 3, top),
            end = Offset(left + (right - left) * 2 / 3, bottom)
        )
    }
}

fun getDistance(x1: Float, y1: Float, x2: Float, y2: Float) =
    sqrt((x2-x1).pow(2) + (y2-y1).pow(2))