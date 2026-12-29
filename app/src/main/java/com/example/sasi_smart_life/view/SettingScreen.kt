package com.example.sasi_smart_life.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.navigation.NavController
import com.example.sasi_smart_life.data.models.Device
import com.example.sasi_smart_life.data.models.Home
import com.example.sasi_smart_life.data.models.LocationArea
import com.example.sasi_smart_life.data.models.LocationBuilding
import com.example.sasi_smart_life.data.models.Room
import com.example.sasi_smart_life.data.models.SmartScene
import com.example.sasi_smart_life.view.master.BottomNavBar
import com.example.sasi_smart_life.view.master.Header
import com.example.sasi_smart_life.view.theme.sasiColor
import com.example.sasi_smart_life.viewModel.MainViewModel

@Composable
fun SettingScreen(
    viewModel: MainViewModel,
    onNavigateToSettings: (Home) -> Unit,
    navController: NavController,
    currentRoute: String?
) {
    val appState by viewModel.uiState.collectAsState()
    val locationBuildings by viewModel.locationBuildings.collectAsState()
    val locationAreas by viewModel.locationAreas.collectAsState()
    val isLocationsLoading by viewModel.isLocationsLoading.collectAsState()
    val locationsError by viewModel.locationsError.collectAsState()
    val canManage = appState.currentUser?.role != "restricted"
    var showLocationDialog by remember { mutableStateOf(false) }
    var showAddLocationDialog by remember { mutableStateOf(false) }
    var showLinkHomeDialog by remember { mutableStateOf(false) }
    var showAddSceneDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (locationBuildings.isEmpty()) {
            viewModel.fetchLocations()
        }
    }

    if (showLocationDialog) {
        LocationSelectionDialog(
            homes = appState.homes,
            currentHomeId = appState.selectedHomeId?.homeId,
            onDismissRequest = { showLocationDialog = false },
            onLocationSelected = { selectedHome ->
                viewModel.selectHome(selectedHome)
                showLocationDialog = false
            },
            onAddLocationClick = {
                if (canManage) {                       // <-- gate here
                    showLocationDialog = false
                    showAddLocationDialog = true
                }
            },
            onSettingsClick = {
                showLocationDialog = false
                onNavigateToSettings(it)
            },
            onLogoutClick = { viewModel.logout() }
        )
    }

    if (showAddLocationDialog) {
        AddLocationDialog(onDismissRequest = { showAddLocationDialog = false },onSave = { name ->
            viewModel.createHome(name)
        })
    }

    val currentHome = appState.selectedHomeId
    if (showLinkHomeDialog && currentHome != null) {
        LinkHomeLocationDialog(
            home = currentHome,
            buildings = locationBuildings,
            isLoading = isLocationsLoading,
            errorMessage = locationsError,
            onRetry = { viewModel.fetchLocations(forceRefresh = true) },
            onDismiss = { showLinkHomeDialog = false },
            onSave = { customName, locationId ->
                viewModel.updateHomeLocation(currentHome.homeId, customName, locationId) { success, _ ->
                    if (success) {
                        showLinkHomeDialog = false
                    }
                }
            }
        )
    }

//    if (showAddSceneDialog) {
//        AddSmartSceneDialog(
//            devices = appState.devices,
//            rooms = appState.rooms,
//            onDismissRequest = { showAddSceneDialog = false },
//            onSave = { name, ifData, thenActions ->
//                val homeId = appState.selectedHomeId?.homeId
//                if (homeId != null) {
//                    viewModel.addScene(homeId, name, ifData, thenActions)
//                }
//                showAddSceneDialog = false
//            }
//        )
//    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)) {
            Column(modifier = Modifier
                .fillMaxWidth()
                .weight(0.15f)) {
                Header(
                    viewModel = viewModel,
                    categories = appState.categories,
                    devices = appState.devices,
                    homeName = appState.selectedHomeId?.name,
                    error = appState.error,
                    roomCount = appState.rooms.count { it.isMap },
                    deviceCount = appState.devices.size,
                    onRoomNameClick = { showLocationDialog = true },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            var selectedTab by remember { mutableStateOf("Room") }
            Row(modifier = Modifier
                .fillMaxWidth()
                .weight(0.05f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row{
                    val buttonShape = RoundedCornerShape(50)
                    Text(
                        "Room",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedTab == "Room") sasiColor.blue50 else sasiColor.black300,
                        modifier = Modifier
                            .clip(buttonShape)
                            .clickable { selectedTab = "Room" }
                            .background(if (selectedTab == "Room") sasiColor.blue500 else Color.Transparent)
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (selectedTab == "Room") Color.Transparent else sasiColor.grey600
                                ),
                                buttonShape
                            )
                            .padding(horizontal = 12.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Smart Scene",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedTab == "Smart Scene") sasiColor.blue50 else sasiColor.black300,
                        modifier = Modifier
                            .clip(buttonShape)
                            .clickable { selectedTab = "Smart Scene" }
                            .background(if (selectedTab == "Smart Scene") sasiColor.blue500 else Color.Transparent)
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (selectedTab == "Smart Scene") Color.Transparent else sasiColor.grey600
                                ),
                                buttonShape
                            )
                            .padding(horizontal = 12.dp)
                    )
                }
                if (selectedTab == "Room" && canManage && currentHome != null) {
                    val isHomeLinked = currentHome.locationId != null
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isHomeLinked) Color(0xFFE8F5E9) else sasiColor.purple50)
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (isHomeLinked) Color(0xFF2E7D32) else sasiColor.purple500
                                ),
                                RoundedCornerShape(50)
                            )
                            .clickable { showLinkHomeDialog = true }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = "Link Home",
                            tint = if (isHomeLinked) Color(0xFF2E7D32) else sasiColor.purple500,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isHomeLinked) {
                                "Home Linked (ID: ${currentHome.locationId})"
                            } else {
                                "Link Home ke Server"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isHomeLinked) Color(0xFF2E7D32) else sasiColor.purple500,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if(selectedTab == "Smart Scene"){
                    Text(
                        text = "One Tap",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sasiColor.blue300,
                        modifier = Modifier.clickable{

                        }
                    )
                }
            }

            Box(modifier = Modifier
                .fillMaxWidth()
                .weight(0.8f)) {
                if (selectedTab == "Room") {
                    RoomManagement(
                        navController = navController,
                        viewModel = viewModel,
                        rooms = appState.rooms,
                        devices = appState.devices,
                        canManage = canManage,
                        locationAreas = locationAreas,
                        isLocationsLoading = isLocationsLoading,
                        locationsError = locationsError
                    )
                }
                if (selectedTab == "Smart Scene") {
                    SmartScene(
                        categories = appState.categories,
                        device = appState.devices,
                        viewModel = viewModel,
                        sceneList = appState.scenes,
                    )
                }
            }
        }

        BottomNavBar(
            navController = navController,
            currentRoute = currentRoute,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

// ROOM MANAGEMENT
@Composable
fun RoomManagement(
    navController: NavController,
    viewModel: MainViewModel,
    rooms: List<Room>,
    devices: List<Device>,
    canManage: Boolean,
    locationAreas: List<LocationArea>,
    isLocationsLoading: Boolean,
    locationsError: String?
) {
    var showAddRoomDialog by remember { mutableStateOf(false) }
    var roomToLink by remember { mutableStateOf<Room?>(null) }
    val selectedHome = viewModel.uiState.collectAsState().value.selectedHomeId
    val currentHomeId = selectedHome?.homeId
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (showAddRoomDialog) {
        AddRoomDialog(
            onDismissRequest = { showAddRoomDialog = false },
            onSave = { roomName ->
                if (currentHomeId != null) {
                    viewModel.createRoom(
                        homeId = currentHomeId,
                        name = roomName
                    ) { success, error ->
                        if (success) {
                            showAddRoomDialog = false
                        } else {
                            errorMessage = error
                        }
                    }
                }
            },
            errorMessage = errorMessage
        )
    }

    roomToLink?.let { targetRoom ->
        LinkRoomLocationDialog(
            room = targetRoom,
            homeBuildingId = selectedHome?.locationId,
            areas = locationAreas,
            isLoading = isLocationsLoading,
            errorMessage = locationsError,
            onRetry = { viewModel.fetchLocations(forceRefresh = true) },
            onDismiss = { roomToLink = null },
            onSave = { customName, locationId ->
                viewModel.updateRoomLocation(targetRoom.roomId, customName, locationId) { success, _ ->
                    if (success) {
                        roomToLink = null
                    }
                }
            }
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(rooms) { room ->
            val deviceCount = devices.count { it.roomId == room.roomId }
            RoomCard(
                room = room,
                deviceCount = deviceCount,
                onRoomClick = {
                    navController.navigate("device_management_screen/${room.roomId}")
                },
                onEditRoomClick = {
                    roomToLink = room
                },
                onToggleFloorPlan = { roomId, isMap ->
                    viewModel.updateRoomIsMap(roomId, isMap)
                },
                viewModel = viewModel,
                canManage = canManage
            )
        }
        if (canManage) {
            item {
                AddRoomCard(onClick = { showAddRoomDialog = true })
            }
        }
    }
}

@Composable
fun RoomCard(
    viewModel : MainViewModel,
    room: Room,
    deviceCount: Int,
    onRoomClick: () -> Unit,
    onEditRoomClick: () -> Unit,
    onToggleFloorPlan: (String, Boolean) -> Unit,
    canManage: Boolean,
    modifier: Modifier = Modifier
) {
    var showOptions by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = sasiColor.grey50),
        modifier = modifier
            .height(120.dp)
            .clickable(onClick = onRoomClick),
        border = BorderStroke(1.dp, sasiColor.grey600)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .fillMaxHeight()
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                sasiColor.purple500.copy(alpha = 0.5f),
                                Color.Transparent
                            ),
                            center = Offset(x = 75f, y = 0f),
                            radius = 150f
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MeetingRoom,
                            contentDescription = room.name,
                            modifier = Modifier
                                .size(40.dp)
                                .padding(8.dp),
                            tint = sasiColor.purple500
                        )
                    }
                    Box { // This Box is a container for the icon and the popup
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Options For ${room.name}",
                            tint = sasiColor.purple500,
                            modifier = Modifier.clickable(onClick = { showOptions = true })
                        )
                        if (showOptions) {
                            RoomOption(
                                room = room,
                                viewModel = viewModel ,
                                onDismissRequest = { showOptions = false },
                                onEditRoomClick = {
                                    showOptions = false
                                    onEditRoomClick()
                                },
                                onToggleFloorPlan = { onToggleFloorPlan(room.roomId, !room.isMap) },
                                canManage = canManage
                            )
                        }
                    }
                }
                Column {
                    Text(
                        text = room.name,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = sasiColor.grey50),
                            border = BorderStroke(1.dp, sasiColor.grey600)
                        ) {
                            Text(
                                text = "$deviceCount Devices",
                                style = MaterialTheme.typography.labelMedium,
                                color = sasiColor.black300,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (room.locationId != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE8F5E9)
                            ) {
                                Text(
                                    text = "ID: ${room.locationId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2E7D32),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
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
fun AddRoomCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = sasiColor.blue50),
        border = BorderStroke(2.dp, sasiColor.blue100),
        modifier = modifier
            .height(120.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "Add Room",
                tint = sasiColor.blue500,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Add Room",
                color = sasiColor.blue500,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AddRoomDialog(
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit,
    errorMessage: String?
) {
    var name by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .fillMaxHeight(0.35f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Add Room",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Room Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = errorMessage != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = sasiColor.purple500,
                            unfocusedBorderColor = sasiColor.black300,
                            cursorColor = sasiColor.purple500,
                            focusedLabelColor = sasiColor.black300,
                        )
                    )
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismissRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = sasiColor.red50)
                    ) {
                        Text("Cancel", color = sasiColor.red500)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(name) },
                        colors = ButtonDefaults.buttonColors(containerColor = sasiColor.blue500)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}




// SMART SCENE
//@Composable
//fun SmartScene(
//    viewModel: MainViewModel,
//    sceneList: List<SmartScene>,
//    onAddSceneClick: () -> Unit
//) {
//    LazyVerticalGrid(
//        columns = GridCells.Fixed(4),
//        verticalArrangement = Arrangement.spacedBy(8.dp),
//        horizontalArrangement = Arrangement.spacedBy(8.dp),
//    ) {
//        items(sceneList) { scene ->
//            SmartSceneCard(
//                scene = scene,
//                onClick = {
//                    viewModel.executeScene(scene)
//                }
//            )
//        }
//        item {
//            AddSceneCard(onClick = onAddSceneClick)
//        }
//    }
//}
//

@Composable
fun AddSceneCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = sasiColor.blue50),
        border = BorderStroke(2.dp, sasiColor.blue100),
        modifier = modifier
            .height(120.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "Add Smart Scene",
                tint = sasiColor.blue500,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Add Smart Scene",
                color = sasiColor.blue500,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SmartSceneCard(scene: SmartScene, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .height(120.dp)
            .fillMaxWidth(),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = scene.name, fontWeight = FontWeight.Bold)
        }
    }
}

//@Composable
//fun AddSmartSceneDialog(
//    devices: List<Device>,
//    rooms: List<Room>,
//    onDismissRequest: () -> Unit,
//    onSave: (String, Map<String, Any>, List<Map<String, Any>>) -> Unit
//) {
//    var sceneName by remember { mutableStateOf("") }
//    var ifCondition by remember { mutableStateOf<Map<String, Any>>(emptyMap()) }
//    var thenActions by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
//
//    Dialog(onDismissRequest = onDismissRequest) {
//        Card(modifier = Modifier
//            .fillMaxWidth()
//            .padding(16.dp)) {
//            Column(modifier = Modifier
//                .padding(16.dp)
//                .fillMaxWidth()) {
//                Text("Add Smart Scene", style = MaterialTheme.typography.headlineSmall)
//                Spacer(modifier = Modifier.height(16.dp))
//                OutlinedTextField(
//                    value = sceneName,
//                    onValueChange = { sceneName = it },
//                    label = { Text("Scene Name") },
//                    modifier = Modifier.fillMaxWidth()
//                )
//                Spacer(modifier = Modifier.height(16.dp))
//
//                // "If" condition setup (simplified)
//                Text("If:", fontWeight = FontWeight.Bold)
//
//                // Example: Time-based condition
//                var selectedHour by remember { mutableStateOf(12) }
//                var selectedMinute by remember { mutableStateOf(0) }
//
//                Row(verticalAlignment = Alignment.CenterVertically) {
//                    Text("Time is: ")
//                    // Simple time picker placeholder
//                    Button(onClick = { /* Implement time picker */ }) {
//                        Text("$selectedHour:$selectedMinute")
//                    }
//                    ifCondition = mapOf("type" to "time", "hour" to selectedHour, "minute" to selectedMinute)
//                }
//
//                Spacer(modifier = Modifier.height(16.dp))
//
//                // "Then" action setup
//                Text("Then:", fontWeight = FontWeight.Bold)
//
//                // Example: Control a device
//                var selectedDevice by remember { mutableStateOf<Device?>(null) }
//                var selectedAction by remember { mutableStateOf(false) }
//                var showDeviceSelector by remember { mutableStateOf(false) }
//
//                Row(verticalAlignment = Alignment.CenterVertically) {
//                    Button(onClick = { showDeviceSelector = true }) {
//                        Text(selectedDevice?.name ?: "Select Device")
//                    }
//                    if (showDeviceSelector) {
//                        DeviceSelector(devices, onDeviceSelected = {
//                            selectedDevice = it
//                            showDeviceSelector = false
//                        }, onDismiss = { showDeviceSelector = false })
//                    }
//                    Spacer(modifier = Modifier.width(8.dp))
//                    Text("Turn")
//                    Spacer(modifier = Modifier.width(8.dp))
//                    Switch(checked = selectedAction, onCheckedChange = { selectedAction = it })
//                    Text(if (selectedAction) "On" else "Off")
//                }
//
//                Button(onClick = {
//                    selectedDevice?.let {
//                        val newAction = mapOf("devId" to it.devId, "status" to selectedAction)
//                        thenActions = thenActions + newAction
//                        selectedDevice = null // Reset for next action
//                    }
//                }) {
//                    Text("Add Action")
//                }
//
//                // Display added actions
//                thenActions.forEach { action ->
//                    val deviceName = devices.find { it.devId == action["devId"] }?.name
//                    val statusText = if (action["status"] == true) "On" else "Off"
//                    Text("Turn $deviceName $statusText")
//                }
//
//                Spacer(modifier = Modifier.height(32.dp))
//                Row(
//                    modifier = Modifier.fillMaxWidth(),
//                    horizontalArrangement = Arrangement.End
//                ) {
//                    TextButton(onClick = onDismissRequest) {
//                        Text("Cancel")
//                    }
//                    Button(onClick = {
//                        if (sceneName.isNotBlank() && ifCondition.isNotEmpty() && thenActions.isNotEmpty()) {
//                            onSave(sceneName, ifCondition, thenActions)
//                        }
//                    }) {
//                        Text("Save")
//                    }
//                }
//            }
//        }
//    }
//}

@Composable
fun RoomOption(
    room: Room,
    viewModel: MainViewModel,
    onDismissRequest: () -> Unit,
    onEditRoomClick: () -> Unit,
    onToggleFloorPlan: () -> Unit,
    canManage: Boolean
) {
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    Box {
        Popup(
            alignment = Alignment.TopStart,
            onDismissRequest = onDismissRequest,
        ) {
            Card(
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = sasiColor.grey50
                )
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    if (canManage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onEditRoomClick)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Link Location", tint = sasiColor.yellow500)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Link Location", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (canManage) {                          // <-- gate Delete Room
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showDeleteConfirmation = true }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Room", tint = sasiColor.red500)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Room", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onToggleFloorPlan)
                    ) {
                        Icon(
                            if (room.isMap) Icons.Default.AddCircle else Icons.Default.RemoveCircle,
                            contentDescription = if (room.isMap) "Hide from Floor Plan" else "Show on Floor Plan",
                            tint = if (room.isMap) sasiColor.red500 else sasiColor.green500
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (room.isMap) "Hide from Floor Plan" else "Show on Floor Plan",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            containerColor = sasiColor.grey50,
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Room") },
            text = { Text("Are you sure you want to delete this room? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRoom(room.roomId)
                        showDeleteConfirmation = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sasiColor.red500)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showDeleteConfirmation = false },
                    colors = ButtonDefaults.buttonColors(containerColor = sasiColor.red50)
                ) {
                    Text("Cancel", color = sasiColor.red500)
                }
            }
        )
    }
}


@Composable
fun DeviceSelector(devices: List<Device>, onDeviceSelected: (Device) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select a Device") },
        text = {
            LazyVerticalGrid(columns = GridCells.Fixed(3)) {
                items(devices) { device ->
                    Card(onClick = { onDeviceSelected(device) }, modifier = Modifier.padding(4.dp)) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(device.name)
                        }
                    }
                }
            }
        },
        confirmButton = { }
    )
}

@Composable
fun LinkHomeLocationDialog(
    home: Home,
    buildings: List<LocationBuilding>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, Int?) -> Unit
) {
    var customName by remember(home.homeId) { mutableStateOf(home.name) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBuilding by remember(buildings, home.locationId) {
        mutableStateOf(buildings.find { it.id == home.locationId })
    }

    val filteredBuildings = remember(buildings, searchQuery) {
        if (searchQuery.isBlank()) {
            buildings
        } else {
            val q = searchQuery.trim().lowercase()
            buildings.filter { b ->
                b.name.lowercase().contains(q) ||
                    b.plantName.lowercase().contains(q) ||
                    b.companyCode.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        modifier = Modifier.fillMaxWidth(0.6f),
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Edit & Link Home ke Server")
                    Text(
                        text = "Home ID: ${home.homeId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
                IconButton(onClick = onRetry, enabled = !isLoading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Locations",
                        tint = sasiColor.purple500
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Nama Home") },
                    placeholder = { Text("Nama tampilan Home") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sasiColor.purple500,
                        unfocusedBorderColor = sasiColor.black300,
                        cursorColor = sasiColor.purple500,
                        focusedLabelColor = sasiColor.black300,
                    )
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Cari Building / Plant") },
                    placeholder = { Text("Contoh: Gedung Office, KMI...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sasiColor.purple500,
                        unfocusedBorderColor = sasiColor.black300,
                        cursorColor = sasiColor.purple500,
                        focusedLabelColor = sasiColor.black300,
                    )
                )

                when {
                    isLoading && buildings.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = sasiColor.purple500)
                        }
                    }

                    errorMessage != null && buildings.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Gagal memuat lokasi: $errorMessage",
                                color = sasiColor.red500,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = onRetry) {
                                Text("Coba Lagi", color = sasiColor.purple500)
                            }
                        }
                    }

                    filteredBuildings.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Building tidak ditemukan", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredBuildings, key = { it.id }) { building ->
                                val isSelected = selectedBuilding?.id == building.id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) sasiColor.purple50 else Color(0xFFF8F9FA),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) sasiColor.purple500 else Color(0xFFE0E0E0)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedBuilding = building
                                            customName = building.name
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = building.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${building.plantName} (${building.companyCode}) • ID: ${building.id}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (customName.isNotBlank()) {
                        onSave(customName.trim(), selectedBuilding?.id ?: home.locationId)
                    }
                },
                enabled = customName.isNotBlank(),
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
fun LinkRoomLocationDialog(
    room: Room,
    homeBuildingId: Int?,
    areas: List<LocationArea>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, Int?) -> Unit
) {
    var customName by remember(room.roomId) { mutableStateOf(room.name) }
    var searchQuery by remember { mutableStateOf("") }
    val hasHomeBuildingAreas = remember(areas, homeBuildingId) {
        homeBuildingId != null && areas.any { it.buildingId == homeBuildingId }
    }
    var onlyCurrentBuilding by remember(hasHomeBuildingAreas) {
        mutableStateOf(hasHomeBuildingAreas)
    }
    var selectedArea by remember(areas, room.locationId) {
        mutableStateOf(areas.find { it.id == room.locationId })
    }

    val filteredAreas = remember(areas, searchQuery, onlyCurrentBuilding, homeBuildingId) {
        val base = if (onlyCurrentBuilding && homeBuildingId != null) {
            areas.filter { it.buildingId == homeBuildingId }
        } else {
            areas
        }
        if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim().lowercase()
            base.filter { a ->
                a.name.lowercase().contains(q) ||
                    a.fullLabel.lowercase().contains(q) ||
                    a.buildingName.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        modifier = Modifier.fillMaxWidth(0.6f),
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Edit & Link Room ke Server")
                    Text(
                        text = "Room ID: ${room.roomId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
                IconButton(onClick = onRetry, enabled = !isLoading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Locations",
                        tint = sasiColor.purple500
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Nama Room") },
                    placeholder = { Text("Nama tampilan Room") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sasiColor.purple500,
                        unfocusedBorderColor = sasiColor.black300,
                        cursorColor = sasiColor.purple500,
                        focusedLabelColor = sasiColor.black300,
                    )
                )

                if (hasHomeBuildingAreas) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = onlyCurrentBuilding,
                            onClick = { onlyCurrentBuilding = true },
                            label = { Text("Gedung Ini", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = !onlyCurrentBuilding,
                            onClick = { onlyCurrentBuilding = false },
                            label = { Text("Semua Lokasi", fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Cari Area / Ruangan") },
                    placeholder = { Text("Contoh: IT Room, Gallery...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = sasiColor.purple500,
                        unfocusedBorderColor = sasiColor.black300,
                        cursorColor = sasiColor.purple500,
                        focusedLabelColor = sasiColor.black300,
                    )
                )

                when {
                    isLoading && areas.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = sasiColor.purple500)
                        }
                    }

                    errorMessage != null && areas.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Gagal memuat lokasi: $errorMessage",
                                color = sasiColor.red500,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = onRetry) {
                                Text("Coba Lagi", color = sasiColor.purple500)
                            }
                        }
                    }

                    filteredAreas.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Area tidak ditemukan", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredAreas, key = { it.id }) { area ->
                                val isSelected = selectedArea?.id == area.id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) sasiColor.purple50 else Color(0xFFF8F9FA),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) sasiColor.purple500 else Color(0xFFE0E0E0)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedArea = area
                                            customName = area.name
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = area.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${area.fullLabel} • ID: ${area.id}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (customName.isNotBlank()) {
                        onSave(customName.trim(), selectedArea?.id ?: room.locationId)
                    }
                },
                enabled = customName.isNotBlank(),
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



