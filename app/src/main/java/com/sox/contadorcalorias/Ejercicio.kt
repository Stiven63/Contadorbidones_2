package com.sox.contadorcalorias

import androidx.annotation.DrawableRes
import kotlin.math.roundToInt

data class Ejercicio(
    val id: Long = 0,
    val fecha: String,
    val nombre: String,
    val minutos: Int,
    val calorias: Double
)

// met = cuantas veces mas gasta el cuerpo comparado con estar en reposo
// valores del Compendium of Physical Activities 2024
class TipoEjercicio(val nombre: String, val met: Double, @DrawableRes val icono: Int, val detalle: String)

val TIPOS = listOf(
    TipoEjercicio("Caminar", 3.8, R.drawable.ic_caminar, "A paso normal, unos 5 km/h"),
    TipoEjercicio("Caminar rápido", 4.8, R.drawable.ic_actividad, "Puedes hablar, pero no cantar"),
    TipoEjercicio("Trotar", 7.5, R.drawable.ic_correr, "A tu propio ritmo"),
    TipoEjercicio("Bicicleta", 6.8, R.drawable.ic_bici, "Paseo suave, 16 a 19 km/h"),
    TipoEjercicio("Pesas", 3.5, R.drawable.ic_pesas, "Rutina de 8 a 15 repeticiones, contando descansos"),
    TipoEjercicio("Pichanga", 7.0, R.drawable.ic_pelota, "Fútbol entre amigos"),
    TipoEjercicio("Nadar", 5.8, R.drawable.ic_agua, "Crol suave"),
    TipoEjercicio("Saltar la cuerda", 8.3, R.drawable.ic_rayo, "Lento, menos de 100 saltos por minuto"),
    TipoEjercicio("Bailar", 5.0, R.drawable.ic_baile, "Intensidad moderada"),
    TipoEjercicio("Circuito en casa", 6.0, R.drawable.ic_corazon, "Sentadillas, flexiones y abdominales"),
    TipoEjercicio("Subir escaleras", 4.5, R.drawable.ic_escalera, "A paso lento"),
    TipoEjercicio("Subir un cerro", 6.0, R.drawable.ic_cerro, "Caminata por senderos"),
    TipoEjercicio("Yoga", 2.3, R.drawable.ic_luna, "Hatha, ideal para días suaves"),
    TipoEjercicio("Limpiar la casa", 3.3, R.drawable.ic_limpieza, "Barrer, trapear y ordenar")
)

const val PESO_SI_FALTA = 70.0
const val MINUTOS_DIA = 30
const val MINUTOS_SEMANA = 150

fun caloriasEjercicio(met: Double, peso: Double, minutos: Int) = met * peso * minutos / 60

fun iconoDe(nombre: String) = TIPOS.find { it.nombre == nombre }?.icono ?: R.drawable.ic_fuego

// para la OMS un minuto intenso vale por dos moderados, y lo muy suave no suma
fun minutosActivos(lista: List<Ejercicio>): Int = lista.sumOf { e ->
    val met = TIPOS.find { it.nombre == e.nombre }?.met ?: 3.0
    val factor = if (met >= 6) 2.0 else if (met >= 3) 1.0 else 0.0
    e.minutos * factor
}.roundToInt()
