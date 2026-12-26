package com.sox.contadorcalorias

import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Perfil(
    val sexo: String,        // "Hombre" o "Mujer"
    val edad: Int,
    val estatura: Double,    // cm
    val peso: Double,        // kg
    val entreno: String,
    val objetivo: String,
    val cintura: Double? = null, // las medidas son opcionales
    val cuello: Double? = null,
    val cadera: Double? = null
)

data class Plan(
    val calorias: Int,
    val mantencion: Int,
    val proteinas: Int,
    val carbos: Int,
    val grasas: Int,
    val pesoMin: Double,
    val pesoMax: Double,
    val grasaCorporal: Double?,
    val pesoDefinicion: Double?,
    val aviso: String
)

val ENTRENOS = listOf("No entreno", "1 a 3 días", "4 a 5 días", "6 a 7 días")
val OBJETIVOS = listOf("Definición", "Mantener", "Volumen")

// factor de actividad segun los dias que entrena
fun factorActividad(entreno: String) = when (entreno) {
    "1 a 3 días" -> 1.375
    "4 a 5 días" -> 1.55
    "6 a 7 días" -> 1.725
    else -> 1.2
}

// formula de Mifflin-St Jeor: lo que gasta el cuerpo en reposo
fun gastoReposo(p: Perfil): Double {
    val base = 10 * p.peso + 6.25 * p.estatura - 5 * p.edad
    return if (p.sexo == "Hombre") base + 5 else base - 161
}

// porcentaje de grasa con el metodo de la marina de EEUU, en cm
fun calcularGrasa(p: Perfil): Double? {
    val cintura = p.cintura ?: return null
    val cuello = p.cuello ?: return null
    val resultado = if (p.sexo == "Hombre") {
        if (cintura <= cuello) return null
        495 / (1.0324 - 0.19077 * log10(cintura - cuello) + 0.15456 * log10(p.estatura)) - 450
    } else {
        val cadera = p.cadera ?: return null
        if (cintura + cadera <= cuello) return null
        495 / (1.29579 - 0.35004 * log10(cintura + cadera - cuello) + 0.22100 * log10(p.estatura)) - 450
    }
    return if (resultado in 3.0..60.0) resultado else null
}

fun redondear10(numero: Double) = (numero / 10).roundToInt() * 10

fun calcularPlan(p: Perfil): Plan {
    val metros = p.estatura / 100
    val pesoMin = 18.5 * metros * metros
    val pesoMax = 24.9 * metros * metros
    val reposo = gastoReposo(p)
    val mantencion = reposo * factorActividad(p.entreno)

    var aviso = ""
    var calorias = mantencion
    if (p.objetivo == "Volumen") {
        calorias = mantencion * 1.10
    } else if (p.objetivo == "Definición") {
        if (p.peso * 0.98 < pesoMin) {
            aviso = "Tu peso ya está en el límite bajo para tu estatura, así que no te conviene bajar más. " +
                "Te dejé las calorías para mantenerte."
        } else {
            // baja moderada y nunca menos de lo que gasta el cuerpo en reposo
            val minimo = max(reposo, if (p.sexo == "Hombre") 1500.0 else 1200.0)
            calorias = min(mantencion, max(mantencion * 0.85, minimo))
        }
    }
    val total = redondear10(calorias)

    // proteina por kilo, sin pasarse si la persona tiene harto peso de mas
    val porKilo = when (p.objetivo) {
        "Definición" -> 2.0
        "Volumen" -> 1.8
        else -> 1.6
    }
    val proteinas = (min(p.peso, pesoMax) * porKilo).roundToInt()
    val grasas = (total * 0.25 / 9).roundToInt()
    val carbos = max(0, ((total - proteinas * 4 - grasas * 9) / 4.0).roundToInt())

    // peso que tendria con la misma masa magra y un porcentaje de grasa de definicion
    val grasa = calcularGrasa(p)
    var pesoDefinicion: Double? = null
    if (grasa != null) {
        val metaGrasa = if (p.sexo == "Hombre") 0.15 else 0.23
        val masaMagra = p.peso * (1 - grasa / 100)
        pesoDefinicion = max(masaMagra / (1 - metaGrasa), pesoMin)
    }

    return Plan(
        total, redondear10(mantencion), proteinas, carbos, grasas,
        pesoMin, pesoMax, grasa, pesoDefinicion, aviso
    )
}
