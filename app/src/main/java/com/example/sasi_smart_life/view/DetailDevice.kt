package com.example.sasi_smart_life.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.sasi_smart_life.data.models.Device
import com.example.sasi_smart_life.data.models.DeviceCategory
import com.example.sasi_smart_life.data.models.DoorSensorLog
import com.example.sasi_smart_life.data.models.Employee
import com.example.sasi_smart_life.data.models.Schedule
import com.example.sasi_smart_life.data.models.SmartLockLog
import com.example.sasi_smart_life.view.theme.sasiColor
import com.example.sasi_smart_life.viewModel.MainViewModel
import com.example.sasi_smart_life.viewModel.TuyaViewModel
import com.example.sasi_smart_life.viewModel.WifiSignalUiState
import com.thingclips.smart.call.module.api.util.ThingCallModuleUtil.Companion.currentTime
import com.thingclips.smart.home.sdk.ThingHomeSdk
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Data class to hold context for the Time Picker
data class TimePickerContext(val day: String, val type: String) // type can be "On" or "Off"

@Composable
fun DetailDeviceDialog(
    device: Device,
    viewModel: MainViewModel,
    tuyaViewModel: TuyaViewModel,
    devId: String?,
    onBack: () -> Unit,
    categories: List<DeviceCategory>,
){
    val appState by viewModel.uiState.collectAsState()
    val wifiState by tuyaViewModel.wifiSignalState.collectAsState()
    val userMap by viewModel.userMappingState.collectAsState()
    val currentDevice = appState.devices.find { it.devId == devId }
    if (currentDevice == null) {
        Dialog(onDismissRequest = onBack) {
            Card(modifier = Modifier.padding(16.dp)) {
                Text(text = "Device not found.", modifier = Modifier.padding(16.dp))
            }
        }
        return
    }
    val categoryData = categories.find { it.categoryId == device.category }
    val finalImageUrl = if (device.isTuya && !device.tuyaInfo?.iconUrl.isNullOrEmpty()) {
        device.tuyaInfo.iconUrl
    } else {
        categoryData?.imageUrlOn
    }
    val categoryName = categories.find { it.categoryId == currentDevice.category }?.name

    var showEditDialog by remember { mutableStateOf(false) }
    var deviceToEdit by remember { mutableStateOf<Device?>(null) }

    if (showEditDialog && deviceToEdit != null) {
        EditDeviceDialog(
            mainViewModel = viewModel,
            currentName = deviceToEdit!!.name,
            currentCategory = deviceToEdit!!.category,
            onDismissRequest = { showEditDialog = false },
            onSave = { newName, newCategory ->
                viewModel.updateDevice(deviceToEdit!!.devId, newName, newCategory)
                showEditDialog = false
            }
        )
    }

    if (wifiState.isLoading || wifiState.signalValue != null || wifiState.error != null) {
        WifiResultDialog(
            state = wifiState,
            onDismiss = { tuyaViewModel.resetWifiSignalState() },
            onRetry = { tuyaViewModel.checkWifiSignal(currentDevice.devId) }
        )
    }

    LaunchedEffect(devId) {
        viewModel.loadDeviceUsers(currentDevice.devId)
    }

    Dialog(onDismissRequest = onBack) {
        Card(
            modifier = Modifier
                .fillMaxWidth(1f)
                .fillMaxHeight(0.8f),
            colors = CardDefaults.cardColors(containerColor = sasiColor.grey50),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Device Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
                // Header Info Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(BorderStroke(1.dp, Color(0xFFCCC1FF)), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFF7F8FF),
                                        Color(0xFF9F90F4)
                                    )
                                )
                            )
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = finalImageUrl,
                            contentDescription = "Device Image",
                            modifier = Modifier
                                .size(60.dp)
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .weight(0.1f)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(0.65f)) {
                            Row {
                                Text(currentDevice.name, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        showEditDialog = true
                                        deviceToEdit = currentDevice
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        tint = sasiColor.yellow500,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = categoryName ?: "Tuya Device",
                                style = MaterialTheme.typography.labelMedium,
                                color = sasiColor.black300,
                            )
                            if (device.isTuya) {
                                Text(
                                    text = "MAC: ${currentDevice.tuyaInfo?.mac}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = sasiColor.black300,
                                )
                                Text(
                                    text = "DevId: ${currentDevice.devId}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = sasiColor.black300,
                                )
//                                Button(onClick = { tuyaViewModel.checkWifiSignal(currentDevice.devId) }) {
//                                    Text("Cek Sinyal Wifi")
//                                }
                            }
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier.weight(0.25f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = "Usage Icon",
                                        tint = sasiColor.yellow50,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(shape = CircleShape)
                                            .background(sasiColor.yellow500)
                                            .padding(2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column(verticalArrangement = Arrangement.Center) {
                                        Text(
                                            "This Month",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                platformStyle = PlatformTextStyle(
                                                    includeFontPadding = false
                                                )
                                            ),
                                            color = Color.Gray
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "825.40",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                " kWh",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = sasiColor.grey600)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "IDR. 700.000",
                                    color = sasiColor.purple500,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        platformStyle = PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                    )
                                )
                            }
                        }
                    }
                }

                var selectedTab by remember { mutableStateOf("Information") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(){
                        val buttonShape = RoundedCornerShape(50)
                        Text(
                            "Information",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedTab == "Information") sasiColor.blue50 else sasiColor.black300,
                            modifier = Modifier
                                .clip(buttonShape)
                                .clickable { selectedTab = "Information" }
                                .background(if (selectedTab == "Information") sasiColor.blue500 else Color.Transparent)
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (selectedTab == "Information") Color.Transparent else sasiColor.grey600
                                    ),
                                    buttonShape
                                )
                                .padding(horizontal = 12.dp),)
                        Spacer(modifier = Modifier.width(8.dp))
                        if (device.isTuya){
                            if(device.tuyaInfo?.category == "ms" ||
                                device.tuyaInfo?.category == "mk"
                                ){
                                Text(
                                    "Access",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedTab == "Access") sasiColor.blue50 else sasiColor.black300,
                                    modifier = Modifier
                                        .clip(buttonShape)
                                        .clickable { selectedTab = "Access" }
                                        .background(if (selectedTab == "Access") sasiColor.blue500 else Color.Transparent)
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (selectedTab == "Access") Color.Transparent else sasiColor.grey600
                                            ),
                                            buttonShape
                                        )
                                        .padding(horizontal = 12.dp)
                                )
                            }
                            if(device.tuyaInfo?.category == "wsdcg" ){
                                Text(
                                    "Setting",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedTab == "Setting") sasiColor.blue50 else sasiColor.black300,
                                    modifier = Modifier
                                        .clip(buttonShape)
                                        .clickable { selectedTab = "Setting" }
                                        .background(if (selectedTab == "Setting") sasiColor.blue500 else Color.Transparent)
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (selectedTab == "Setting") Color.Transparent else sasiColor.grey600
                                            ),
                                            buttonShape
                                        )
                                        .padding(horizontal = 12.dp)
                                )
                            }
                        } else {
                            Text(
                                "Schedule",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedTab == "Schedule") sasiColor.blue50 else sasiColor.black300,
                                modifier = Modifier
                                    .clip(buttonShape)
                                    .clickable { selectedTab = "Schedule" }
                                    .background(if (selectedTab == "Schedule") sasiColor.blue500 else Color.Transparent)
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            if (selectedTab == "Schedule") Color.Transparent else sasiColor.grey600
                                        ),
                                        buttonShape
                                    )
                                    .padding(horizontal = 12.dp)
                            )
                        }

                    }
//                    Text(
//                        "Unlink",
//                        style = MaterialTheme.typography.bodySmall,
//                        color = sasiColor.red500,
//                        modifier = Modifier
//                            .clickable { }
//                            .padding(horizontal = 12.dp),
//                        textDecoration = TextDecoration.Underline
//                    )
                }

                if (selectedTab == "Schedule") {
                    ScheduleTab(
                        modifier = Modifier.weight(1f),
                        device = currentDevice,
                        viewModel = viewModel
                    )
                }

                if (selectedTab == "Information" && currentDevice.isTuya == true) {
                    if (currentDevice.tuyaInfo?.category == "ms" ||
                        currentDevice.tuyaInfo?.category == "mk"
                    ) {
                        SmartLockInformation(
                            device = currentDevice,
                            viewModel = viewModel,
                            userMap = userMap
                        )
                    }
                    if(currentDevice.tuyaInfo?.category == "mcs"){
                        DoorSensorInformation(
                            device = currentDevice,
                            viewModel = viewModel
                        )
                    }
                    if(currentDevice.tuyaInfo?.category == "wsdcg"){
                        TempSensorInformation(
                            device = currentDevice,
                            viewModel = viewModel
                        )
                    }
                } else if (selectedTab == "Information") {
                    InformationTabContent(
                        modifier = Modifier.weight(1f),
                        device = currentDevice,
                        categories = categories,
                        viewModel = viewModel
                    )
                }

                if(selectedTab == "Setting"){
                    if(currentDevice.tuyaInfo?.category == "wsdcg"){
                        TempSensorSetting(
                            device = currentDevice,
                            viewModel = tuyaViewModel
                        )
                    }
                }

                if(selectedTab == "Access"){
                    AccessTabContent(
                        userMap = userMap,
                        mainViewModel = viewModel,
                        devId = currentDevice.devId,
                    )
                }
            }
        }
    }
}

@Composable
fun WifiResultDialog(
    state: WifiSignalUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        icon = {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.size(36.dp), color = sasiColor.purple500)
                state.error != null -> Icon(Icons.Default.SignalWifiOff, contentDescription = null, tint = sasiColor.red500)
                else -> Icon(Icons.Default.SignalWifi4Bar, contentDescription = null, tint = sasiColor.green500) // Pastikan ada warna ini atau pakai Color.Green
            }
        },
        title = {
            val titleText = when {
                state.isLoading -> "Memeriksa Sinyal..."
                state.error != null -> "Gagal"
                else -> "Kuat Sinyal"
            }
            Text(text = titleText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (state.isLoading) {
                    Text("Sedang menghubungi device...", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tips: Jika sensor baterai, pastikan layar menyala / trigger sensor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                } else if (state.error != null) {
                    Text(state.error, color = sasiColor.red500, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Device mungkin Offline/Sleep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                } else {
                    // HASIL SUKSES
                    Text(
                        text = state.signalValue ?: "Unknown",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = sasiColor.purple500
                    )
                    Text("Skala 0-100", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
        },
        confirmButton = {
            if (!state.isLoading) {
                TextButton(onClick = onDismiss) {
                    Text("Tutup", color = sasiColor.blue500)
                }
            }
        },
        dismissButton = {
            if (state.error != null) {
                TextButton(onClick = onRetry) {
                    Text("Coba Lagi", color = sasiColor.blue500)
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDeviceDialog(
    mainViewModel: MainViewModel,
    currentName: String,
    currentCategory: String?,
    onDismissRequest: () -> Unit,
    onSave: (newName: String, newCategory: String) -> Unit
) {

    val appState by mainViewModel.uiState.collectAsState()

    val initialCategory = remember(appState.categories, currentCategory) {
        appState.categories.find { it.categoryId == currentCategory }
    }

    var name by remember { mutableStateOf(currentName) }
    var selectedCategory by remember { mutableStateOf<DeviceCategory?>(initialCategory) }
    var isCategoryDropdownExpanded by remember { mutableStateOf(false) }

    val colorTextfield = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = sasiColor.purple500,
        unfocusedBorderColor = sasiColor.black300,
        cursorColor = sasiColor.purple500,
        focusedLabelColor = sasiColor.black300,
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .fillMaxHeight(0.45f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Edit Device Information",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Column (modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Enter Location Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = sasiColor.purple500,
                            unfocusedBorderColor = sasiColor.black300,
                            cursorColor = sasiColor.purple500,
                            focusedLabelColor = sasiColor.black300,
                        )
                    )
                    ExposedDropdownMenuBox(
                        expanded = isCategoryDropdownExpanded,
                        onExpandedChange = { isCategoryDropdownExpanded = !isCategoryDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCategoryDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            colors = colorTextfield
                        )
                        ExposedDropdownMenu(
                            expanded = isCategoryDropdownExpanded,
                            onDismissRequest = { isCategoryDropdownExpanded = false },
                            containerColor = sasiColor.grey50,
                        ) {
                            appState.categories.forEach { category ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        AsyncImage(
                                            model = category.imageUrlOn,
                                            contentDescription = category.name,
                                            modifier = Modifier.size(24.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    },
                                    text = { Text(category.name) },
                                    onClick = {
                                        selectedCategory = category
                                        isCategoryDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = sasiColor.red50)
                    ) {
                        Text("Cancel", color = sasiColor.red500)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(name, selectedCategory?.categoryId ?: "")
                                onDismissRequest()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = sasiColor.blue500),
                        enabled = name.isNotBlank()
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleTab(
    modifier: Modifier = Modifier,
    device: Device,
    viewModel: MainViewModel
) {
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val scheduleMap = device.schedule ?: emptyMap()
    var timePickerContext by remember { mutableStateOf<TimePickerContext?>(null) }

    if (timePickerContext != null) {
        val context = timePickerContext!!
        val initialTime = scheduleMap[context.day]?.let {
            if (context.type == "On") it.On else it.Off
        } ?: "00:00"

        // FIX: Split by '.' and handle potential parsing errors gracefully.
        val timeParts = initialTime.split('.').mapNotNull { it.toIntOrNull() }
        val initialHour = timeParts.getOrNull(0) ?: 0
        val initialMinute = timeParts.getOrNull(1) ?: 0

        TimePickerDialog(
            initialHour = initialHour,
            initialMinute = initialMinute,
            onDismissRequest = { timePickerContext = null },
            onTimeSelected = { hour, minute ->
                val newTime = String.format("%02d.%02d", hour, minute) // Save with dot
                val update = mapOf(context.day to mapOf(context.type to newTime))
                viewModel.updateDeviceSchedule(device.devId, update)
                timePickerContext = null
            }
        )
    }

    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(days) { day ->
            ScheduleItem(
                day = day,
                schedule = scheduleMap[day],
                onStatusClick = {
                    val currentStatus = scheduleMap[day]?.Status ?: 0
                    val newStatus = if (currentStatus == 1) 0 else 1
                    val update = mapOf(day to mapOf("Status" to newStatus))
                    viewModel.updateDeviceSchedule(device.devId, update)
                },
                onTimeClick = { type ->
                    timePickerContext = TimePickerContext(day, type)
                }
            )
        }
    }
}

@Composable
fun ScheduleItem(
    day: String,
    schedule: Schedule?,
    onStatusClick: () -> Unit,
    onTimeClick: (type: String) -> Unit
) {
    val status = schedule?.Status == 1
    val textColor = if (status) sasiColor.blue50 else sasiColor.black500
    val bg = if(status) sasiColor.blue500 else Color.Transparent


    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                //Icon(Icons.Default.CalendarToday, contentDescription = "Day", tint = Color.Gray)
                Text(
                    text = day,
                    color = textColor,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clip(shape = RoundedCornerShape(50))
                        .background(bg)
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .clickable { onStatusClick() }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Timer, contentDescription = "On", tint = sasiColor.green800,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("ON", style = MaterialTheme.typography.labelSmall)
                    Text(
                        schedule?.On ?: "--:--",
                        fontWeight = FontWeight.Bold,
                        color = sasiColor.green500,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            platformStyle = PlatformTextStyle(
                                includeFontPadding = false
                            )
                        ),
                        modifier = Modifier.clip(RoundedCornerShape(4.dp))
                            .background(sasiColor.grey500)
                            .padding(6.dp)
                            .clickable { onTimeClick("On") }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Timer, contentDescription = "Off", tint = sasiColor.red800,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("OFF", style = MaterialTheme.typography.labelSmall)
                    Text(
                        schedule?.Off ?: "--:--",
                        fontWeight = FontWeight.Bold,
                        color = sasiColor.red500,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            platformStyle = PlatformTextStyle(
                                includeFontPadding = false
                            )
                        ),
                        modifier = Modifier.clip(RoundedCornerShape(4.dp))
                            .background(sasiColor.grey500)
                            .padding(6.dp)
                            .clickable { onTimeClick("Off") }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismissRequest: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)

    Dialog(onDismissRequest = onDismissRequest) {
        Card (
            colors = CardDefaults.cardColors(containerColor = sasiColor.grey50),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Select Time", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = sasiColor.purple50,
                        clockDialSelectedContentColor = sasiColor.purple50,
                        selectorColor = sasiColor.purple500,
                        timeSelectorSelectedContainerColor = sasiColor.purple500,
                        timeSelectorSelectedContentColor = sasiColor.purple50,
                        timeSelectorUnselectedContainerColor = sasiColor.purple300,
                        timeSelectorUnselectedContentColor = sasiColor.purple50
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = onDismissRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = sasiColor.blue500
                        )
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onTimeSelected(timePickerState.hour, timePickerState.minute) }
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }
}


@Composable
private fun Information(device: Device, categories: List<DeviceCategory>){
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(device.nodes) { node ->
            val category = categories.find { it.categoryId == node.categoryId }
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = sasiColor.grey50),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, sasiColor.grey600)

            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = category?.imageUrlOn,
                        contentDescription = "Node Image",
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = category?.name ?: "Unknown",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun InformationTabContent(
    modifier: Modifier = Modifier,
    device: Device,
    categories: List<DeviceCategory>,
    viewModel: MainViewModel
) {
    var showAddNodeDialog by remember { mutableStateOf(false) }

    if (showAddNodeDialog) {
        AddNodeDialog(
            categories = categories,
            onDismissRequest = { showAddNodeDialog = false },
            onCategorySelected = { category ->
                viewModel.addNodeToDevice(device.devId, category.categoryId)
                showAddNodeDialog = false
            }
        )
    }

    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f)) {
            Information(device = device, categories = categories)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { showAddNodeDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = sasiColor.blue500)
        ) {
            Text("Add New Node")
        }
    }
}

@Composable
fun AddNodeDialog(
    categories: List<DeviceCategory>,
    onDismissRequest: () -> Unit,
    onCategorySelected: (DeviceCategory) -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier.fillMaxHeight(0.7f),
            colors = CardDefaults.cardColors(containerColor = sasiColor.grey50)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Select Category for New Node",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        Card(
                            modifier = Modifier.clickable { onCategorySelected(category) },
                            colors = CardDefaults.cardColors(containerColor = sasiColor.grey50),
                            elevation = CardDefaults.cardElevation(2.dp),
                            border = BorderStroke(0.5.dp, sasiColor.grey600)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AsyncImage(
                                    model = category?.imageUrlOn,
                                    contentDescription = "Node Image",
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    category.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
fun SmartLockInformation(
    device: Device,
    viewModel: MainViewModel,
    userMap: Map<String, String> = emptyMap()
) {
    val activeEmployees by viewModel.activeEmployees.collectAsState()
    val employeeById = remember(activeEmployees) {
        activeEmployees.associateBy { it.id.toString() }
    }
    val employeeByName = remember(activeEmployees) {
        activeEmployees.associateBy { it.name.trim().lowercase() }
    }

    LaunchedEffect(device.devId) {
        viewModel.listenToSmartLockLogs(device.devId)
        if (activeEmployees.isEmpty()) {
            viewModel.fetchActiveEmployees()
        }
    }

    val logs by viewModel.smartLockLogs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        if (logs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada riwayat akses", color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs) { log ->
                    val employeeFromMapping = log.userId
                        .takeIf { it.isNotBlank() }
                        ?.let { userMap[it] }
                        ?.let { employeeById[it] }
                    val employeeFromDesc = if (employeeFromMapping == null) {
                        val nameFromDesc = log.description
                            .removePrefix("Dibuka oleh ")
                            .trim()
                            .lowercase()
                        employeeByName[nameFromDesc]
                    } else {
                        null
                    }
                    val resolvedEmployee = employeeFromMapping ?: employeeFromDesc

                    SmartLockLogItem(
                        log = log,
                        fotoUrl = resolvedEmployee?.foto
                    )
                }
            }
        }
    }
}

@Composable
fun SmartLockLogItem(
    log: SmartLockLog,
    fotoUrl: String? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconConfig = when (log.method) {
                "CARD" -> Pair(Icons.Default.CreditCard, Color(0xFF3F51B5))
                "FINGERPRINT" -> Pair(Icons.Default.Fingerprint, Color(0xFFE91E63))
                "PASSWORD", "PIN" -> Pair(Icons.Default.Pin, Color(0xFFFF9800))
                "APP" -> Pair(Icons.Default.Smartphone, Color(0xFF4CAF50))
                else -> Pair(Icons.Default.LockOpen, Color.Gray)
            }

            EmployeeAvatar(
                fotoUrl = fotoUrl,
                isNamed = !fotoUrl.isNullOrBlank(),
                modifier = Modifier.size(42.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // 2. DESKRIPSI & WAKTU
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = log.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(color = Color.White, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconConfig.first,
                    contentDescription = log.method,
                    tint = iconConfig.second,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AccessTabContent(
    userMap: Map<String, String>,
    mainViewModel: MainViewModel,
    devId: String,
) {
    val activeEmployees by mainViewModel.activeEmployees.collectAsState()
    val isEmployeesLoading by mainViewModel.isEmployeesLoading.collectAsState()
    val employeesError by mainViewModel.employeesError.collectAsState()

    val employeeById = remember(activeEmployees) {
        activeEmployees.associateBy { it.id.toString() }
    }

    LaunchedEffect(Unit) {
        if (activeEmployees.isEmpty()) {
            mainViewModel.fetchActiveEmployees()
        }
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var selectedUser by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (showDeleteDialog && selectedUser != null) {
        val (userId, storedValue) = selectedUser!!
        val resolvedName = employeeById[storedValue]?.name ?: storedValue

        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "Hapus User?") },
            text = {
                Text("Apakah Anda yakin ingin menghapus akses untuk '$resolvedName' (ID: $userId)? Riwayat log tidak akan hilang, hanya nama mappingnya.")
            },
            containerColor = Color.White,
            confirmButton = {
                Button(
                    onClick = {
                        mainViewModel.deleteDeviceUser(devId, userId)
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sasiColor.red500)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = sasiColor.red50)
                ) {
                    Text("Batal", color = sasiColor.red500)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (userMap.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada user terdaftar.", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp)
            ) {
                items(userMap.toList()) { (userId, storedValue) ->
                    val employee = employeeById[storedValue]
                    val isNumericStored = storedValue.all { it.isDigit() }
                    val displayName = when {
                        employee != null -> employee.name
                        isNumericStored && activeEmployees.isNotEmpty() -> "Employee #$storedValue"
                        else -> storedValue
                    }
                    val statusLabel = when {
                        employee?.statusEmployee?.label?.isNotBlank() == true -> employee.statusEmployee.label
                        isNumericStored && activeEmployees.isNotEmpty() -> "Inactive"
                        else -> null
                    }

                    val deptLabel = employee?.department?.code
                        ?.takeIf { it.isNotBlank() }
                        ?.let { "$it Dept." }

                    UserGridItem(
                        userId = userId,
                        userName = displayName,
                        fotoUrl = employee?.foto,
                        statusLabel = statusLabel,
                        departmentLabel = deptLabel,
                        isInactive = isNumericStored && activeEmployees.isNotEmpty() && employee == null,
                        onClick = {
                            selectedUser = userId to storedValue
                            showAddEditDialog = true
                        },
                        onLongClick = {
                            selectedUser = userId to storedValue
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = {
                selectedUser = null
                showAddEditDialog = true
            },
            containerColor = sasiColor.blue500,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Tambah User",
                tint = sasiColor.blue50
            )
        }
    }

    if (showAddEditDialog) {
        val initialId = selectedUser?.first ?: ""
        val initialEmployeeId = selectedUser?.second ?: ""

        AddEditUserDialog(
            initialId = initialId,
            initialEmployeeId = initialEmployeeId,
            employees = activeEmployees,
            isLoading = isEmployeesLoading,
            errorMessage = employeesError,
            onRetry = { mainViewModel.fetchActiveEmployees(forceRefresh = true) },
            onDismiss = { showAddEditDialog = false },
            onSave = { newId, employeeId ->
                mainViewModel.addDeviceUser(devId, newId, employeeId)
                showAddEditDialog = false
            }
        )
    }
}

@Composable
fun AddEditUserDialog(
    initialId: String = "",
    initialEmployeeId: String = "",
    employees: List<Employee>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var id by remember { mutableStateOf(initialId) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedEmployee by remember(employees, initialEmployeeId) {
        mutableStateOf(employees.find { it.id.toString() == initialEmployeeId })
    }
    val isEditMode = initialId.isNotEmpty()

    val filteredEmployees = remember(employees, searchQuery) {
        if (searchQuery.isBlank()) {
            employees
        } else {
            val q = searchQuery.trim().lowercase()
            employees.filter { emp ->
                emp.name.lowercase().contains(q) ||
                    emp.nip.lowercase().contains(q) ||
                    (emp.department?.code?.lowercase()?.contains(q) == true) ||
                    (emp.department?.name?.lowercase()?.contains(q) == true) ||
                    (emp.statusEmployee?.label?.lowercase()?.contains(q) == true)
            }
        }
    }

    AlertDialog(
        modifier = Modifier.fillMaxWidth(0.6f),
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = if (isEditMode) "Edit User" else "Add User")
                IconButton(onClick = onRetry, enabled = !isLoading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Employee",
                        tint = sasiColor.purple500
                    )
                }
            }
        },
        containerColor = Color.White,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = id,
                    onValueChange = { if (!isEditMode) id = it },
                    label = { Text("ID User") },
                    placeholder = { Text("ID from Smart Lock") },
                    singleLine = true,
                    readOnly = isEditMode,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sasiColor.purple500,
                        unfocusedBorderColor = sasiColor.black300,
                        cursorColor = sasiColor.purple500,
                        focusedLabelColor = sasiColor.black300,
                    ),
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Pilih Karyawan Aktif") },
                    placeholder = { Text("Cari nama, NIP, divisi, atau status...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sasiColor.purple500,
                        unfocusedBorderColor = sasiColor.black300,
                        cursorColor = sasiColor.purple500,
                        focusedLabelColor = sasiColor.black300,
                    ),
                )

                when {
                    isLoading && employees.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = sasiColor.purple500)
                        }
                    }

                    errorMessage != null && employees.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Gagal memuat karyawan: $errorMessage",
                                color = sasiColor.red500,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = onRetry) {
                                Text("Coba Lagi", color = sasiColor.purple500)
                            }
                        }
                    }

                    filteredEmployees.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Karyawan tidak ditemukan",
                                color = Color.Gray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredEmployees, key = { it.id }) { emp ->
                                val isSelected = selectedEmployee?.id == emp.id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) sasiColor.purple50 else Color(0xFFF8F9FA),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) sasiColor.purple500 else Color(0xFFE0E0E0)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedEmployee = emp }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        EmployeeAvatar(
                                            fotoUrl = emp.foto,
                                            isNamed = true,
                                            modifier = Modifier.size(36.dp)
                                        )

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = emp.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val deptText = emp.department?.code
                                                ?.takeIf { it.isNotBlank() }
                                                ?.let { "$it Dept." }
                                                ?: "-"
                                            Text(
                                                text = "NIP: ${emp.nip} • $deptText",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            emp.statusEmployee?.label?.takeIf { it.isNotBlank() }?.let { status ->
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (emp.statusEmployee.code == 4) {
                                                        Color(0xFFE8F5E9)
                                                    } else {
                                                        Color(0xFFFFF3E0)
                                                    }
                                                ) {
                                                    Text(
                                                        text = status,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        color = if (emp.statusEmployee.code == 4) {
                                                            Color(0xFF2E7D32)
                                                        } else {
                                                            Color(0xFFE65100)
                                                        },
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = sasiColor.purple500,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val emp = selectedEmployee
                    if (id.isNotBlank() && emp != null) {
                        onSave(id.trim(), emp.id.toString())
                    }
                },
                enabled = id.isNotBlank() && selectedEmployee != null,
                colors = ButtonDefaults.buttonColors(containerColor = sasiColor.purple500)
            ) {
                Text("Simpan", color = sasiColor.purple50)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = sasiColor.black500)
            }
        }
    )
}

@Composable
private fun EmployeeAvatar(
    fotoUrl: String?,
    isNamed: Boolean,
    isInactive: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                when {
                    isInactive -> Color(0xFFFFEBEE)
                    isNamed -> Color(0xFFE3F2FD)
                    else -> Color(0xFFEEEEEE)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isNamed) Icons.Default.Person else Icons.Default.PersonOutline,
            contentDescription = null,
            tint = when {
                isInactive -> Color(0xFFC62828)
                isNamed -> Color(0xFF1565C0)
                else -> Color.Gray
            }
        )
        if (!isInactive && !fotoUrl.isNullOrBlank()) {
            AsyncImage(
                model = fotoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun UserGridItem(
    userId: String,
    userName: String,
    fotoUrl: String? = null,
    statusLabel: String? = null,
    departmentLabel: String? = null,
    isInactive: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val isNamed = !isInactive && userName != userId && !userName.contains("Unknown", ignoreCase = true)

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmployeeAvatar(
                fotoUrl = fotoUrl,
                isNamed = isNamed,
                isInactive = isInactive,
                modifier = Modifier.size(40.dp)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                val subtitle = if (!departmentLabel.isNullOrBlank()) {
                    "ID: $userId • $departmentLabel"
                } else {
                    "ID: $userId"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!statusLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val badgeBg = when {
                        isInactive -> Color(0xFFFFEBEE)
                        statusLabel.equals("Permanent", ignoreCase = true) -> Color(0xFFE8F5E9)
                        else -> Color(0xFFFFF3E0)
                    }
                    val badgeText = when {
                        isInactive -> Color(0xFFC62828)
                        statusLabel.equals("Permanent", ignoreCase = true) -> Color(0xFF2E7D32)
                        else -> Color(0xFFE65100)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = badgeText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DoorSensorInformation(
    device: Device,
    viewModel: MainViewModel
) {
    LaunchedEffect(device.devId) {
        viewModel.listenToDoorSensorLogs(device.devId)
    }

    val logs by viewModel.doorSensorLogs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // --- List History ---
        if (logs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada riwayat akses", color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs) { log ->
                    DoorSensorLogItem(log)
                }
            }
        }
    }
}

@Composable
fun DoorSensorLogItem(log: DoorSensorLog) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Spacer(modifier = Modifier.width(12.dp))

            // 2. DESKRIPSI & WAKTU
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = log.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun TempSensorInformation(
    device: Device,
    viewModel: MainViewModel
) {
    var currentTime by remember { mutableStateOf("") }
    var currentDayOfWeek by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
            currentDayOfWeek = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time)
            delay(1000)
        }
    }

    val temp = device.tuyaInfo?.temp.toString()
    val hum = device.tuyaInfo?.humidity.toString()

    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth(),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = currentDayOfWeek, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(text = currentTime, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "$temp °C",
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    modifier = Modifier.size(100.dp),
                    tint = Color(0xFF90CAF9)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WeatherStatItem(
                    label = "Temperature",
                    value = "$temp °C",
                    icon = Icons.Default.Thermostat,
                    modifier = Modifier.weight(1f)
                )
                WeatherStatItem(
                    label = "Humidity",
                    value = "$hum %",
                    icon = Icons.Default.WaterDrop,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun WeatherStatItem(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    Surface(
        modifier = modifier.height(110.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (isHighlighted) Color(0xFFD1E9FF) else Color(0xFFF3F7FA)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Column {
                Text(text = label, fontSize = 12.sp, color = Color.Gray)
                Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun TempSensorSetting(
    device: Device,
    viewModel: TuyaViewModel
) {
    var periodicTime by remember { mutableStateOf("60") }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Set Periodic Report Interval (seconds)", style = MaterialTheme.typography.titleSmall)

        Spacer(modifier = Modifier.height(16.dp))

        TextField(
            value = periodicTime,
            onValueChange = { newValue ->
                periodicTime = newValue
            },
            label = { Text("Interval (in sec)") },
            keyboardOptions = KeyboardOptions.Default.copy(
                keyboardType = KeyboardType.Number
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val dpId = "17"
                val value = periodicTime.toInt()
                viewModel.controlDevice(device.devId, dpId, value)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Settings")
        }
    }
}