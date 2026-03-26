package com.example.controlacademico

import java.util.Date

data class Attendance(
    val id: String = "",
    val studentId: String = "",
    val subjectId: String = "",
    val date: Date = Date(),
    val status: String = "Asistió"
)
