package com.example.sasi_smart_life.data.repository

import android.util.Log
import com.example.sasi_smart_life.data.models.Employee
import com.example.sasi_smart_life.data.models.EmployeeDepartment
import com.example.sasi_smart_life.data.models.EmployeeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object EmployeeRepository {

    private const val TAG = "EmployeeRepo_SASI"
    private const val ACTIVE_EMPLOYEES_URL = "https://app.sasisolo-server.com/api/employees/active"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val fetchMutex = Mutex()

    @Volatile
    private var cachedEmployees: List<Employee> = emptyList()

    @Volatile
    private var cachedById: Map<String, Employee> = emptyMap()

    suspend fun getActiveEmployees(forceRefresh: Boolean = false): Result<List<Employee>> =
        fetchMutex.withLock {
            if (!forceRefresh && cachedEmployees.isNotEmpty()) {
                return@withLock Result.success(cachedEmployees)
            }

            withContext(Dispatchers.IO) {
                try {
                    val request = Request.Builder()
                        .url(ACTIVE_EMPLOYEES_URL)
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
                        val employeesArray = resultObj?.optJSONArray("employees")
                            ?: return@withContext Result.success(emptyList())

                        val parsed = buildList {
                            for (i in 0 until employeesArray.length()) {
                                val obj = employeesArray.optJSONObject(i) ?: continue
                                val deptObj = obj.optJSONObject("department")
                                val statusObj = obj.optJSONObject("status_employee")

                                add(
                                    Employee(
                                        id = obj.optInt("id"),
                                        nip = obj.optString("nip", ""),
                                        name = obj.optString("name", ""),
                                        department = deptObj?.let {
                                            EmployeeDepartment(
                                                id = it.optInt("id"),
                                                name = it.optString("name", ""),
                                                code = it.optString("code", "")
                                            )
                                        },
                                        foto = obj.optString("foto", "").takeIf { it.isNotBlank() && it != "null" },
                                        statusEmployee = statusObj?.let {
                                            EmployeeStatus(
                                                code = it.optInt("code"),
                                                label = it.optString("label", "")
                                            )
                                        }
                                    )
                                )
                            }
                        }.sortedBy { it.name.lowercase() }

                        cachedEmployees = parsed
                        cachedById = parsed.associateBy { it.id.toString() }
                        Result.success(parsed)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Gagal mengambil data employee aktif: ${e.message}", e)
                    Result.failure(e)
                }
            }
        }

    fun getCachedEmployee(employeeId: String): Employee? = cachedById[employeeId]

    /**
     * Resolves a stored Firebase value (either an employee ID or a legacy plain name)
     * into a display name using the cached active employees list.
     */
    suspend fun resolveDisplayName(storedValue: String): String {
        if (cachedById.isEmpty()) {
            getActiveEmployees()
        }
        val emp = cachedById[storedValue]
        if (emp != null) return emp.name
        return if (storedValue.all { it.isDigit() }) {
            "Inactive Employee ($storedValue)"
        } else {
            storedValue
        }
    }
}
