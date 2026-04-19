package com.Darius.photoeditor.views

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
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.Darius.photoeditor.models.ButtonType
import com.Darius.photoeditor.utils.AppLogger
import com.Darius.photoeditor.models.EditorHistory
import com.Darius.photoeditor.models.ImageProcessor
import com.Darius.photoeditor.models.operations.OperationType
import com.Darius.photoeditor.viewmodels.EditorViewModel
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

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Image
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            viewModel.loadImage(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Photo Editor") },
                actions = {
                    // Cancel Button
                    IconButton(
                        onClick = { viewModel.cancel() },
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
                            // TODO: save image to gallery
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

                // Buttons row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = horizontalPadding),
                    state = listState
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
                                    val itemWidth =
                                    listState.animateScrollToItem(operationType.ordinal)
                                }
                            }
                        )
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
                val displayBitmap = state.currentBitmap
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

@Composable
fun OperationSlider(operationType: OperationType, upperBound: Int = 100, lowerBound: Int = -100, sliderValue: Float, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(lowerBound.toString())
        Text(operationType.displayName + ": " + sliderValue.toInt().toString())
        Text(upperBound.toString())
    }
    Slider(
        value = sliderValue,
        onValueChange = {
            onValueChange(it)
        },
        valueRange = lowerBound.toFloat()..upperBound.toFloat(),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
fun OperationButton(operationType: OperationType, icon: ImageVector, enabled: Boolean, isActive: Boolean = false, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Icon(
            icon,
            contentDescription = operationType.displayName,
            modifier = Modifier.size(if (isActive) 36.dp else 24.dp)
        )
    }
}