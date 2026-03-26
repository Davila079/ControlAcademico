package com.example.controlacademico

data class Grade(
    val studentId: String = "",
    val subjectId: String = "",
    val score: Double = 0.0,
    val date: java.util.Date = java.util.Date()
)
