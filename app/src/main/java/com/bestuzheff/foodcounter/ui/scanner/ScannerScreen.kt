package com.bestuzheff.foodcounter.ui.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import com.bestuzheff.foodcounter.ui.common.formatKcal
import com.bestuzheff.foodcounter.ui.common.formatMacro
import com.bestuzheff.foodcounter.ui.components.AiNameLookupDialog
import com.bestuzheff.foodcounter.ui.components.NotFoundDialog
import com.bestuzheff.foodcounter.ui.components.PortionSheet
import com.bestuzheff.foodcounter.ui.components.SourceBadge
import com.bestuzheff.foodcounter.ui.components.confidenceLabel
import com.bestuzheff.foodcounter.util.BarcodeUtils
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.time.LocalDate
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    date: LocalDate,
    initialMeal: MealType,
    catalogMode: Boolean = false,
    onBack: () -> Unit,
    onManualCreate: (barcode: String?, name: String?) -> Unit,
    onEditProduct: (Long) -> Unit,
    onSaved: () -> Unit,
) {
    val viewModel: ScannerViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showManualDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (catalogMode) "Сканировать в каталог" else "Сканер") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { showManualDialog = true }) {
                        Icon(Icons.Default.Keyboard, contentDescription = "Ввести штрихкод вручную")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color.Black),
        ) {
            CameraSection(
                onBarcode = viewModel::onBarcode,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.82f)
                    .aspectRatio(1.6f)
                    .border(3.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            )

            Text(
                text = "Наведите камеру на штрихкод",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 36.dp),
            )

            if (state == ScannerUiState.LookingUp) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = Color.White)
                        Text("Ищем продукт…", color = Color.White)
                    }
                }
            }
        }
    }

    (state as? ScannerUiState.Found)?.let { found ->
        if (catalogMode) {
            CatalogScanSheet(
                product = found.product,
                notes = found.notes,
                alreadyInCatalog = found.local,
                onOpen = {
                    val id = found.product.id
                    viewModel.reset()
                    onEditProduct(id)
                },
                onSave = { viewModel.saveProductToCatalog { onSaved() } },
                onSaveAndEdit = {
                    viewModel.saveProductToCatalog { id -> onEditProduct(id) }
                },
                onDismiss = viewModel::reset,
            )
        } else {
            PortionSheet(
                product = found.product,
                notes = found.notes,
                initialMeal = initialMeal,
                date = date,
                onDismiss = viewModel::reset,
                onAdd = { grams, meal ->
                    viewModel.addToDiary(
                        product = found.product,
                        grams = grams,
                        meal = meal,
                        date = date,
                        onSaved = onSaved,
                    )
                },
                onEdit = {
                    val id = found.product.id
                    viewModel.reset()
                    onEditProduct(id)
                },
            )
        }
    }

    (state as? ScannerUiState.NeedsAi)?.let { needsAi ->
        AlertDialog(
            onDismissRequest = viewModel::declineAi,
            title = { Text("Продукт не найден") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("В каталоге и Open Food Facts данных нет.")
                    Text("Найти данные через DeepSeek по штрихкоду? Это платный запрос к API.")
                    Text(
                        "Если ИИ не найдёт продукт по штрихкоду, можно будет ввести название или описание.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    needsAi.message?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::confirmAi) { Text("Искать через ИИ") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::declineAi) { Text("Не сейчас") }
            },
        )
    }

    (state as? ScannerUiState.NeedsAiName)?.let { needsName ->
        AiNameLookupDialog(
            title = "Не нашли по штрихкоду",
            explanation = "Штрихкод ${needsName.barcode}. Введите название или описание продукта — ИИ попробует найти КБЖУ на 100 г.",
            initialQuery = needsName.query,
            loading = needsName.loading,
            error = needsName.error ?: needsName.message,
            onSearch = viewModel::searchByName,
            onManualCreate = { query ->
                viewModel.reset()
                onManualCreate(
                    needsName.barcode.takeIf { it.isNotBlank() },
                    query.takeIf { it.isNotBlank() },
                )
            },
            onDismiss = viewModel::dismissAiName,
        )
    }

    (state as? ScannerUiState.NotFound)?.let { notFound ->
        NotFoundDialog(
            title = "Продукт не найден",
            message = notFound.message
                ?: "Данные не найдены. Создайте продукт вручную — он сохранится в каталоге.",
            onDismiss = viewModel::reset,
            onManualCreate = {
                val barcode = notFound.barcode.takeIf { it.isNotBlank() }
                viewModel.reset()
                onManualCreate(barcode, null)
            },
            onRetry = viewModel::retry,
        )
    }

    if (showManualDialog) {
        ManualBarcodeDialog(
            onDismiss = { showManualDialog = false },
            onSubmit = { barcode ->
                showManualDialog = false
                viewModel.onBarcode(barcode)
            },
        )
    }
}

@Composable
private fun CameraSection(
    onBarcode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf<Boolean?>(null) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted -> granted = isGranted }

    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        granted = hasPermission
        if (!hasPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    when (granted) {
        null -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        }
        false -> {
            Column(
                modifier = modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Для сканирования нужен доступ к камере.",
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                    Text("Разрешить камеру")
                }
                TextButton(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(intent)
                    },
                ) {
                    Text("Открыть настройки", color = Color.White)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Или введите штрихкод вручную кнопкой в правом верхнем углу.",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
        true -> {
            BarcodeCameraPreview(onBarcode = onBarcode, modifier = modifier)
        }
    }
}

@Composable
private fun BarcodeCameraPreview(
    onBarcode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    com.google.mlkit.vision.barcode.common.Barcode.FORMAT_EAN_13,
                    com.google.mlkit.vision.barcode.common.Barcode.FORMAT_EAN_8,
                    com.google.mlkit.vision.barcode.common.Barcode.FORMAT_UPC_A,
                    com.google.mlkit.vision.barcode.common.Barcode.FORMAT_UPC_E,
                    com.google.mlkit.vision.barcode.common.Barcode.FORMAT_CODE_128,
                    com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE,
                )
                .build()
        )
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val analyzer = remember { BarcodeAnalyzer(scanner) { code -> currentOnBarcode(code) } }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var torchOn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val provider = awaitCameraProvider(context)
        cameraProvider = provider
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(executor, analyzer) }
        runCatching {
            provider.unbindAll()
            camera = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { camera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProvider?.unbindAll() }
            runCatching { scanner.close() }
            executor.shutdown()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )
        IconButton(
            onClick = {
                torchOn = !torchOn
                camera?.cameraControl?.enableTorch(torchOn)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape),
        ) {
            Icon(
                imageVector = if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = "Фонарик",
                tint = Color.White,
            )
        }
    }
}

private class BarcodeAnalyzer(
    private val scanner: BarcodeScanner,
    private val onBarcode: (String) -> Unit,
) : ImageAnalysis.Analyzer {

    private var lastValue: String? = null
    private var lastTimestamp = 0L

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue ?: return@addOnSuccessListener
                val normalized = BarcodeUtils.normalize(raw) ?: return@addOnSuccessListener
                val now = System.currentTimeMillis()
                if (normalized != lastValue || now - lastTimestamp > 2_000L) {
                    lastValue = normalized
                    lastTimestamp = now
                    onBarcode(normalized)
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }
}

private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (throwable: Throwable) {
                    continuation.resumeWithException(throwable)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogScanSheet(
    product: Product,
    notes: String?,
    alreadyInCatalog: Boolean,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onSaveAndEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourceBadge(product.source)
                product.brand?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (product.source == ProductSource.AI) {
                Text(
                    text = "Данные найдены ИИ (${confidenceLabel(product)}). Проверьте их перед сохранением.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            notes?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "На 100 г: ${formatKcal(product.kcal100)} ккал · Б ${formatMacro(product.protein100)} · Ж ${formatMacro(product.fat100)} · У ${formatMacro(product.carbs100)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            product.barcode?.let {
                Text(
                    text = "Штрихкод: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (alreadyInCatalog) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Открыть карточку")
                }
                Text(
                    text = "Этот продукт уже есть в каталоге.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Сохранить в каталог")
                }
                OutlinedButton(
                    onClick = onSaveAndEdit,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Сохранить и отредактировать")
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Отмена")
            }
        }
    }
}

@Composable
private fun ManualBarcodeDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var value by remember { mutableStateOf("") }
    val normalized = BarcodeUtils.normalize(value)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ввести штрихкод") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { newValue ->
                        if (newValue.length <= 14 && newValue.all { it.isDigit() }) {
                            value = newValue
                        }
                    },
                    label = { Text("8–14 цифр") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                if (value.isNotEmpty() && normalized == null) {
                    Text(
                        text = "Нужно 8–14 цифр.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { normalized?.let(onSubmit) },
                enabled = normalized != null,
            ) { Text("Искать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
