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
    val grasas100: Double,
    val momento: String = ""
) {
    fun calorias() = calorias100 * gramos / 100
    fun proteinas() = proteinas100 * gramos / 100
    fun carbos() = carbos100 * gramos / 100
    fun grasas() = grasas100 * gramos / 100
}

val MOMENTOS = listOf("Desayuno", "Almuerzo", "Once", "Cena", "Colación")

fun momentoPorHora(hora: Int) = when (hora) {
    in 5..11 -> "Desayuno"
    in 12..15 -> "Almuerzo"
    in 16..19 -> "Once"
    in 20..23 -> "Cena"
    else -> "Colación"
}
