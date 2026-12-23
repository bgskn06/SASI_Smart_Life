package com.example.sasi_smart_life.data.models

data class EmployeeDepartment(
    val id: Int = 0,
    val name: String = "",
    val code: String = ""
)

data class EmployeeStatus(
    val code: Int = 0,
    val label: String = ""
)

data class Employee(
    val id: Int = 0,
    val nip: String = "",
    val name: String = "",
    val department: EmployeeDepartment? = null,
    val foto: String? = null,
    val statusEmployee: EmployeeStatus? = null
)
