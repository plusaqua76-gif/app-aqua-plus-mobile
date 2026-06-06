package com.codemakers.aquaplus.ui.modules.home.features.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codemakers.aquaplus.R
import com.codemakers.aquaplus.ui.composables.BarcodeScannerScreen
import com.codemakers.aquaplus.ui.composables.ConfirmationDialog
import com.codemakers.aquaplus.ui.composables.DialogType
import com.codemakers.aquaplus.ui.composables.GenericDropdown
import com.codemakers.aquaplus.ui.composables.LoadingWidget
import com.codemakers.aquaplus.ui.composables.SnackBarWidget
import com.codemakers.aquaplus.ui.theme.AquaPlusTheme
import com.codemakers.aquaplus.ui.theme.primaryDarkColor
import com.codemakers.aquaplus.ui.theme.secondaryDarkColor
import com.codemakers.aquaplus.ui.theme.tertiaryDarkColor
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReadingFormScreen(
    employeeRouteId: Int,
    onBackAction: () -> Unit,
    onNavigateToInvoice: (employeeRouteId: Int) -> Unit,
) {
    val viewModel = koinViewModel<ReadingFormViewModel>(
        parameters = { parametersOf(employeeRouteId) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showRolloverConfirmDialog by remember { mutableStateOf(false) }
    var showEditConfirmDialog by remember { mutableStateOf(false) }

    ReadingFormContent(
        state = state,
        onBackAction = onBackAction,
        onSaveAction = {
            if (state.isRollover) {
                showRolloverConfirmDialog = true
            } else {
                showConfirmDialog = true
            }
        },
        onEditAction = { showEditConfirmDialog = true },
        onSerialChange = viewModel::onSerialChange,
        onMeterReadingChange = viewModel::onMeterReadingChange,
        onAbnormalConsumptionChange = viewModel::onAbnormalConsumptionChange,
        onObservationsChange = viewModel::onObservationsChange,
        onMeterStateChange = viewModel::onMeterStateChange,
    )

    // Show loading only when dialog is active and saving
    if ((showConfirmDialog || showRolloverConfirmDialog) && state.isLoading) {
        LoadingWidget(isLoading = true)
    }

    // Close dialog on error
    LaunchedEffect(state.error) {
        if (state.error != null) {
            showConfirmDialog = false
            showRolloverConfirmDialog = false
        }
    }

    if (state.error != null) {
        SnackBarWidget(
            message = state.error ?: stringResource(R.string.copy_generic_error),
            onDismissListener = viewModel::cleanError
        )
    }

    // Navigate only after successful save
    LaunchedEffect(state.isCreatedOrUpdatedSuccess) {
        if (state.isCreatedOrUpdatedSuccess) {
            viewModel.cleanSuccess()
            onNavigateToInvoice(state.employeeRouteId)
        }
    }

    if (showConfirmDialog && !state.isLoading) {
        ConfirmationDialog(
            title = stringResource(R.string.copy_generate_invoice),
            message = stringResource(R.string.copy_generate_invoice_description),
            buttonPrimaryText = stringResource(R.string.copy_continue),
            buttonSecondaryText = stringResource(R.string.copy_logout_cancel),
            dialogType = DialogType.INFO,
            onConfirmLogout = {
                showConfirmDialog = false
                viewModel.onSave()
            },
            onDismissDialog = {
                showConfirmDialog = false
            },
        )
    }

    if (showRolloverConfirmDialog && !state.isLoading) {
        ConfirmationDialog(
            title = stringResource(R.string.copy_rollover_warning_title),
            message = stringResource(R.string.copy_rollover_warning_message),
            buttonPrimaryText = stringResource(R.string.copy_continue),
            buttonSecondaryText = stringResource(R.string.copy_logout_cancel),
            dialogType = DialogType.WARNING,
            onConfirmLogout = {
                showRolloverConfirmDialog = false
                viewModel.onSave()
            },
            onDismissDialog = {
                showRolloverConfirmDialog = false
            },
        )
    }

    if (showEditConfirmDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.copy_enable_edit_title),
            message = stringResource(R.string.copy_enable_edit_message),
            buttonPrimaryText = stringResource(R.string.copy_continue),
            buttonSecondaryText = stringResource(R.string.copy_logout_cancel),
            dialogType = DialogType.WARNING,
            onConfirmLogout = {
                showEditConfirmDialog = false
                viewModel.onEditMode()
            },
            onDismissDialog = {
                showEditConfirmDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingFormContent(
    state: ReadingFormUiState,
    onBackAction: () -> Unit = {},
    onSaveAction: () -> Unit = {},
    onEditAction: () -> Unit = {},
    onSerialChange: (String) -> Unit = {},
    onMeterReadingChange: (String) -> Unit = {},
    onAbnormalConsumptionChange: (Boolean) -> Unit = {},
    onObservationsChange: (String) -> Unit = {},
    onMeterStateChange: (Int?) -> Unit = {},
) {
    val focusRequestSerial = remember { FocusRequester() }
    val focusRequestMeterReading = remember { FocusRequester() }
    val focusRequestObservations = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showScannerDisabledMessage by remember { mutableStateOf(false) }
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color.LightGray,
        unfocusedBorderColor = Color.DarkGray,
        cursorColor = Color.White,
        focusedLabelColor = Color.LightGray,
        unfocusedLabelColor = Color.DarkGray,
        focusedContainerColor = Color(0xFF3A3A4C),
        unfocusedContainerColor = Color(0xFF3A3A4C),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        disabledTextColor = Color.White,
        errorTextColor = Color.White,
        errorContainerColor = Color(0xFF3A3A4C),
        errorCursorColor = Color.White,
        errorLabelColor = Color.LightGray
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_form_title),
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackAction) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = secondaryDarkColor
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primaryDarkColor)
                    .padding(16.dp)
                    .imePadding()
            ) {
                if (state.hasExistingReading && !state.isEditMode) {
                    Button(
                        onClick = onEditAction,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tertiaryDarkColor,
                            contentColor = Color.White,
                            disabledContainerColor = Color.LightGray
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = stringResource(R.string.copy_edit_data))
                    }
                } else {
                    Button(
                        enabled = state.enableSave,
                        onClick = onSaveAction,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tertiaryDarkColor,
                            contentColor = Color.White,
                            disabledContainerColor = Color.LightGray
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = stringResource(R.string.copy_save))
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(primaryDarkColor)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val syncFailed = state.readingFormData?.syncFailed == true
            val syncErrorMsg = state.readingFormData?.syncErrorMessage
            if (syncFailed && !syncErrorMsg.isNullOrEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .background(Color(0x1AD32F2F), shape = RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFD32F2F), shape = RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Error de sincronización",
                            tint = Color(0xFFFF8A80),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Error de Sincronización",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = syncErrorMsg,
                                color = Color(0xFFFF8A80),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Modifica el formulario y guarda para habilitar la sincronización de esta lectura.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = secondaryDarkColor,
                    contentColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = state.serial,
                        onValueChange = onSerialChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .let {
                                if (state.serial.isEmpty()) it.focusRequester(
                                    focusRequestSerial
                                ) else it
                            },
                        enabled = state.isFormEnabled,
                        maxLines = 1,
                        singleLine = true,
                        label = {
                            Text(
                                text = stringResource(R.string.meter_reading_hint),
                                color = Color.LightGray
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                focusRequestMeterReading.requestFocus()
                            }
                        ),
                        trailingIcon = {
                            val isScannerEnabled = state.serial.isEmpty() && state.isFormEnabled
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isScannerEnabled) tertiaryDarkColor else Color.Gray,
                                    contentColor = if (isScannerEnabled) Color.White else Color.DarkGray
                                ),
                                elevation = CardDefaults.cardElevation(2.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isScannerEnabled) {
                                            showBarcodeScanner = true
                                        } else {
                                            showScannerDisabledMessage = true
                                        }
                                    },
                                    enabled = true
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Escanear código de barras",
                                        tint = if (isScannerEnabled) Color.White else Color.DarkGray
                                    )
                                }
                            }
                        },
                        colors = textFieldColors
                    )

                    OutlinedTextField(
                        value = "${state.prevReading} m³",
                        onValueChange = onSerialChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        label = {
                            Text(
                                text = stringResource(R.string.copy_reading_last),
                                color = Color.LightGray
                            )
                        },
                        colors = textFieldColors
                    )

                    OutlinedTextField(
                        value = state.meterReading,
                        onValueChange = onMeterReadingChange,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequestMeterReading),
                        enabled = !state.isMeterReadingDisabled,
                        label = {
                            Text(
                                text = stringResource(R.string.reading_input_label),
                                color = Color.LightGray
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                focusRequestObservations.requestFocus()
                            }
                        ),
                        isError = state.isReadingInvalid,
                        supportingText = when {
                            state.isReadingInvalid -> {
                                {
                                    Text(
                                        text = state.readingErrorMessage.orEmpty(),
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            state.isRollover -> {
                                {
                                    Text(
                                        text = state.readingWarningMessage.orEmpty(),
                                        color = Color(0xFFFFB74D)
                                    )
                                }
                            }
                            else -> null
                        },
                        colors = textFieldColors
                    )

                    // Opciones para estado del medidor desde la configuración
                    val meterStateOptions = state.config?.config?.estadosMedidor.orEmpty()
                    if (meterStateOptions.isNotEmpty()) {
                        GenericDropdown(
                            items = meterStateOptions,
                            selectedItem = state.meterStateId?.let { id ->
                                state.config?.config?.estadosMedidor?.find { it.id == id }
                            },
                            onItemSelected = { selected ->
                                onMeterStateChange(selected.id)
                            },
                            enabled = state.isFormEnabled,
                            label = "Estado del medidor",
                            placeholder = "Seleccionar...",
                            itemToString = { it.descripcion.orEmpty() }
                        )
                    }

                    // Opciones para consumo anormal
                    val highLabel = stringResource(R.string.abnormal_consumption_high)
                    val lowLabel = stringResource(R.string.abnormal_consumption_low)
                    val abnormalConsumptionOptions = remember(highLabel, lowLabel) {
                        listOf(highLabel to true, lowLabel to false)
                    }

                    GenericDropdown(
                        items = abnormalConsumptionOptions,
                        selectedItem = state.abnormalConsumption?.let { abnormal ->
                            abnormalConsumptionOptions.find { it.second == abnormal }
                        },
                        onItemSelected = { selected ->
                            onAbnormalConsumptionChange(selected.second)
                        },
                        enabled = state.isFormEnabled,
                        label = stringResource(R.string.abnormal_consumption_optional),
                        placeholder = "Seleccionar...",
                        itemToString = { it.first }
                    )

                    OutlinedTextField(
                        value = state.observations,
                        onValueChange = onObservationsChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp)
                            .focusRequester(focusRequestObservations),
                        enabled = state.isFormEnabled,
                        label = {
                            Text(
                                text = stringResource(R.string.observations_optional),
                                color = Color.LightGray
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                            }
                        ),
                        colors = textFieldColors
                    )
                }
            }
        }
    }

    LaunchedEffect(state.route) {
        if (state.route != null) {
            if (state.hasExistingReading) {
                focusManager.clearFocus()
            } else {
                delay(50)
                if (state.serial.isEmpty()) {
                    focusRequestSerial.requestFocus()
                } else {
                    focusRequestMeterReading.requestFocus()
                }
            }
        }
    }

    // Cerrar teclado cuando se abre el escáner
    LaunchedEffect(showBarcodeScanner) {
        if (showBarcodeScanner) {
            focusManager.clearFocus()
        }
    }

    // Barcode Scanner Overlay
    if (showBarcodeScanner) {
        BarcodeScannerScreen(
            onBarcodeScanned = { scannedValue ->
                onSerialChange(scannedValue)
            },
            onClose = { showBarcodeScanner = false }
        )
    }

    // Mensaje cuando el escáner está deshabilitado
    if (showScannerDisabledMessage) {
        SnackBarWidget(
            message = "El escáner solo está disponible cuando no hay un serial registrado",
            onDismissListener = { showScannerDisabledMessage = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReadingFormContentPreview() {
    AquaPlusTheme {
        ReadingFormContent(
            state = ReadingFormUiState(),
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReadingFormContentSavedPreview() {
    AquaPlusTheme {
        ReadingFormContent(
            state = ReadingFormUiState(
                serial = "123456",
                meterReading = "100",
                isEditMode = false,
                readingFormData = com.codemakers.aquaplus.domain.models.ReadingFormData(
                    id = 1,
                    personId = 1,
                    employeeRouteId = 1,
                    meterReading = "100",
                    abnormalConsumption = null,
                    observations = "",
                    date = java.time.LocalDate.now(),
                    isSynced = false,
                    serial = "123456",
                    meterStateId = null,
                    usuarioCreacion = ""
                )
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReadingFormContentEditingPreview() {
    AquaPlusTheme {
        ReadingFormContent(
            state = ReadingFormUiState(
                serial = "123456",
                meterReading = "100",
                isEditMode = true,
                readingFormData = com.codemakers.aquaplus.domain.models.ReadingFormData(
                    id = 1,
                    personId = 1,
                    employeeRouteId = 1,
                    meterReading = "100",
                    abnormalConsumption = null,
                    observations = "",
                    date = java.time.LocalDate.now(),
                    isSynced = false,
                    serial = "123456",
                    meterStateId = null,
                    usuarioCreacion = ""
                )
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReadingFormContentRolloverPreview() {
    AquaPlusTheme {
        ReadingFormContent(
            state = ReadingFormUiState(
                serial = "123456",
                meterReading = "25",
                route = com.codemakers.aquaplus.domain.models.EmployeeRoute(
                    id = 1,
                    empresa = null,
                    contador = com.codemakers.aquaplus.domain.models.Contador(
                        id = 1,
                        nuid = 12345L,
                        ruta = "A-1",
                        serial = "123456",
                        digitos = 3,
                        estrato = 1,
                        idTipoUso = 1,
                        matricula = "MAT-1",
                        nombreTipoUso = "Residencial",
                        idTipoContador = 1,
                        tarifaContador = null,
                        tarifaConcepto = null,
                        deudaAbonoSaldo = null,
                        promedioConsumo = 15.0,
                        fechaInstalacion = "",
                        historicoConsumo = null,
                        idEstadoContador = 1,
                        lecturaProyectada = 0.0,
                        nombreTipoContador = "Mecánico",
                        nombreEstadoContador = "Activo"
                    ),
                    codFactura = "FAC-1",
                    codConvenio = "COV-1",
                    ultimaFactura = com.codemakers.aquaplus.domain.models.UltimaFactura(
                        fecha = "2026-05-01",
                        codigo = "UF-1",
                        precio = 10000.0,
                        lectura = 980.0
                    ),
                    personaCliente = null,
                    periodoFacturado = "Mayo 2026",
                    codigoBarras = "",
                    estadoFactura = null,
                )
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReadingFormContentSyncErrorPreview() {
    AquaPlusTheme {
        ReadingFormContent(
            state = ReadingFormUiState(
                serial = "123456",
                meterReading = "100",
                readingFormData = com.codemakers.aquaplus.domain.models.ReadingFormData(
                    id = 1,
                    personId = 1,
                    employeeRouteId = 1,
                    meterReading = "100",
                    abnormalConsumption = null,
                    observations = "Observación de prueba",
                    date = java.time.LocalDate.now(),
                    isSynced = false,
                    syncFailed = true,
                    syncErrorMessage = "ECC inactivo o inexistente (id=99)",
                    serial = "123456",
                    meterStateId = null,
                    usuarioCreacion = ""
                )
            ),
        )
    }
}
