package com.example.hablalma.Models

data class Usuario(
    val uid: String,
    val nombre: String = "",
    val rol: Int = 0
) {
    val esAdmin: Boolean
        get() = rol == 1
}