package com.example.sasi_smart_life.data.models

data class LocationCompany(
    val id: Int = 0,
    val name: String = "",
    val code: String = ""
)

data class LocationArea(
    val id: Int = 0,
    val name: String = "",
    val fullLabel: String = "",
    val buildingId: Int = 0,
    val buildingName: String = "",
    val plantId: Int = 0,
    val plantName: String = ""
)

data class LocationBuilding(
    val id: Int = 0,
    val name: String = "",
    val plantId: Int = 0,
    val plantName: String = "",
    val companyCode: String = "",
    val areas: List<LocationArea> = emptyList()
)

data class LocationPlant(
    val id: Int = 0,
    val companyId: Int = 0,
    val company: LocationCompany? = null,
    val name: String = "",
    val type: String = "",
    val isHeadOffice: Boolean = false,
    val address: String = "",
    val buildings: List<LocationBuilding> = emptyList()
)
