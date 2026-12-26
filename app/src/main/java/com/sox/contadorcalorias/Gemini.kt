package com.sox.contadorcalorias

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

const val MODELO_INICIAL = "gemini-3.5-flash-lite"

const val REGLAS_COMIDA = """La persona vive en Chile. Los nombres van en español de Chile y cortos.
Calorias, proteinas, carbohidratos y grasas van por cada 100 gramos del alimento ya preparado."""

const val INSTRUCCION_FOTO = """Analiza la foto de comida.
Separa el plato en alimentos y estima los gramos de cada uno segun lo que se ve.
Si se nota aceite, mayonesa u otra salsa, ponla como un alimento aparte.
Si no hay comida en la foto, devuelve la lista vacia.
$REGLAS_COMIDA"""

const val INSTRUCCION_TEXTO = """La persona escribio lo que comio. Separa en alimentos y estima los gramos de cada uno.
Si no dice cantidad usa una porcion normal. Si el texto no habla de comida, devuelve la lista vacia.
$REGLAS_COMIDA"""

class Idea(val comida: Comida, val preparacion: String)

private fun tipo(nombre: String) = JSONObject().put("type", nombre)

private fun esquemaLista(textos: List<String>, numeros: List<String>): JSONObject {
    val campos = JSONObject()
    for (t in textos) campos.put(t, tipo("STRING"))
    for (n in numeros) campos.put(n, tipo("NUMBER"))
    val objeto = tipo("OBJECT").put("properties", campos).put("required", JSONArray(textos + numeros))
    return tipo("ARRAY").put("items", objeto)
}

private val NUMEROS_COMIDA = listOf("gramos", "calorias100", "proteinas100", "carbos100", "grasas100")

// arma el json que se le manda a gemini, la foto es opcional
fun armarPeticion(instruccion: String, esquema: JSONObject, fotoBase64: String? = null): String {
    val partes = JSONArray()
    if (fotoBase64 != null) {
        val foto = JSONObject().put("mimeType", "image/jpeg").put("data", fotoBase64)
        partes.put(JSONObject().put("inlineData", foto))
    }
    partes.put(JSONObject().put("text", instruccion))
    return JSONObject()
        .put("contents", JSONArray().put(JSONObject().put("parts", partes)))
        .put(
            "generationConfig",
            JSONObject().put("responseMimeType", "application/json").put("responseSchema", esquema)
        )
        .toString()
}

// saca la lista que viene dentro de la respuesta de gemini
fun leerLista(respuesta: String): JSONArray {
    val candidatos = JSONObject(respuesta).optJSONArray("candidates")
    val partes = candidatos?.optJSONObject(0)
        ?.optJSONObject("content")
        ?.optJSONArray("parts")
        ?: throw Exception("Gemini no devolvió resultado, intenta de nuevo")

    var texto = ""
    for (i in 0 until partes.length()) {
        val parte = partes.getJSONObject(i)
        if (!parte.optBoolean("thought")) texto += parte.optString("text")
    }
    return JSONArray(texto)
}

private fun aComida(a: JSONObject) = Comida(
    nombre = a.getString("nombre"),
    gramos = a.getDouble("gramos"),
    calorias100 = a.getDouble("calorias100"),
    proteinas100 = a.getDouble("proteinas100"),
    carbos100 = a.getDouble("carbos100"),
    grasas100 = a.getDouble("grasas100")
)

fun leerComidas(respuesta: String): List<Comida> {
    val lista = leerLista(respuesta)
    return (0 until lista.length()).map { aComida(lista.getJSONObject(it)) }
}

fun mensajeError(codigo: Int, detalle: String): String {
    if (codigo == 429) return "Llegaste al límite gratis de Gemini. Espera un poco o prueba mañana."
    if (codigo == 401 || codigo == 403 || detalle.contains("API key", ignoreCase = true)) {
        return "Gemini rechazó la API key. Revísala en Ajustes."
    }
    if (codigo == 404) return "Ese modelo ya no existe. Cámbialo en Ajustes."
    if (codigo >= 500) return "Gemini está con problemas. Intenta de nuevo en un rato."
    return "Error $codigo de Gemini"
}

// se llama desde un hilo aparte porque usa internet
class Gemini(private val apiKey: String, private val modelo: String) {

    private fun enviar(cuerpo: String): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelo:generateContent")
        val conexion = url.openConnection() as HttpURLConnection
        try {
            conexion.requestMethod = "POST"
            conexion.connectTimeout = 15000
            conexion.readTimeout = 60000
            conexion.doOutput = true
            conexion.setRequestProperty("Content-Type", "application/json")
            conexion.setRequestProperty("x-goog-api-key", apiKey)
            conexion.outputStream.use { it.write(cuerpo.toByteArray()) }

            val codigo = conexion.responseCode
            if (codigo != 200) {
                val detalle = conexion.errorStream?.bufferedReader()?.readText() ?: ""
                throw Exception(mensajeError(codigo, detalle))
            }
            return conexion.inputStream.bufferedReader().readText()
        } finally {
            conexion.disconnect()
        }
    }

    fun comidaDeFoto(fotoBase64: String): List<Comida> =
        leerComidas(enviar(armarPeticion(INSTRUCCION_FOTO, esquemaLista(listOf("nombre"), NUMEROS_COMIDA), fotoBase64)))

    fun comidaDeTexto(texto: String): List<Comida> =
        leerComidas(
            enviar(armarPeticion("$INSTRUCCION_TEXTO\nTexto: $texto", esquemaLista(listOf("nombre"), NUMEROS_COMIDA)))
        )

    // ideas para la proxima comida segun lo que le queda del dia
    fun ideas(momento: String, calorias: Int, proteinas: Int, gusto: String): List<Idea> {
        val pedido = "Da 3 ideas distintas para: $momento. Que sean faciles, baratas y con cosas de un supermercado chileno. " +
            "Cada una de unas $calorias kcal en total y cerca de $proteinas g de proteina. " +
            (if (gusto.isBlank()) "" else "Ten en cuenta: $gusto. ") +
            "En preparacion explica en una o dos frases que lleva, con cantidades. gramos es el peso del plato completo.\n" +
            REGLAS_COMIDA
        val lista = leerLista(
            enviar(armarPeticion(pedido, esquemaLista(listOf("nombre", "preparacion"), NUMEROS_COMIDA)))
        )
        return (0 until lista.length()).map {
            val a = lista.getJSONObject(it)
            Idea(aComida(a), a.getString("preparacion"))
        }
    }

    // para ejercicios que no estan en la lista de la app
    fun ejercicios(texto: String, fecha: String, peso: Double): List<Ejercicio> {
        val pedido = "La persona escribio que ejercicio hizo. Separa cada actividad con su nombre corto en español de Chile, " +
            "los minutos (30 si no dice) y su MET segun el Compendium of Physical Activities. " +
            "Si no habla de ejercicio, devuelve la lista vacia.\nTexto: $texto"
        val lista = leerLista(enviar(armarPeticion(pedido, esquemaLista(listOf("nombre"), listOf("minutos", "met")))))
        return (0 until lista.length()).map {
            val a = lista.getJSONObject(it)
            val minutos = a.getDouble("minutos").toInt().coerceIn(1, 600)
            val met = a.getDouble("met").coerceIn(1.0, 18.0)
            Ejercicio(
                fecha = fecha, nombre = a.getString("nombre"), minutos = minutos,
                calorias = caloriasEjercicio(met, peso, minutos), met = met
            )
        }
    }
}
