package com.example.hablalma.Datos

import com.example.hablalma.Models.Usuario

import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.firestore

class UserRepository {

    private val db = Firebase.firestore

    fun crear(user: Usuario) = db.collection("usuarios").add(user)

    fun login(user: Usuario): Task<QuerySnapshot> {
        val coleccionUser = db.collection("usuarios")

        val consultaUsuarios = coleccionUser.whereEqualTo("uid", user.uid)

        val tareaConsulta = consultaUsuarios.get()
        return tareaConsulta
    }
}