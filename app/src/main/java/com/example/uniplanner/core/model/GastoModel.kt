package com.example.uniplanner.core.model

data class GastoModel(
    val id: String = "",
    val concepto: String = "",
    val monto: Double = 0.0,
    val categoria: String = "Comida", // Comida, Transporte, Material, Otros
    val fecha: String = ""
)
