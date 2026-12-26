package com.sox.contadorcalorias

// los valores van por cada 100 gramos, asi al cambiar los gramos se recalcula todo
data class Comida(
    val id: Long = 0,
    val fecha: String = "",
    val nombre: String,
    val gramos: Double,
    val calorias100: Double,
    val proteinas100: Double,
    val carbos100: Double,
    val grasas100: Double
) {
    fun calorias() = calorias100 * gramos / 100
    fun proteinas() = proteinas100 * gramos / 100
    fun carbos() = carbos100 * gramos / 100
    fun grasas() = grasas100 * gramos / 100
}
