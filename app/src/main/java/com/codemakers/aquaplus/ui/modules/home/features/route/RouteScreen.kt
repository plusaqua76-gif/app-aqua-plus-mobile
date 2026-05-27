package com.codemakers.aquaplus.ui.modules.home.features.route

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codemakers.aquaplus.R
import com.codemakers.aquaplus.domain.models.EmployeeRoute
import com.codemakers.aquaplus.ui.composables.ClickableTabs
import com.codemakers.aquaplus.ui.composables.ConfirmationDialog
import com.codemakers.aquaplus.ui.composables.DialogType
import com.codemakers.aquaplus.ui.composables.LoadingWidget
import com.codemakers.aquaplus.ui.composables.SnackBarWidget
import com.codemakers.aquaplus.ui.extensions.toCapitalCase
import com.codemakers.aquaplus.ui.theme.primaryDarkColor
import com.codemakers.aquaplus.ui.theme.secondaryDarkColor
import com.codemakers.aquaplus.ui.theme.tertiaryDarkColor
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val routeTabs = listOf("Pendientes", "Completadas")

@Composable
fun RouteScreen(
    viewModel: RouteViewModel = koinViewModel(),
    onNavigateToForm: (employeeRouteId: Int) -> Unit,
    onNavigateToInvoice: (employeeRouteId: Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showLogoutDialog by remember { mutableStateOf(false) }

    RouteContent(
        state = state,
        onSearchChange = viewModel::onSearchChange,
        onFilterChange = viewModel::onFilterChange,
        loadRoutes = { showLogoutDialog = true },
        onNavigateToForm = onNavigateToForm,
        onNavigateToInvoice = onNavigateToInvoice,
    )

    LoadingWidget(isLoading = state.isLoading)

    if (state.error != null) {
        SnackBarWidget(
            message = state.error ?: stringResource(R.string.copy_generic_error),
            onDismissListener = viewModel::cleanError
        )
    }

    if (showLogoutDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.copy_download_route_title),
            message = stringResource(R.string.copy_download_route_message),
            buttonPrimaryText = stringResource(R.string.copy_sync),
            buttonSecondaryText = stringResource(R.string.copy_logout_cancel),
            dialogType = DialogType.WARNING,
            onConfirmLogout = {
                showLogoutDialog = false
                viewModel.loadAllRoutes()
            },
            onDismissDialog = {
                showLogoutDialog = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteContent(
    state: RouteUiState,
    onSearchChange: (String) -> Unit = {},
    onFilterChange: (RouteFilter) -> Unit = {},
    loadRoutes: () -> Unit = {},
    onNavigateToForm: (employeeRouteId: Int) -> Unit = {},
    onNavigateToInvoice: (employeeRouteId: Int) -> Unit = {},
) {
    Scaffold { paddingValues ->
        if (state.allRoutes == null) return@Scaffold

        if (state.allRoutes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(primaryDarkColor)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Cookie,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Color.White
                )
                Text(
                    text = stringResource(R.string.copy_no_routes_found),
                    color = Color.White,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = loadRoutes,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tertiaryDarkColor,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.copy_download_route),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { routeTabs.size })
            val coroutineScope = rememberCoroutineScope()
            var showFilters by remember { mutableStateOf(false) }
            val filtersVisible = showFilters || state.selectedFilter != null
            var toolbarHeightPx by remember { mutableStateOf(0) }
            val toolbarOffsetAnim = remember { Animatable(0f) }
            val nestedScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        val newOffset = (toolbarOffsetAnim.value + available.y)
                            .coerceIn(-toolbarHeightPx.toFloat(), 0f)
                        coroutineScope.launch { toolbarOffsetAnim.snapTo(newOffset) }
                        return Offset.Zero
                    }

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        val target = if (-toolbarOffsetAnim.value > toolbarHeightPx / 2f) {
                            -toolbarHeightPx.toFloat()
                        } else {
                            0f
                        }
                        toolbarOffsetAnim.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow))
                        return Velocity.Zero
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(primaryDarkColor)
                    .padding(paddingValues)
                    .nestedScroll(nestedScrollConnection)
                    .clipToBounds()
            ) {
                // Contenido: tabs + pager desplazados según el tamaño visible de la toolbar
                Column(
                    modifier = Modifier.layout { measurable, constraints ->
                        val topPx = (toolbarHeightPx + toolbarOffsetAnim.value.roundToInt()).coerceAtLeast(0)
                        val placeable = measurable.measure(
                            constraints.copy(maxHeight = (constraints.maxHeight - topPx).coerceAtLeast(0))
                        )
                        layout(placeable.width, constraints.maxHeight) {
                            placeable.placeRelative(0, topPx)
                        }
                    }
                ) {
                    ClickableTabs(
                        selectedItem = pagerState.currentPage,
                        tabsList = routeTabs,
                        onClick = { index ->
                            coroutineScope.launch { pagerState.animateScrollToPage(index) }
                        }
                    )
                    val stableIsInvoiceAvailable = remember(state.allData) { state::isInvoiceAvailable }
                    val stableIsSynced = remember(state.allData) { state::isSynced }
                    val stableGetContadorSerial = remember(state.allData) { state::getContadorSerial }
                    val stableGetSyncFailed = remember(state.allData) { state::getSyncFailed }
                    val stableGetSyncErrorMessage = remember(state.allData) { state::getSyncErrorMessage }
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        RouteListContent(
                            routes = if (page == 0) state.pendingRoutes else state.completedRoutes,
                            isInvoiceAvailable = stableIsInvoiceAvailable,
                            isSynced = stableIsSynced,
                            getContadorSerial = stableGetContadorSerial,
                            getSyncFailed = stableGetSyncFailed,
                            getSyncErrorMessage = stableGetSyncErrorMessage,
                            showSyncStatus = page == 1,
                            onNavigateToForm = onNavigateToForm,
                            onNavigateToInvoice = onNavigateToInvoice
                        )
                    }
                }
                // Toolbar: flota sobre el contenido y se desliza con el scroll
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { toolbarHeightPx = it.size.height }
                        .offset { IntOffset(0, toolbarOffsetAnim.value.roundToInt()) }
                        .background(primaryDarkColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedTextField(
                            value = state.search,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    text = if (state.selectedFilter != null)
                                        "Buscar por ${state.selectedFilter.label.lowercase()}..."
                                    else
                                        stringResource(R.string.copy_input_search),
                                    color = Color.LightGray
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                unfocusedContainerColor = Color(0xFF3A3A4C),
                                focusedContainerColor = Color(0xFF3A3A4C),
                                unfocusedTextColor = Color.White,
                                focusedTextColor = Color.White
                            ),
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = Color.LightGray
                                )
                            },
                            trailingIcon = {
                                if (state.search.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = null,
                                            tint = Color.LightGray
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            modifier = Modifier
                                .background(
                                    color = if (filtersVisible) tertiaryDarkColor else Color(0xFF3A3A4C),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .size(56.dp),
                            onClick = {
                                if (state.selectedFilter == null) showFilters = !showFilters
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FilterList,
                                contentDescription = "Mostrar filtros",
                                modifier = Modifier.size(24.dp),
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            modifier = Modifier
                                .background(
                                    color = Color(0xFF3A3A4C),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .size(56.dp),
                            onClick = loadRoutes
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = Color.White
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = filtersVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RouteFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = state.selectedFilter == filter,
                                    onClick = { onFilterChange(filter) },
                                    label = { Text(filter.label, fontSize = 13.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = tertiaryDarkColor,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFF3A3A4C),
                                        labelColor = Color.LightGray,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = state.selectedFilter == filter,
                                        borderColor = Color.Transparent,
                                        selectedBorderColor = Color.Transparent,
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RouteListContent(
    routes: List<EmployeeRoute>,
    isInvoiceAvailable: (employeeRouteId: Int) -> Boolean,
    isSynced: (employeeRouteId: Int) -> Boolean = { false },
    getContadorSerial: (employeeRouteId: Int) -> String? = { null },
    getSyncFailed: (employeeRouteId: Int) -> Boolean = { false },
    getSyncErrorMessage: (employeeRouteId: Int) -> String? = { null },
    showSyncStatus: Boolean = false,
    onNavigateToForm: (employeeRouteId: Int) -> Unit,
    onNavigateToInvoice: (employeeRouteId: Int) -> Unit,
) {
    if (routes.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sin datos",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            count = routes.size,
            key = { index -> routes[index].id },
            contentType = { "RouteCard" }
        ) { index ->
            val item = routes[index]
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = secondaryDarkColor
                ),
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                onClick = { onNavigateToForm(item.id) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {

                    // Sync status indicator (only for completed routes)
                    if (showSyncStatus) {
                        val synced = isSynced(item.id)
                        val syncFailed = getSyncFailed(item.id)
                        Box(
                            modifier = Modifier
                                .background(
                                    color = when {
                                        synced -> Color(0xFF4CAF50) // Verde: Sincronizado
                                        syncFailed -> Color(0xFFD32F2F) // Rojo: Fallo
                                        else -> Color(0xFFFF9800) // Naranja: Pendiente
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    synced -> Icons.Outlined.CheckCircle
                                    syncFailed -> Icons.Outlined.ErrorOutline
                                    else -> Icons.Outlined.Schedule
                                },
                                contentDescription = when {
                                    synced -> "Sincronizado"
                                    syncFailed -> "Sincronización Fallida"
                                    else -> "Pendiente de sincronizar"
                                },
                                modifier = Modifier.size(20.dp),
                                tint = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f),
                    ) {
                        val addressText = remember(item.id) {
                            "${item.personaCliente?.direccion?.descripcion?.uppercase()}\n${item.personaCliente?.direccion?.corregimiento}, ${item.personaCliente?.direccion?.ciudad}, ${item.personaCliente?.direccion?.departamento}"
                        }
                        val clientText = remember(item.id) {
                            "${item.personaCliente?.primerNombre} ${item.personaCliente?.primerApellido}".toCapitalCase()
                        }
                        Text(
                            text = addressText,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = clientText,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        val serialLabel = stringResource(R.string.copy_serial)
                        val serial = getContadorSerial(item.id)
                        val serialText = remember(item.id, serial) {
                            buildAnnotatedString {
                                withStyle(
                                    style = SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.LightGray
                                    )
                                ) {
                                    append("$serialLabel: ")
                                }
                                withStyle(style = SpanStyle(color = Color.White)) {
                                    append("${serial ?: item.contador?.serial ?: "N/A"} - ${item.contador?.nombreTipoContador}")
                                }
                            }
                        }
                        Text(
                            text = serialText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        val nuidLabel = stringResource(R.string.copy_nuid)
                        val contractLabel = stringResource(R.string.copy_contract)
                        val routeLabel = stringResource(R.string.copy_route)
                        val nuidText = remember(item.id) {
                            buildAnnotatedString {
                                if (item.contador?.ruta != null) {
                                    withStyle(
                                        style = SpanStyle(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.LightGray
                                        )
                                    ) {
                                        append("$routeLabel: ")
                                    }
                                    withStyle(style = SpanStyle(color = Color.White)) {
                                        append("${item.contador.ruta} - ")
                                    }
                                }
                                withStyle(
                                    style = SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.LightGray
                                    )
                                ) {
                                    append("$nuidLabel: ")
                                }
                                withStyle(style = SpanStyle(color = Color.White)) {
                                    append("${item.contador?.nuid ?: "N/A"} - ")
                                }
                                withStyle(
                                    style = SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.LightGray
                                    )
                                ) {
                                    append("$contractLabel: ")
                                }
                                withStyle(style = SpanStyle(color = Color.White)) {
                                    append("${item.contador?.matricula ?: "N/A"}")
                                }
                            }
                        }
                        Text(
                            text = nuidText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        val syncFailed = getSyncFailed(item.id)
                        val syncErrorMsg = getSyncErrorMessage(item.id)
                        if (showSyncStatus && syncFailed && !syncErrorMsg.isNullOrEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0x1AD32F2F), shape = RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFF8A80),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = syncErrorMsg,
                                    color = Color(0xFFFF8A80),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                )
                            }
                        }
                    }

                    if (isInvoiceAvailable(item.id)) {
                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            modifier = Modifier
                                .background(
                                    color = Color.DarkGray,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .size(32.dp),
                            onClick = { onNavigateToInvoice(item.id) },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Receipt,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}