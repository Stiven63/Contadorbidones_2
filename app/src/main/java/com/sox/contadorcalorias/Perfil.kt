package com.sox.contadorcalorias

import kotlin.math.ceil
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
    val cadera: Double? = null,
    val pesoMeta: Double? = null // si es null lo calcula la app
)

data class Plan(
    val calorias: Int,         // lo que tiene que comer al dia
    val mantencion: Int,
    val reposo: Int,
    val gastoBase: Int,        // lo que gasta un dia sin entrenar
    val proteinas: Int,
    val carbos: Int,
    val grasas: Int,
    val pesoMin: Double,
    val pesoMax: Double,
    val grasaCorporal: Double,
    val conMedidas: Boolean,
    val pesoMeta: Double,
    val metaMinima: Double,    // hasta donde se puede mover el peso meta
    val metaMaxima: Double,
    val cambioSemana: Double,  // kilos por semana, negativo si baja
    val semanas: Int?,
    val minutosSemana: Int,
    val quemarSemana: Int,
    val llego: Boolean,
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

fun sesionesSemana(entreno: String) = when (entreno) {
    "1 a 3 días" -> 2.0
    "4 a 5 días" -> 4.5
    "6 a 7 días" -> 6.5
    else -> 0.0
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

// sin medidas se estima con peso, estatura y edad (formula de Deurenberg)
fun grasaPorImc(p: Perfil): Double {
    val imc = p.peso / ((p.estatura / 100) * (p.estatura / 100))
    val sexo = if (p.sexo == "Hombre") 1 else 0
    return (1.2 * imc + 0.23 * p.edad - 10.8 * sexo - 5.4).coerceIn(5.0, 55.0)
}

fun redondear10(numero: Double) = (numero / 10).roundToInt() * 10
fun redondearMedio(numero: Double) = (numero * 2).roundToInt() / 2.0

fun calcularPlan(p: Perfil): Plan {
    val hombre = p.sexo == "Hombre"
    val metros = p.estatura / 100
    val pesoMin = 18.5 * metros * metros
    val pesoMax = 24.9 * metros * metros
    val reposo = gastoReposo(p)
    val mantencion = reposo * factorActividad(p.entreno)
    val conMedidas = calcularGrasa(p) != null
    val grasa = calcularGrasa(p) ?: grasaPorImc(p)
    val masaMagra = p.peso * (1 - grasa / 100)

    // 1) el peso meta manda en todo lo demas
    var metaMinima = p.peso
    var metaMaxima = p.peso
    var ideal = p.peso
    if (p.objetivo == "Definición") {
        // mismo musculo, pero con 15 % de grasa (hombres) o 23 % (mujeres)
        ideal = min(p.peso, max(masaMagra / (1 - if (hombre) 0.15 else 0.23), 20 * metros * metros))
        metaMinima = min(p.peso, max(masaMagra / (1 - if (hombre) 0.10 else 0.18), pesoMin))
    } else if (p.objetivo == "Volumen") {
        ideal = max(p.peso, min(p.peso * 1.05, 27 * metros * metros))
        metaMaxima = p.peso * 1.10
    }
    val meta = max(p.pesoMeta ?: redondearMedio(ideal), min(pesoMin, p.peso))

    // 2) segun cuanto falta para la meta se calcula cuanto comer
    val falta = p.peso - meta
    var aviso = ""
    var calorias = mantencion
    var llego = false
    if (p.objetivo == "Definición") {
        if (p.peso * 0.98 < pesoMin) {
            aviso = "Tu peso ya está en el límite bajo para tu estatura, así que no te conviene bajar más. " +
                "Te dejé las calorías para mantenerte."
        } else if (falta < 0.5) {
            llego = true
        } else {
            val baja = if (falta < 3) 0.10 else if (falta < 8) 0.15 else 0.20
            // nunca menos de lo que gasta en reposo ni bajar mas de 0,7 % del peso por semana
            val minimo = maxOf(reposo, if (hombre) 1500.0 else 1200.0, mantencion - 7.7 * p.peso)
            calorias = min(mantencion, max(mantencion * (1 - baja), minimo))
        }
    } else if (p.objetivo == "Volumen") {
        if (falta > -0.5) llego = true else calorias = mantencion * 1.10
    }
    val total = redondear10(calorias)
    if (p.objetivo == "Definición" && !llego && aviso.isEmpty() && mantencion - total < 40) {
        aviso = "Con lo que te mueves hoy no conviene comer menos. Para avanzar, súmale movimiento."
    }
    val diferencia = total - mantencion
    val cambioSemana = if (kotlin.math.abs(diferencia) < 40) 0.0 else diferencia * 7 / 7700
    val semanas = if (cambioSemana == 0.0) null else ceil(kotlin.math.abs(falta / cambioSemana)).toInt()

    // 3) macros
    val porKilo = when (p.objetivo) {
        "Definición" -> 2.0
        "Volumen" -> 1.8
        else -> 1.6
    }
    val proteinas = (min(p.peso, pesoMax) * porKilo).roundToInt()
    val grasas = (total * 0.25 / 9).roundToInt()
    val carbos = max(0, ((total - proteinas * 4 - grasas * 9) / 4.0).roundToInt())

    // 4) cuanto moverse: sesiones de 45 min, o caminar 30 min 5 veces si no entrena
    val sesiones = sesionesSemana(p.entreno)
    val minutos = if (sesiones == 0.0) 150.0 else max(150.0, sesiones * 45)
    val quemar = caloriasEjercicio(if (sesiones == 0.0) 3.8 else 5.0, p.peso, minutos.roundToInt())
    // al gasto promedio le saco el entreno, para sumar despues lo que realmente hizo
    val entrenoDiario = 4.0 * p.peso * 0.75 * sesiones / 7

    return Plan(
        calorias = total, mantencion = redondear10(mantencion), reposo = reposo.roundToInt(),
        gastoBase = redondear10(mantencion - entrenoDiario),
        proteinas = proteinas, carbos = carbos, grasas = grasas,
        pesoMin = pesoMin, pesoMax = pesoMax, grasaCorporal = grasa, conMedidas = conMedidas,
        pesoMeta = meta, metaMinima = metaMinima, metaMaxima = metaMaxima,
        cambioSemana = cambioSemana, semanas = semanas,
        minutosSemana = minutos.roundToInt(), quemarSemana = redondear10(quemar),
        llego = llego, aviso = aviso
    )
}

// lo que gasto un dia: el gasto base mas lo que se movio (sin contar dos veces el reposo)
fun gastoDelDia(plan: Plan, peso: Double, ejercicios: List<Ejercicio>): Int {
    val extra = ejercicios.sumOf { max(0.0, it.calorias - peso * it.minutos / 60) }
    return plan.gastoBase + extra.roundToInt()
}

fun vasosMeta(sexo: String) = if (sexo == "Mujer") 6 else 8
