package com.example.sasi_smart_life.data.repository

import android.util.Log
import com.example.sasi_smart_life.data.models.LocationArea
import com.example.sasi_smart_life.data.models.LocationBuilding
import com.example.sasi_smart_life.data.models.LocationCompany
import com.example.sasi_smart_life.data.models.LocationPlant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object LocationRepository {

    private const val TAG = "LocationRepo_SASI"
    private const val LOCATIONS_URL = "https://app.sasisolo-server.com/api/locations"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val fetchMutex = Mutex()

    @Volatile
    private var cachedPlants: List<LocationPlant> = emptyList()

    @Volatile
    private var cachedBuildingsById: Map<Int, LocationBuilding> = emptyMap()

    @Volatile
    private var cachedAreasById: Map<Int, LocationArea> = emptyMap()

    suspend fun getLocations(forceRefresh: Boolean = false): Result<List<LocationPlant>> =
        fetchMutex.withLock {
            if (!forceRefresh && cachedPlants.isNotEmpty()) {
                return@withLock Result.success(cachedPlants)
            }

            withContext(Dispatchers.IO) {
                try {
                    val request = Request.Builder()
                        .url(LOCATIONS_URL)
                        .get()
                        .build()

                    client.newCall(request).execute().use { response ->
                        val bodyString = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@withContext Result.failure(
                                IllegalStateException("HTTP ${response.code}: ${response.message}")
                            )
                        }

                        val root = JSONObject(bodyString)
                        val resultObj = root.optJSONObject("result")
                        val plantsArray = resultObj?.optJSONArray("plants")
                            ?: return@withContext Result.success(emptyList())

                        val buildingsMap = mutableMapOf<Int, LocationBuilding>()
                        val areasMap = mutableMapOf<Int, LocationArea>()

                        val parsedPlants = buildList {
                            for (i in 0 until plantsArray.length()) {
                                val plantObj = plantsArray.optJSONObject(i) ?: continue
                                val plantId = plantObj.optInt("id")
                                val plantName = plantObj.optString("name", "")
                                val companyObj = plantObj.optJSONObject("company")
                                val company = companyObj?.let {
                                    LocationCompany(
                                        id = it.optInt("id"),
                                        name = it.optString("name", ""),
                                        code = it.optString("code", "")
                                    )
                                }
                                val companyCode = company?.code.orEmpty()

                                val buildingsArray = plantObj.optJSONArray("buildings")
                                val parsedBuildings = buildList {
                                    if (buildingsArray != null) {
                                        for (j in 0 until buildingsArray.length()) {
                                            val bObj = buildingsArray.optJSONObject(j) ?: continue
                                            val buildingId = bObj.optInt("id")
                                            val buildingName = bObj.optString("name", "")

                                            val areasArray = bObj.optJSONArray("areas")
                                            val parsedAreas = buildList {
                                                if (areasArray != null) {
                                                    for (k in 0 until areasArray.length()) {
                                                        val aObj = areasArray.optJSONObject(k) ?: continue
                                                        val area = LocationArea(
                                                            id = aObj.optInt("id"),
                                                            name = aObj.optString("name", ""),
                                                            fullLabel = aObj.optString("full_label", ""),
                                                            buildingId = buildingId,
                                                            buildingName = buildingName,
                                                            plantId = plantId,
                                                            plantName = plantName
                                                        )
                                                        areasMap[area.id] = area
                                                        add(area)
                                                    }
                                                }
                                            }

                                            val building = LocationBuilding(
                                                id = buildingId,
                                                name = buildingName,
                                                plantId = plantId,
                                                plantName = plantName,
                                                companyCode = companyCode,
                                                areas = parsedAreas
                                            )
                                            buildingsMap[building.id] = building
                                            add(building)
                                        }
                                    }
                                }

                                add(
                                    LocationPlant(
                                        id = plantId,
                                        companyId = plantObj.optInt("company_id"),
                                        company = company,
                                        name = plantName,
                                        type = plantObj.optString("type", ""),
                                        isHeadOffice = plantObj.optBoolean("is_head_office", false),
                                        address = plantObj.optString("address", ""),
                                        buildings = parsedBuildings
                                    )
                                )
                            }
                        }

                        cachedPlants = parsedPlants
                        cachedBuildingsById = buildingsMap
                        cachedAreasById = areasMap
                        Result.success(parsedPlants)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Gagal mengambil data lokasi: ${e.message}", e)
                    Result.failure(e)
                }
            }
        }

    fun getAllBuildings(): List<LocationBuilding> =
        cachedPlants.flatMap { it.buildings }

    fun getAllAreas(): List<LocationArea> =
        cachedPlants.flatMap { it.buildings }.flatMap { it.areas }

    fun getBuildingById(buildingId: Int): LocationBuilding? = cachedBuildingsById[buildingId]

    fun getAreaById(areaId: Int): LocationArea? = cachedAreasById[areaId]
}
