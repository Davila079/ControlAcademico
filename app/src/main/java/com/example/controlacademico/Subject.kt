package com.example.controlacademico

data class Subject(
    val id: String = "",
    val name: String = "",
    val teacherId: String = "",
    val studentIds: List<String> = emptyList(),
    val days: List<String> = emptyList(), // Lista de días de la semana
    val startTime: String = "",
    val endTime: String = "",
    val schedule: String = ""
)
