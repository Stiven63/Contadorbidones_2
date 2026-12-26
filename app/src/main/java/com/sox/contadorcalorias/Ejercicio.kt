package com.sox.contadorcalorias

import androidx.annotation.DrawableRes
import java.text.Normalizer
import kotlin.math.roundToInt

data class Ejercicio(
    val id: Long = 0,
    val fecha: String,
    val nombre: String,
    val minutos: Int,
    val calorias: Double,
    val met: Double = 3.0
)

// met = cuantas veces mas gasta el cuerpo comparado con estar en reposo
// valores del Compendium of Physical Activities 2024
// las palabras sirven para entender lo que escribe la persona, van sin tilde
class TipoEjercicio(
    val nombre: String,
    val grupo: String,
    val met: Double,
    @DrawableRes val icono: Int,
    val palabras: String
)

val GRUPOS = listOf("Todo", "Fútbol", "Correr y caminar", "Gimnasio", "Bici", "Deportes", "Agua", "Baile y clases", "Combate", "Diario")

val TIPOS = listOf(
    TipoEjercicio("Fútbol con amigos", "Fútbol", 7.0, R.drawable.ic_pelota, "futbol,pichanga,pelota,partido"),
    TipoEjercicio("Baby fútbol 5x5 en cemento", "Fútbol", 7.8, R.drawable.ic_pelota, "futbol,baby,5x5,5 contra 5,cemento,futsal,multicancha,gimnasio techado"),
    TipoEjercicio("Futbolito 7x7 en pasto sintético", "Fútbol", 7.0, R.drawable.ic_pelota, "futbol,futbolito,7x7,6x6,sintetico"),
    TipoEjercicio("Fútbol 11 en cancha grande", "Fútbol", 7.0, R.drawable.ic_pelota, "futbol,11x11,11 contra 11,cancha grande,cancha normal,tierra"),
    TipoEjercicio("Partido de campeonato", "Fútbol", 9.5, R.drawable.ic_pelota, "futbol,campeonato,liga,competitivo,torneo"),

    TipoEjercicio("Trotar", "Correr y caminar", 7.5, R.drawable.ic_correr, "trote,trotar,trotando,troto,jogging"),
    TipoEjercicio("Correr a 8 km/h", "Correr y caminar", 8.5, R.drawable.ic_correr, "corri,correr,corriendo,running"),
    TipoEjercicio("Correr a 10 km/h", "Correr y caminar", 9.3, R.drawable.ic_correr, "corri,correr,corriendo,10 km/h"),
    TipoEjercicio("Correr rápido a 12 km/h", "Correr y caminar", 12.0, R.drawable.ic_correr, "corri rapido,correr rapido,sprint,12 km/h,piques"),
    TipoEjercicio("Caminar", "Correr y caminar", 3.8, R.drawable.ic_caminar, "camine,caminar,caminando,caminata"),
    TipoEjercicio("Caminar rápido", "Correr y caminar", 4.8, R.drawable.ic_actividad, "camine rapido,caminar rapido,caminata rapida"),
    TipoEjercicio("Caminar lento", "Correr y caminar", 2.8, R.drawable.ic_caminar, "camine lento,caminar lento,pasear"),
    TipoEjercicio("Caminar en subida", "Correr y caminar", 7.0, R.drawable.ic_escalera, "subida,inclinacion,trotadora inclinada"),
    TipoEjercicio("Pasear al perro", "Correr y caminar", 3.0, R.drawable.ic_caminar, "perro,perra,perrita,perritas,mascota"),
    TipoEjercicio("Subir un cerro", "Correr y caminar", 6.0, R.drawable.ic_cerro, "cerro,trekking,senderismo,hiking"),
    TipoEjercicio("Subir escaleras", "Correr y caminar", 4.5, R.drawable.ic_escalera, "escalera,escaleras"),

    TipoEjercicio("Pesas", "Gimnasio", 3.5, R.drawable.ic_pesas, "pesas,gimnasio,gym,maquinas,musculacion,entrene"),
    TipoEjercicio("Pesas pesadas", "Gimnasio", 6.0, R.drawable.ic_pesas, "pesas pesadas,powerlifting,fuerza,culturismo"),
    TipoEjercicio("Sentadillas y peso muerto", "Gimnasio", 5.0, R.drawable.ic_pesas, "sentadilla,sentadillas,peso muerto,pierna,piernas"),
    TipoEjercicio("Superseries", "Gimnasio", 5.8, R.drawable.ic_pesas, "superserie,superseries,biserie"),
    TipoEjercicio("Flexiones, abdominales y barras", "Gimnasio", 3.8, R.drawable.ic_corazon, "flexiones,abdominales,barras,dominadas,lagartijas,calistenia"),
    TipoEjercicio("Calistenia intensa", "Gimnasio", 7.5, R.drawable.ic_corazon, "calistenia intensa,burpees,burpee"),
    TipoEjercicio("Circuito en casa", "Gimnasio", 6.0, R.drawable.ic_casa, "circuito,rutina,ejercicios en casa"),
    TipoEjercicio("HIIT", "Gimnasio", 7.0, R.drawable.ic_rayo, "hiit,intervalos,tabata"),
    TipoEjercicio("HIIT intenso tipo CrossFit", "Gimnasio", 11.0, R.drawable.ic_rayo, "crossfit,wod,hiit intenso"),
    TipoEjercicio("Elíptica", "Gimnasio", 5.0, R.drawable.ic_actividad, "eliptica"),
    TipoEjercicio("Escaladora", "Gimnasio", 9.3, R.drawable.ic_escalera, "escaladora"),
    TipoEjercicio("Remo en máquina", "Gimnasio", 5.0, R.drawable.ic_agua, "remo,remadora"),
    TipoEjercicio("Saltar la cuerda", "Gimnasio", 8.3, R.drawable.ic_rayo, "cuerda,saltar cuerda"),
    TipoEjercicio("Saltar la cuerda rápido", "Gimnasio", 11.8, R.drawable.ic_rayo, "cuerda rapido,cuerda rapida"),

    TipoEjercicio("Bicicleta de paseo", "Bici", 6.8, R.drawable.ic_bici, "bici,bicicleta,pedalee,cicleta"),
    TipoEjercicio("Bicicleta a buen ritmo", "Bici", 8.0, R.drawable.ic_bici, "bici rapido,bicicleta rapido,ciclismo"),
    TipoEjercicio("Mountain bike", "Bici", 8.5, R.drawable.ic_bici, "mountain bike,mtb,bici en cerro"),
    TipoEjercicio("Bicicleta estática", "Bici", 6.8, R.drawable.ic_bici, "bici estatica,bicicleta estatica,bici fija"),
    TipoEjercicio("Spinning", "Bici", 9.0, R.drawable.ic_bici, "spinning,spin"),

    TipoEjercicio("Básquetbol, partido", "Deportes", 8.0, R.drawable.ic_pelota, "basquetbol,basquet,basket"),
    TipoEjercicio("Básquetbol, tirar al aro", "Deportes", 5.0, R.drawable.ic_pelota, "basquetbol tirar,aro,tiros"),
    TipoEjercicio("Vóleibol", "Deportes", 3.0, R.drawable.ic_pelota, "voleibol,voley,volley"),
    TipoEjercicio("Vóleibol playa", "Deportes", 8.0, R.drawable.ic_pelota, "voleibol playa,voley playa,volley playa"),
    TipoEjercicio("Tenis singles", "Deportes", 8.0, R.drawable.ic_pelota, "tenis"),
    TipoEjercicio("Tenis dobles", "Deportes", 6.0, R.drawable.ic_pelota, "tenis dobles"),
    TipoEjercicio("Pádel", "Deportes", 6.0, R.drawable.ic_pelota, "padel"),
    TipoEjercicio("Ping pong", "Deportes", 4.0, R.drawable.ic_pelota, "ping pong,tenis de mesa"),
    TipoEjercicio("Bádminton", "Deportes", 5.5, R.drawable.ic_pelota, "badminton"),
    TipoEjercicio("Hándbol", "Deportes", 8.0, R.drawable.ic_pelota, "handbol,balonmano,handball"),
    TipoEjercicio("Rugby", "Deportes", 8.3, R.drawable.ic_pelota, "rugby"),
    TipoEjercicio("Skate", "Deportes", 5.0, R.drawable.ic_rayo, "skate,patineta"),
    TipoEjercicio("Patines", "Deportes", 7.5, R.drawable.ic_rayo, "patines,patinar,patine,rollers"),
    TipoEjercicio("Escalada", "Deportes", 5.8, R.drawable.ic_cerro, "escalada,escalar,boulder,palestra"),

    TipoEjercicio("Nadar suave", "Agua", 5.8, R.drawable.ic_agua, "nade,nadar,nadando,natacion,piscina"),
    TipoEjercicio("Nadar rápido", "Agua", 9.8, R.drawable.ic_agua, "nade rapido,nadar rapido"),
    TipoEjercicio("Aquagym", "Agua", 5.5, R.drawable.ic_agua, "aquagym,hidrogimnasia"),
    TipoEjercicio("Surf", "Agua", 3.0, R.drawable.ic_agua, "surf,bodyboard"),
    TipoEjercicio("Kayak", "Agua", 5.0, R.drawable.ic_agua, "kayak,canotaje"),

    TipoEjercicio("Bailar", "Baile y clases", 5.0, R.drawable.ic_baile, "baile,bailar,bailando,cueca,reggaeton"),
    TipoEjercicio("Zumba", "Baile y clases", 6.5, R.drawable.ic_baile, "zumba"),
    TipoEjercicio("Aeróbica suave", "Baile y clases", 4.8, R.drawable.ic_baile, "aerobica,aerobicos"),
    TipoEjercicio("Yoga", "Baile y clases", 2.3, R.drawable.ic_luna, "yoga"),
    TipoEjercicio("Power yoga", "Baile y clases", 4.0, R.drawable.ic_luna, "power yoga"),
    TipoEjercicio("Pilates", "Baile y clases", 2.8, R.drawable.ic_luna, "pilates"),
    TipoEjercicio("Elongar", "Baile y clases", 2.3, R.drawable.ic_luna, "elongar,elongue,elongacion,estirar,estiramiento"),

    TipoEjercicio("Boxeo, saco", "Combate", 5.8, R.drawable.ic_guante, "boxeo,saco,box"),
    TipoEjercicio("Boxeo, sparring", "Combate", 7.8, R.drawable.ic_guante, "sparring"),
    TipoEjercicio("Artes marciales", "Combate", 10.3, R.drawable.ic_guante, "karate,taekwondo,judo,mma,muay thai,kickboxing,jiu jitsu,artes marciales"),
    TipoEjercicio("Artes marciales, práctica suave", "Combate", 5.3, R.drawable.ic_guante, "karate suave,judo suave"),

    TipoEjercicio("Limpiar la casa", "Diario", 3.3, R.drawable.ic_limpieza, "limpie,limpiar,limpiando,aseo,barrer,barri,ordenar,ordene"),
    TipoEjercicio("Trapear", "Diario", 3.5, R.drawable.ic_limpieza, "trapear,trapee"),
    TipoEjercicio("Jardinear", "Diario", 3.8, R.drawable.ic_grasa, "jardin,jardinear,pasto,plantas"),
    TipoEjercicio("Mover cajas o muebles", "Diario", 5.8, R.drawable.ic_casa, "cajas,muebles,mudanza,cargar,bidones"),
    TipoEjercicio("Subir bolsas por la escalera", "Diario", 5.3, R.drawable.ic_escalera, "bolsas,compras escalera"),
    TipoEjercicio("Jugar con los niños", "Diario", 3.5, R.drawable.ic_corazon, "nino,ninos,nina,ninas,hija,hijo,hijos"),
    TipoEjercicio("Carpintería", "Diario", 3.0, R.drawable.ic_casa, "carpinteria,madera")
)

const val PESO_SI_FALTA = 70.0
const val MINUTOS_SEMANA = 150

fun caloriasEjercicio(met: Double, peso: Double, minutos: Int) = met * peso * minutos / 60

fun iconoDe(nombre: String) = TIPOS.find { nombre.startsWith(it.nombre) }?.icono ?: R.drawable.ic_fuego

// para la OMS un minuto intenso vale por dos moderados, y lo muy suave no suma
fun minutosActivos(lista: List<Ejercicio>): Int = lista.sumOf {
    it.minutos * if (it.met >= 6) 2.0 else if (it.met >= 3) 1.0 else 0.0
}.roundToInt()

fun textoMinutos(m: Int): String {
    if (m < 60) return "$m min"
    return if (m % 60 == 0) "${m / 60} h" else "${m / 60} h ${m % 60} min"
}

// ---- entender frases como "trote media hora" o "jugue futbol 2 horas en cemento" ----

class Entendido(val tipo: TipoEjercicio, val minutos: Int?)

fun limpiar(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

val NUMEROS = mapOf(
    "una" to "1", "un" to "1", "dos" to "2", "tres" to "3", "cuatro" to "4", "cinco" to "5", "diez" to "10",
    "quince" to "15", "veinte" to "20", "veinticinco" to "25", "treinta" to "30", "cuarenta" to "40",
    "cuarenta y cinco" to "45", "cincuenta" to "50"
)

fun buscarMinutos(frase: String): Int? {
    var t = limpiar(frase)
    for (n in NUMEROS.keys.sortedByDescending { it.length }) {
        t = t.replace(Regex("\\b$n\\b"), NUMEROS.getValue(n))
    }
    if (Regex("3 cuartos de hora").containsMatchIn(t)) return 45
    if (Regex("cuarto de hora").containsMatchIn(t)) return 15

    var total = 0.0
    val horas = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:horas?|hrs?|h)\\b").find(t)
    if (horas != null) {
        total += horas.groupValues[1].replace(",", ".").toDouble() * 60
        if (Regex("(?:horas?|hrs?|h) y media").containsMatchIn(t)) total += 30
        if (Regex("(?:horas?|hrs?|h) y cuarto").containsMatchIn(t)) total += 15
    } else if (Regex("media hora").containsMatchIn(t)) {
        total += 30
    } else if (Regex("hora y media").containsMatchIn(t)) {
        total += 90
    }
    // no confundir "10 km" ni "5 metros" con minutos
    val minutos = Regex("(\\d+)\\s*(?:minutos?|mins?|m)\\b").find(t)
    if (minutos != null) total += minutos.groupValues[1].toDouble()
    val redondo = total.roundToInt()
    return if (redondo in 1..600) redondo else null
}

fun buscarTipo(frase: String): TipoEjercicio? {
    val t = limpiar(frase)
    var mejor: TipoEjercicio? = null
    var puntos = 0
    for (tipo in TIPOS) {
        var suma = 0
        for (palabra in tipo.palabras.split(",")) {
            // todas las partes de la palabra clave tienen que estar en la frase
            val partes = palabra.split(" ")
            if (partes.all { Regex("(^|[^a-z0-9])${Regex.escape(it)}([^a-z0-9]|$)").containsMatchIn(t) }) {
                suma += palabra.length
            }
        }
        if (suma > puntos) {
            puntos = suma
            mejor = tipo
        }
    }
    return mejor
}

// si dice los kilometros se puede sacar la velocidad, o el tiempo si no lo puso
fun conKilometros(tipo: TipoEjercicio, minutos: Int?, frase: String): Entendido {
    val km = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:km|kms|kilometros?)\\b(?!/h)").find(limpiar(frase))
        ?.groupValues?.get(1)?.replace(",", ".")?.toDouble() ?: return Entendido(tipo, minutos)
    if (minutos == null) {
        val velocidad = when {
            tipo.nombre.startsWith("Correr") -> 8.0
            tipo.nombre == "Trotar" -> 7.5
            tipo.nombre.startsWith("Caminar") -> 5.0
            tipo.grupo == "Bici" -> 17.0
            else -> return Entendido(tipo, null)
        }
        return Entendido(tipo, (km / velocidad * 60).roundToInt().coerceIn(1, 600))
    }
    if (tipo.nombre.startsWith("Correr")) {
        val velocidad = km / (minutos / 60.0)
        val nombre = if (velocidad >= 11) "Correr rápido a 12 km/h" else if (velocidad >= 9) "Correr a 10 km/h" else "Correr a 8 km/h"
        return Entendido(TIPOS.first { it.nombre == nombre }, minutos)
    }
    return Entendido(tipo, minutos)
}

fun entenderEjercicios(texto: String): List<Entendido> =
    texto.split(Regex(",(?!\\d)|[;+\\n]| y luego | luego | y después | después ", RegexOption.IGNORE_CASE))
        .mapNotNull { parte -> buscarTipo(parte)?.let { conKilometros(it, buscarMinutos(parte), parte) } }
