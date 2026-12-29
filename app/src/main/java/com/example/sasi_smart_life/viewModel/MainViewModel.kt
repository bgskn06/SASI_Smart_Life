package com.example.sasi_smart_life.viewModel

import android.util.Log
import androidx.collection.intIntMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sasi_smart_life.data.models.*
import com.example.sasi_smart_life.data.repository.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.thingclips.smart.home.sdk.ThingHomeSdk
import com.thingclips.smart.home.sdk.bean.HomeBean
import com.thingclips.smart.home.sdk.callback.IThingHomeResultCallback
import com.thingclips.smart.sdk.api.IResultCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.Result.Companion.success
import com.example.sasi_smart_life.view.allGates

class MainViewModel(
    private val userRepo: FBUserRepository,
    private val homeRepo: FBHomeRepository,
    private val roomRepo: FBRoomRepository,
    private val deviceRepo: FBDeviceRepository,
    private val sceneRepo: FBSceneRepository,
    private val categoryRepo: FBCategoryRepository,
    private val tuyaAuthRepo: TuyaAuthRepository,
    private val tuyaViewModel: TuyaViewModel
) : ViewModel() {


    // -----------------------------------------
    // GLOBAL UI STATE
    // -----------------------------------------
    private val _uiState = MutableStateFlow(AppState())
    val uiState = _uiState.asStateFlow()

    private val _gateStatus = MutableStateFlow(GateStatus())
    val gateStatus = _gateStatus.asStateFlow()

    private var gateSafetyListener: ValueEventListener? = null
    val gatePositions: Map<String, Pair<Float, Float>> = emptyMap()

    val tag = "MainViewModel_SASI"

    private val auth = FirebaseAuth.getInstance()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                _uiState.value = _uiState.value.copy(
                    isLoggedIn = true,
                    info = "Logged in Firebase as ${user.email}. Connecting to Tuya..."
                )
                val uid = user.uid
                loadAllData()   // always load Firebase data, regardless of Tuya outcome

                tuyaAuthRepo.loginOrRegisterTuya(uid) { success, error ->
                    if (success) {
                        tuyaAuthRepo.getUserHomeId(uid) { homeId ->
                            if (homeId == 0L) {
                                tuyaAuthRepo.createHome("My Home") { newHomeId, createError ->
                                    if (newHomeId != 0L) {
                                        tuyaAuthRepo.updateTuyaHomeId(uid, newHomeId) {
                                            // Tuya home linked -- no need to reload everything,
                                            // Firebase listeners are already active from loadAllData() above
                                        }
                                    } else {
                                        Log.e(tag, "Gagal membuat home: $createError")
                                    }
                                }
                            }
                            // else: Tuya home already linked, nothing further needed here
                        }
                    } else {
                        Log.e(tag, "Tuya Login Failed: $error")
                        // App still works via Firebase; only Tuya-specific device sync is affected
                    }
                }
            }
            else {
                tuyaAuthRepo.logout()
                _uiState.value = AppState(isLoggedIn = false)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        deviceRepo.removeDevicesListener()
        deviceRepo.removeGatePositionsListener()
        deviceRepo.removeGateSafetyListeners()
        deviceRepo.removeGateLiveStatusListeners()
        deviceRepo.removeAreaPositionsListener()
        if (sceneEventListener != null) {
            dbRef.removeEventListener(sceneEventListener!!)
        }
    }

    // ----------------------------------------------------
    // LOGOUT
    // ----------------------------------------------------
    fun logout() {
        auth.signOut()
        tuyaAuthRepo.logout()
        _uiState.value = AppState()
    }


    // ----------------------------------------------------
    // LOAD SEMUA DATA (SETELAH LOGIN)
    // ----------------------------------------------------
    fun loadAllData() {
        val uid = auth.currentUser?.uid ?: return
        loadUserThenHomes(uid)
        loadGatePositions()
        loadGateCommands()
        loadGateSafety()
        loadGateLiveStatus()
        loadAreaPositions()
    }

    private fun loadUserThenHomes(uid: String) {
        userRepo.getUser(uid) { user ->
            _uiState.value = _uiState.value.copy(currentUser = user)
            val role = user?.role ?: "standard"
            loadHomes(uid, role)
        }
    }

    fun loadGateLiveStatus() {
        allGates.forEach { gate ->
            deviceRepo.observeGateLiveStatus(gate.gateId) { state, progress ->
                val updated = _uiState.value.gateLiveStatus.toMutableMap()
                updated[gate.gateId] = GateLiveStatus(state = state, progress = progress)
                _uiState.value = _uiState.value.copy(gateLiveStatus = updated)
            }
        }
    }

    fun loadGatePositions() {
        deviceRepo.observeGatePositions { positions ->
            _uiState.value = _uiState.value.copy(gatePositions = positions)
        }
    }

    fun loadAreaPositions() {
        deviceRepo.observeAreaPositions { positions ->
            _uiState.value = _uiState.value.copy(areaPositions = positions)
        }
    }

    fun updateAreaPosition(areaId: String, x: Float, y: Float) {
        deviceRepo.updateAreaPosition(areaId = areaId, x = x, y = y) { success, error ->
            if (!success) {
                _uiState.value = _uiState.value.copy(error = "Gagal menyimpan posisi Area: $error")
            }
        }
    }

    fun loadGateCommands() {
        allGates.forEach { gate ->
            // Barat has 2 devIds (left/right) — they should always move together,
            // so the first one is a safe representative for icon state.
            val representativeDevId = gate.devIds.first()

            deviceRepo.observeGateCommand(
                gateKey = gate.gateId,
                roomId = gate.roomId,
                devId = representativeDevId
            ) { command ->
                val updated = _uiState.value.gateCommands.toMutableMap()
                updated[gate.gateId] = command
                _uiState.value = _uiState.value.copy(gateCommands = updated)
            }
        }
    }

    fun loadGateSafety() {
        allGates.forEach { gate ->
            deviceRepo.observeGateSafety(
                gateKey = gate.gateId,
                roomId = gate.roomId,
                safetyDevId = gate.safetyDevId
            ) { isActive ->
                val updated = _uiState.value.gateSafety.toMutableMap()
                updated[gate.gateId] = isActive
                _uiState.value = _uiState.value.copy(gateSafety = updated)
            }
        }
    }

    private val _locationPlants = MutableStateFlow<List<LocationPlant>>(emptyList())
    val locationPlants = _locationPlants.asStateFlow()

    private val _locationBuildings = MutableStateFlow<List<LocationBuilding>>(emptyList())
    val locationBuildings = _locationBuildings.asStateFlow()

    private val _locationAreas = MutableStateFlow<List<LocationArea>>(emptyList())
    val locationAreas = _locationAreas.asStateFlow()

    private val _isLocationsLoading = MutableStateFlow(false)
    val isLocationsLoading = _isLocationsLoading.asStateFlow()

    private val _locationsError = MutableStateFlow<String?>(null)
    val locationsError = _locationsError.asStateFlow()

    fun fetchLocations(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLocationsLoading.value = true
            _locationsError.value = null
            LocationRepository.getLocations(forceRefresh)
                .onSuccess { plants ->
                    _locationPlants.value = plants
                    _locationBuildings.value = LocationRepository.getAllBuildings()
                    _locationAreas.value = LocationRepository.getAllAreas()
                }
                .onFailure { err ->
                    _locationsError.value = err.message ?: "Gagal memuat data lokasi"
                }
            _isLocationsLoading.value = false
        }
    }

    private fun loadHomes(uid: String, role: String) {
        if (_locationPlants.value.isEmpty()) {
            fetchLocations()
        }
        val onHomesFetched: (List<Map<String, Any>>) -> Unit = { list ->
            val homes = list.map { m ->
                val locId = (m["locationId"] as? Number)?.toInt()
                Home(
                    homeId = m["homeId"] as String,
                    name = m["name"] as? String ?: "",
                    ownerUid = m["ownerUid"] as? String ?: "",
                    imageUrl = m["image"] as? String ?: "",
                    locationId = locId
                )
            }

            if (homes.isNotEmpty()) {
                val currentSelected = _uiState.value.selectedHomeId
                val needsSelection = currentSelected == null
                val refreshedSelected = if (needsSelection) {
                    homes.first()
                } else {
                    homes.find { it.homeId == currentSelected?.homeId } ?: currentSelected
                }

                _uiState.value = _uiState.value.copy(
                    homes = homes,
                    selectedHomeId = refreshedSelected,
                    error = null
                )

                if (needsSelection) {
                    loadHomeChildData(homes.first().homeId)
                }

            } else {
                _uiState.value = _uiState.value.copy(error = "No homes found for this user.")
            }
        }

        if (role == "developer") {
            homeRepo.getAllHomes(onHomesFetched)
        } else {
            homeRepo.getHomesByUser(uid, onHomesFetched)
        }
    }

    // ----------------------------------------------------
    // USER
    // ----------------------------------------------------
    private fun loadUser(uid: String) {
        userRepo.getUser(uid) { user ->
            _uiState.value = _uiState.value.copy(currentUser = user)
        }
    }


    // ----------------------------------------------------
    // HOMES
    // ----------------------------------------------------
    fun selectHome(home: Home) {
        deviceRepo.removeDevicesListener()
        _uiState.value = _uiState.value.copy(
            selectedHomeId = home,
            rooms = emptyList(),
            devices = emptyList(),
            scenes = emptyList(),
            categories = emptyList()
        )

        loadHomeChildData(home.homeId)
    }

    private fun loadHomes(uid: String) {
        homeRepo.getHomesByUser(uid) { list ->
            val homes = list.map { m ->
                val locId = (m["locationId"] as? Number)?.toInt()
                Home(
                    homeId = m["homeId"] as String,
                    name = m["name"] as? String ?: "",
                    ownerUid = m["ownerUid"] as? String ?: "",
                    imageUrl = m["image"] as? String ?: "",
                    locationId = locId
                )
            }

            if (homes.isNotEmpty()) {
                val currentSelected = _uiState.value.selectedHomeId
                val needsSelection = currentSelected == null
                val refreshedSelected = if (needsSelection) {
                    homes.first()
                } else {
                    homes.find { it.homeId == currentSelected?.homeId } ?: currentSelected
                }

                _uiState.value = _uiState.value.copy(
                    homes = homes,
                    selectedHomeId = refreshedSelected,
                    error = null
                )

                if (needsSelection) {
                    loadHomeChildData(homes.first().homeId)
                }

            } else {
                _uiState.value = _uiState.value.copy(error = "No homes found for this user.")
            }
        }
    }

//    private fun syncExistingHomesWithTuya(homes: List<Home>) {
//        val uid = auth.currentUser?.uid ?: return
//
//        homes.forEach { home ->
//            if (home.tuyaHomeId == 0L) {
//                Log.d(tag, "MIGRATION: Syncing home '${home.name}' to Tuya Cloud...")
//
//                ThingHomeSdk.getHomeManagerInstance().createHome(
//                    home.name,
//                    0.0, // lon default
//                    0.0, // lat default
//                    home.name, // geoName
//                    listOf("Default Room"), // Tuya wajib minimal 1 ruangan
//                    object : IThingHomeResultCallback {
//                        override fun onSuccess(bean: HomeBean?) {
//                            val newTuyaId = bean?.homeId
//                            if (newTuyaId != null) {
//                                Log.i(tag, "Tuya Home Created! ID: $newTuyaId. Updating Firebase...")
//
//                                homeRepo.updateTuyaHomeId(home.homeId, newTuyaId) { success ->
//                                    if (success) {
//                                        Log.i(tag, "SUCCESS: Home '${home.name}' is now linked (Firebase <-> Tuya)")
//                                        loadHomes(uid)
//                                    }
//                                }
//                            }
//                        }
//
//                        override fun onError(errorCode: String?, errorMsg: String?) {
//                            Log.e(tag, "Tuya Create Home Failed: $errorCode - $errorMsg")
//                        }
//                    }
//                )
//            }
//        }
//    }

    private fun listRoomNames(homeId: String): List<String> {
        return listOf("Default Room") // Tuya butuh minimal 1 ruangan saat create
    }

    private fun loadHomeChildData(homeId: String) {
        loadRooms(homeId)
        loadDevices(homeId)
        loadScenes(homeId)
        loadCategories(homeId)
    }


    fun createHome(name: String, imageUrl: String = "", locationId: Int? = null) {
        val uid = auth.currentUser?.uid ?: return
        val role = _uiState.value.currentUser?.role ?: "user"
        val homeId = "home_${System.currentTimeMillis()}"

        homeRepo.createHome(
            homeId = homeId,
            name = name,
            ownerUid = uid,
            imageUrl = imageUrl,
            locationId = locationId
        ) { success, error ->

            if (success) {
                loadHomes(uid, role)
                _uiState.value = _uiState.value.copy(info = "Home created successfully")
            } else {
                _uiState.value = _uiState.value.copy(error = error)
            }
        }
    }

    fun updateHomeLocation(
        homeId: String,
        name: String,
        locationId: Int?,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val trimmedName = name.trim()
        homeRepo.updateHomeLocation(
            homeId = homeId,
            name = trimmedName,
            locationId = locationId
        ) { success, error ->
            if (success) {
                val state = _uiState.value
                val updatedHomes = state.homes.map { home ->
                    if (home.homeId == homeId) {
                        home.copy(
                            name = trimmedName,
                            locationId = locationId ?: home.locationId
                        )
                    } else {
                        home
                    }
                }
                val updatedSelected = if (state.selectedHomeId?.homeId == homeId) {
                    state.selectedHomeId.copy(
                        name = trimmedName,
                        locationId = locationId ?: state.selectedHomeId.locationId
                    )
                } else {
                    state.selectedHomeId
                }
                _uiState.value = state.copy(
                    homes = updatedHomes,
                    selectedHomeId = updatedSelected,
                    info = "Home berhasil diperbarui menjadi $trimmedName"
                )
            } else {
                _uiState.value = _uiState.value.copy(error = error)
            }
            onResult(success, error)
        }
    }


    // ----------------------------------------------------
    // ROOMS
    // ----------------------------------------------------
    private fun loadRooms(homeId: String) {
        roomRepo.getRooms(homeId) { list ->
            val rooms = list.map { m ->
                val xValue = (m["x"] as? Number)?.toFloat() ?: 0f
                val yValue = (m["y"] as? Number)?.toFloat() ?: 0f
                val isMapValue = when (val status = m["isMap"]) {
                    is Boolean -> status
                    is Long -> status == 1L
                    else -> false
                }
                val locId = (m["locationId"] as? Number)?.toInt()
                Room(
                    roomId = m["roomId"].toString(),
                    homeId = m["homeId"] as? String ?: "",
                    name = m["name"] as? String ?: "",
                    x = xValue,
                    y = yValue,
                    isMap = isMapValue,
                    locationId = locId
                )
            }

            _uiState.value = _uiState.value.copy(rooms = rooms)
        }
    }

    fun createRoom(
        homeId: String,
        name: String,
        img: String = "",
        locationId: Int? = null,
        onResult: (success: Boolean, error: String?) -> Unit
    ) {
        val homeName = _uiState.value.selectedHomeId?.name ?: "default"
        val safeHomeName = homeName.replace("\\s+".toRegex(), "_")

        val roomId = "room_${safeHomeName}_${System.currentTimeMillis()}"
        roomRepo.createRoom(roomId, homeId, name, img, locationId) { success, error ->
            if (success) {
                loadRooms(homeId)
            }
            onResult(success, error)
        }
    }

    fun updateRoomLocation(
        roomId: String,
        name: String,
        locationId: Int?,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val trimmedName = name.trim()
        roomRepo.updateRoomLocation(
            roomId = roomId,
            name = trimmedName,
            locationId = locationId
        ) { success, error ->
            if (success) {
                val currentHomeId = _uiState.value.selectedHomeId?.homeId
                if (currentHomeId != null) {
                    loadRooms(currentHomeId)
                }
                _uiState.value = _uiState.value.copy(info = "Room berhasil diperbarui menjadi $trimmedName")
            } else {
                _uiState.value = _uiState.value.copy(error = error)
            }
            onResult(success, error)
        }
    }

    fun updateRoomPosition(roomId: String, x: Float, y: Float) {
        roomRepo.updateRoomPosition(roomId, x, y) { success, error ->
            if (!success) {
                _uiState.value = _uiState.value.copy(error = "Failed to save room position: $error")
                val currentHomeId = _uiState.value.selectedHomeId?.homeId
                if (currentHomeId != null) {
                    loadRooms(currentHomeId)
                }
            }
        }
    }

    fun updateRoomIsMap(roomId: String, isMap: Boolean) {
        roomRepo.updateRoomIsMap(roomId, isMap) { success, error ->
            if (success) {
                val currentHomeId = _uiState.value.selectedHomeId?.homeId
                if (currentHomeId != null) {
                    loadRooms(currentHomeId)
                }
            } else {
                _uiState.value = _uiState.value.copy(error = "Failed to update room floor plan status: $error")
            }
        }
    }

    fun deleteRoom(roomId: String) {
        val currentHomeId = _uiState.value.selectedHomeId?.homeId ?: return

        roomRepo.deleteRoom(roomId) { success, message ->
            if (success) {
                loadRooms(currentHomeId)

                _uiState.value = _uiState.value.copy(
                    info = "Ruangan berhasil dihapus",
                    error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    error = message ?: "Gagal menghapus ruangan"
                )
            }
        }
    }

    // ----------------------------------------------------
    // DEVICES
    // ----------------------------------------------------
    private fun loadDevices(homeId: String) {
        deviceRepo.getDevicesByHomeListener(homeId) { list ->
            val devices = list.map { m ->
                val devId = m["devId"] as? String ?: ""
                val isOnlineValue = when (val status = m["isOnline"]) {
                    is Boolean -> status
                    is Long -> status == 1L
                    else -> false
                }
                val isSceneValue = when (val status = m["isScene"]) {
                    is Boolean -> status
                    is Long -> status == 1L
                    else -> false
                }
                val statusValue = when (val status = m["status"]) {
                    is Boolean -> status
                    is Long -> status == 1L
                    else -> false
                }

                val scheduleData = m["schedule"] as? Map<String, Map<String, Any>>
                val schedule = scheduleData?.mapValues { entry ->
                    val data = entry.value
                    Schedule(
                        On = data["On"] as? String ?: "",
                        Off = data["Off"] as? String ?: "",
                        Status = (data["Status"] as? Long)?.toInt() ?: 0
                    )
                } ?: emptyMap()


                val nodesData = m["nodes"] as? Map<String, Any>
                val finalDeviceNodes: List<DeviceNode>

                if (nodesData != null && nodesData.isNotEmpty()) {
                    finalDeviceNodes = nodesData.values.mapNotNull { nodeValue ->
                        (nodeValue as? Map<String, Any>)?.let { nodeMap ->
                            DeviceNode(
                                id = nodeMap["id"] as? String ?: "",
                                categoryId = nodeMap["categoryId"] as? String ?: "",
                                x = (nodeMap["x"] as? Number)?.toFloat() ?: 0f,
                                y = (nodeMap["y"] as? Number)?.toFloat() ?: 0f,
                                rotation = (nodeMap["rotation"] as? Number)?.toFloat() ?: 0f,
                                mirror = nodeMap["mirror"] as? Boolean ?: false
                            )
                        }
                    }
                } else {
                    val fallbackCategoryId = m["category"] as? String ?: ""
                    val fallbackX = (m["x"] as? Number)?.toFloat() ?: 0f
                    val fallbackY = (m["y"] as? Number)?.toFloat() ?: 0f
                    finalDeviceNodes = listOf(
                        DeviceNode(
                            id = "node_1",
                            categoryId = fallbackCategoryId,
                            x = fallbackX,
                            y = fallbackY
                        )
                    )
                }

                val topLevelCategory = m["category"] as? String
                val finalCategory = topLevelCategory ?: finalDeviceNodes.firstOrNull()?.categoryId

                val isTuyaValue = when (val status = m["isTuya"]) {
                    is Boolean -> status
                    is Long -> status == 1L
                    else -> false
                }

                val tuyaInfo = m["tuyaInfo"] as? Map<String, Any>

                val finalTuyaInfo = if (tuyaInfo != null) {
                    TuyaInfo(
                        iconUrl = tuyaInfo["iconUrl"] as? String,
                        dps = (tuyaInfo["dps"] as? Map<String, Any>) ?: emptyMap(),
                        isOnline = when (val s = tuyaInfo["isOnline"]) {
                            is Boolean -> s
                            is Long -> s == 1L
                            else -> false
                        },
                        category = tuyaInfo["category"] as? String,
                        ip = tuyaInfo["ip"] as? String,
                        mac = tuyaInfo["mac"] as? String,
                        batt = (tuyaInfo["batt"]?.toString())?.toDoubleOrNull()?.toInt(),
                        temp = (tuyaInfo["temperature"]?.toString()?.toDoubleOrNull()),
                        humidity = (tuyaInfo["humidity"]?.toString())?.toInt()
                    )
                } else {
                    null
                }

                Device(
                    devId = devId,
                    name = m["name"] as? String ?: "",
                    homeId = m["homeId"] as? String ?: "",
                    roomId = m["roomId"] as? String,
                    isOnline = isOnlineValue,
                    isScene = isSceneValue,
                    status = statusValue,
                    schedule = schedule,
                    nodes = finalDeviceNodes,
                    category = finalCategory,
                    isTuya = isTuyaValue,
                    tuyaInfo = finalTuyaInfo
                )
            }

            _uiState.value = _uiState.value.copy(devices = devices)
        }
    }

    fun setDeviceStatus(devId: String, roomId: String, newStatus: Boolean) {
        val status = if (newStatus) 1 else 0
        deviceRepo.updateDeviceStatus(devId, roomId, status) { success, error ->
            if (!success) {
                _uiState.value = _uiState.value.copy(error = error)
            }
        }
    }

    fun updateDeviceNodePosition(devId: String, nodeId: String, x: Float, y: Float) {
        deviceRepo.updateDeviceNodePosition(devId, nodeId, x, y) { success, error ->
            if (!success) {
                _uiState.value = _uiState.value.copy(error = "Failed to save node position: $error")
            }
        }
    }

    fun updateGatePosition(
        gateId: String,
        x: Float,
        y: Float
    ) {
        deviceRepo.updateGatePosition(
            gateId = gateId,
            x = x,
            y = y
        ) { success, error ->

            if (!success) {
                _uiState.value = _uiState.value.copy(
                    error = "Gagal menyimpan posisi Gate: $error"
                )
            } else {
                Log.d(
                    tag,
                    "Gate position saved: $gateId x=$x y=$y"
                )
            }
        }
    }

    fun addDevice(
        name: String,
        categoryId: String,
        homeId: String,
        roomId: String?,
        devId: String? = null,
        isTuya: Boolean = false,
        iconUrl: String? = null,
        ip: String? = null,
        mac: String? = null,
        initialDps: Map<String, Any> = emptyMap()
    ) {
        val roomName = _uiState.value.rooms.find { it.roomId == roomId }?.name ?: "default"
        val safeRoomName = roomName.replace("\\s+".toRegex(), "_")

        val newDeviceId = if (isTuya && devId != null) {
            devId
        } else {
            val deviceCountInRoom = _uiState.value.devices.count { it.roomId == roomId }
            val nextDeviceNumber = deviceCountInRoom + 1
            val formattedDeviceNumber = String.format("%03d", nextDeviceNumber)
            "dev_${safeRoomName}_${formattedDeviceNumber}"
        }

        val node = DeviceNode(
            id = "node_1",
            categoryId = categoryId,
            x = 0f,
            y = 0f,
            rotation = 0f,
            mirror = false
        )

        val tuyaInfo = TuyaInfo(
            iconUrl = iconUrl,
            dps = initialDps,
            isOnline = true,
            category = categoryId,
            ip = ip,
            mac = mac
        )

        val newDevice = Device(
            devId = newDeviceId,
            name = name,
            category = if(isTuya) null else categoryId,
            homeId = homeId,
            roomId = roomId,
            isOnline = true,
            isScene = false,
            status = false,
            nodes = listOf(node),
            isTuya = isTuya,
            tuyaInfo = if(isTuya) tuyaInfo else null
        )

        deviceRepo.saveDevice(newDevice) { success, error ->
            if (success) {
                // No need to call loadDevices, listener will do it
            } else {
                _uiState.value = _uiState.value.copy(error = error)
            }
        }
    }

    fun updateDevice(name: String, devId: String, categoryId: String) {
        deviceRepo.updateDeviceInformation(name, devId, categoryId)
    }

    fun addNodeToDevice(devId: String, categoryId: String) {
        val device = _uiState.value.devices.find { it.devId == devId } ?: return

        val newNodeId = "node_${device.nodes.size + 1}"

        val newNode = DeviceNode(
            id = newNodeId,
            categoryId = categoryId,
            x = 0f,
            y = 0f
        )

        deviceRepo.addDeviceNode(devId, newNode) { success, error ->
            if (success) {
                // No need to call loadDevices, listener will do it
            } else {
                _uiState.value = _uiState.value.copy(error = error)
            }
        }
    }

    fun updateDeviceSchedule(devId: String, newSchedule: Map<String, Any>) {
        deviceRepo.updateDeviceSchedule(devId, newSchedule) { success, error ->
            if (!success) {
                _uiState.value = _uiState.value.copy(error = "Failed to update schedule: $error")
            }
        }
    }

    fun deleteDevice(device: Device) {

        val onFirebaseComplete: (Boolean, String?) -> Unit = { success, message ->
            if (success) {
            } else {
            }
        }

        if (device.isTuya) {
            ThingHomeSdk.newDeviceInstance(device.devId)?.removeDevice(object : IResultCallback {
                override fun onSuccess() {
                    Log.d(tag, "Berhasil unbind Tuya: ${device.devId}")
                    deviceRepo.deleteDevice(device.devId, onFirebaseComplete)
                }

                override fun onError(code: String?, error: String?) {
                    Log.e(tag, "Gagal unbind Tuya: ${device.devId} $error")

                    // "device is removed" means it's already unbound on Tuya's
                    // side -- same practical end state as a successful unbind.
                    // This does NOT touch the physical device, fingerprints,
                    // or any local lock data -- it only cleans up our own
                    // Firebase record so the app doesn't show a dead entry.
                    if (error?.contains("removed", ignoreCase = true) == true) {
                        Log.d(tag, "Device sudah ter-unbind sebelumnya, hapus dari Firebase saja")
                        deviceRepo.deleteDevice(device.devId, onFirebaseComplete)
                    }
                }
            }
            )
        } else {
            deviceRepo.deleteDevice(device.devId, onFirebaseComplete)
        }
    }

    private val _smartLockLogs = MutableStateFlow<List<SmartLockLog>>(emptyList())
    val smartLockLogs = _smartLockLogs.asStateFlow()

    fun listenToSmartLockLogs(devId: String) {
        viewModelScope.launch {
            deviceRepo.getSmartLockLogs(devId)
                .catch { e ->
//                    Log.e("MainVM", "Gagal load logs: ${e.message}")
                }
                .collect { logs ->
                    _smartLockLogs.value = logs
                }
        }
    }

    private val _userMappingState = MutableStateFlow<Map<String, String>>(emptyMap())
    val userMappingState = _userMappingState.asStateFlow()

    private val _activeEmployees = MutableStateFlow<List<Employee>>(emptyList())
    val activeEmployees = _activeEmployees.asStateFlow()

    private val _isEmployeesLoading = MutableStateFlow(false)
    val isEmployeesLoading = _isEmployeesLoading.asStateFlow()

    private val _employeesError = MutableStateFlow<String?>(null)
    val employeesError = _employeesError.asStateFlow()

    fun fetchActiveEmployees(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isEmployeesLoading.value = true
            _employeesError.value = null
            EmployeeRepository.getActiveEmployees(forceRefresh)
                .onSuccess { list ->
                    _activeEmployees.value = list
                }
                .onFailure { err ->
                    _employeesError.value = err.message ?: "Gagal memuat data employee"
                }
            _isEmployeesLoading.value = false
        }
    }

    fun loadDeviceUsers(devId: String) {
        if (_activeEmployees.value.isEmpty()) {
            fetchActiveEmployees()
        }
        deviceRepo.observeUserMapping(devId) { mapping ->
            _userMappingState.value = mapping
        }
    }

    private val _doorSensorLogs = MutableStateFlow<List<DoorSensorLog>>(emptyList())
    val doorSensorLogs = _doorSensorLogs.asStateFlow()

    fun listenToDoorSensorLogs(devId: String) {
        viewModelScope.launch {
            deviceRepo.getDoorSensorLogs(devId)
                .catch { e ->
//                    Log.e("MainVM", "Gagal load logs: ${e.message}")
                }
                .collect { logs ->
                    _doorSensorLogs.value = logs
                }
        }
    }

    fun addDeviceUser(devId: String, userId: String, employeeId: String) {
        deviceRepo.addDeviceUser(devId, userId, employeeId)
    }

    fun deleteDeviceUser(devId: String, userId: String) {
        deviceRepo.deleteDeviceUser(devId, userId)
    }


    // ----------------------------------------------------
    // DEVICE CATEGORY
    // ----------------------------------------------------
    private fun loadCategories(homeId: String) {
        categoryRepo.getCategories(homeId) { list ->
            val categories = list.map { m ->
                DeviceCategory(
                    categoryId = m["categoryId"] as? String ?: "",
                    name = m["name"] as? String ?: "",
                    image = m["image"] as? String ?: "",
                    imageUrlOn = m["imageUrlOn"] as? String ?: "",
                    imageUrlOff = m["imageUrlOff"] as? String ?: "",
                    homeId = m["homeId"] as? String ?: ""
                )
            }
            _uiState.value = _uiState.value.copy(categories = categories)
        }
    }

    fun createCategory(name: String,image: String = "", imageUrlOn: String = "", imageUrlOff: String = "") {
        val homeId = _uiState.value.selectedHomeId?.homeId ?: return
        val categoryId = "cat_${System.currentTimeMillis()}" // Placeholder ID generation

        categoryRepo.createCategory(categoryId, name, homeId, image, imageUrlOn, imageUrlOff) { success, error ->
            if (success) {
                loadCategories(homeId)
            } else {
                _uiState.value = _uiState.value.copy(error = error)
            }
        }
    }


    // ----------------------------------------------------
    // SCENES
    // ----------------------------------------------------
    private var sceneEventListener: ChildEventListener? = null
    private val dbRef = FirebaseDatabase.getInstance("https://sasi-smart-life-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("device")

    private fun loadScenes(homeId: String) {
        sceneRepo.getScenes(homeId) { list ->
            val scenes = list.map { m ->
                SmartScene(
                    sceneId = m["sceneId"].toString(),
                    homeId = homeId,
                    isActive = m["isActive"] as? Boolean ?: true,
                    name = m["name"] as? String ?: "Unknown",
                    category = m["category"] as? String ?: "",
                    ifData = (m["ifData"] as? List<Map<String, Any>>)?.map {
                        SceneCondition(
                            devId = it["devId"] as String,
                            operator = it["operator"] as String,
                            status = (it["status"] as Number).toInt())

                    } ?: emptyList(),
                    logic = m["logic"] as? String ?: "",
                    schedule = SceneSchedule(
                        enabled = (m["schedule"] as? Map<*, *>)?.get("enabled") as? Boolean
                            ?: false,
                        startTime = (m["schedule"] as? Map<*, *>)?.get("startTime") as? String
                            ?: "",
                        endTime = (m["schedule"] as? Map<*, *>)?.get("endTime") as? String
                            ?: "",
                        days = (m["schedule"] as? Map<*, *>)?.get("days") as? Map<String, Boolean>
                            ?: emptyMap()
                    ),
                    thenAction = (m["thenAction"] as? List<Map<String, Any>>)?.map {
                        SceneAction(it["devId"] as String, (it["status"] as Number).toInt())
                    } ?: emptyList()
                )
            }
            _uiState.value = _uiState.value.copy(scenes = scenes)
        }
    }

    fun addScene(rawScene: SmartScene) {
        val currentHome = _uiState.value.selectedHomeId

        if (currentHome == null) {
            _uiState.value = _uiState.value.copy(error = "No Home Selected!")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true)

        val finalScene = rawScene.copy(
            homeId = currentHome.homeId
        )

        sceneRepo.addScene(finalScene) { success ->
            if (success) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    info = "Scene berhasil dibuat!"
                )
                loadScenes(currentHome.homeId)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Gagal menyimpan scene."
                )
            }
        }
    }

    fun updateScene(scene: SmartScene) {
        Log.d(tag, "updateScene: $scene")
        val sceneId = scene.sceneId

        sceneRepo.updateScene(sceneId ,scene) { success ->
            if (success) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    info = "Scene berhasil diperbarui!"
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Gagal menyimpan scene."
                )
            }
        }
    }

    fun deleteScene(sceneId: String) {
        val currentHomeId = _uiState.value.selectedHomeId?.homeId ?: return

        sceneRepo.deleteScene(sceneId) { success, message ->
            if (success) {
                loadScenes(currentHomeId)

                _uiState.value = _uiState.value.copy(
                    info = "Ruangan berhasil dihapus",
                    error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    error = message ?: "Gagal menghapus ruangan"
                )
            }
        }
    }

    fun toggleSceneActive(sceneId: String, currentStatus: Boolean) {
        val newStatus = !currentStatus
        sceneRepo.updateSceneStatus(sceneId, newStatus) { success ->
            if (success) {
                val currentHomeId = _uiState.value.selectedHomeId?.homeId
                if (currentHomeId != null) loadScenes(currentHomeId)

            }
        }
    }

    private fun setGateCommand(
        roomId: String,
        devId: String,
        command: Int
    ) {
        if (command !in 1..3) return

        deviceRepo.updateGateStatus(
            roomId = roomId,
            devId = devId,
            command = command
        ) { success, error ->

            if (!success) {
                _uiState.value = _uiState.value.copy(
                    error = error ?: "Gagal mengirim perintah Gate"
                )
            }
        }
    }

    fun openGate(roomId: String, devId: String) {
        setGateCommand(
            roomId = roomId,
            devId = devId,
            command = 1
        )
    }

    fun closeGate(roomId: String, devId: String) {
        setGateCommand(
            roomId = roomId,
            devId = devId,
            command = 2
        )
    }

    fun stopGate(roomId: String, devId: String) {
        setGateCommand(
            roomId = roomId,
            devId = devId,
            command = 3
        )
    }

    fun listenToGateStatus(
        roomId: String,
        safetyDevId: String,
        gateDevId: String
    ) {
        deviceRepo.observeGateStatus(
            roomId = roomId,
            safetyDevId = safetyDevId,
            gateDevId = gateDevId
        ) { safety, command ->

            _gateStatus.value = GateStatus(
                command = command,
                safety = safety
            )
        }
    }
}