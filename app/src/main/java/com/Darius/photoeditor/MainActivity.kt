package com.Darius.photoeditor

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.opencv.android.OpenCVLoader

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!OpenCVLoader.initLocal()) {
            AppLogger.e("OpenCV initialization failed.")
        }
        else {
            AppLogger.i("OpenCV initialization succeeded.")
        }
        setContent {
                PhotoEditorApp()
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorApp() {
    // Logic
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val editorState = remember { EditorState() }

    // Bitmaps
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Operations
    var adjustments by remember { mutableStateOf<Map<OperationType, Float>>(emptyMap()) }
    var activeOperation by remember { mutableStateOf<OperationType?>(null) }

    var canUndo by remember { mutableStateOf(false) }
    var canRedo by remember { mutableStateOf(false) }
    var showingOriginal by remember { mutableStateOf(false) }

    fun rerender() {
        val original = editorState.originalBitmap ?: return
        scope.launch(Dispatchers.Default) {
            val result = ImageProcessor.applyAdjustments(original, adjustments)
            withContext(Dispatchers.Main) {
                currentBitmap = result
            }
        }
    }

    fun updateUndoRedo() {
        canUndo = editorState.canUndo()
        canRedo = editorState.canRedo()
    }

    // Image
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        imageUri = uri
        uri?.let {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(context.contentResolver, it)
                    ) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                }
            editorState.initialize(bitmap = bitmap)
            updateUndoRedo()
            adjustments = emptyMap()
            rerender()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Photo Editor") },
                actions = {
                    // Cancel Button
                    IconButton(onClick = {
                            imageUri = null
                            currentBitmap = null
                            editorState.reset()
                            updateUndoRedo()
                            adjustments = emptyMap()
                            activeOperation = null
                        }, enabled = imageUri != null
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                    // Undo Button
                    IconButton(onClick = {
                            editorState.undo()?.let {
                                adjustments = it
                                rerender()
                                activeOperation = null
                                updateUndoRedo()
                            }
                        }, enabled = imageUri != null && canUndo
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Undo")
                    }
                    // Redo Button
                    IconButton(onClick = {
                            editorState.redo()?.let {
                                adjustments = it
                                rerender()
                                activeOperation = null
                                updateUndoRedo()

                            }
                        }, enabled = imageUri != null && canRedo

                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Redo")
                    }
                    // Save Button
                    IconButton(onClick = {
                            // TODO: save image to gallery
                        }, enabled = imageUri != null
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                }
            )
        },
        bottomBar = {
            Column {
                // Slider area - shown above buttons when an operation is active
                // Brightness slider
                if (activeOperation == OperationType.BRIGHTNESS) {
                    val lowerBound = -100
                    val upperBound = 100
                    val baseSnapshot = remember { editorState.current() }
                    var sliderValue by remember {
                        mutableStateOf(adjustments[OperationType.BRIGHTNESS] ?: 0f)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(lowerBound.toString())
                        Text("Brightness: " + sliderValue.toInt().toString())
                        Text(upperBound.toString())
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            sliderValue = it
                            adjustments = adjustments + (OperationType.BRIGHTNESS to sliderValue)
                            rerender()
                        },
                        valueRange = lowerBound.toFloat()..upperBound.toFloat(),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                // Buttons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = {
                            if (activeOperation == OperationType.BRIGHTNESS) {
                                // closing — commit to history
                                editorState.pushEdit(adjustments)
                                updateUndoRedo()
                                activeOperation = null
                            } else {
                                // opening — just activate, no push
                                activeOperation = OperationType.BRIGHTNESS
                            }
                        }, enabled = imageUri != null
                    ) {
                        Icon(Icons.Default.Star, contentDescription = "Brightness")
                    }
                    IconButton(onClick = {

                        }, enabled = imageUri != null
                    ) {
                        Icon(Icons.Default.Star, contentDescription = "Contrast")
                    }
                    IconButton(onClick = {

                        }, enabled = imageUri != null
                    ) {
                        Icon(Icons.Default.Star, contentDescription = "Blur")
                    }
                }
            }
        },
        floatingActionButton = {
            if (imageUri != null) {
                FloatingActionButton(
                    onClick = { } // required but unused
                ) {
                    Box(
                        modifier = Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    showingOriginal = true
                                    tryAwaitRelease()
                                    showingOriginal = false
                                }
                            )
                        }
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Show Original")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(enabled = imageUri == null) {
                    launcher.launch(PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (imageUri == null) {
                Text(text = "Select a photo")
            } else {
                val displayBitmap = if (showingOriginal) editorState.originalBitmap else currentBitmap
                displayBitmap?.let { bitmap ->
                    Image(
                        bitmap = displayBitmap.asImageBitmap(),
                        contentDescription = "Selected Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}