package com.example.controlacademico

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "Alumno" // Roles: Administrador, Profesor, Alumno default: Alumno
)
