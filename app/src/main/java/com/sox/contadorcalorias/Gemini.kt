package com.sox.contadorcalorias

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

const val MODELO_INICIAL = "gemini-3.5-flash-lite"

const val INSTRUCCION = """Analiza la foto de comida. La persona vive en Chile.
Separa el plato en alimentos y estima los gramos de cada uno segun lo que se ve.
Los nombres van en español de Chile y cortos.
Calorias, proteinas, carbohidratos y grasas van por cada 100 gramos del alimento ya preparado.
Si se nota aceite, mayonesa u otra salsa, ponla como un alimento aparte.
Si no hay comida en la foto, devuelve la lista vacia."""

// arma el json que se le manda a gemini
fun armarPeticion(fotoBase64: String): String {
    val campos = JSONObject()
    campos.put("nombre", JSONObject().put("type", "STRING"))
    val numeros = listOf("gramos", "calorias100", "proteinas100", "carbos100", "grasas100")
    for (n in numeros) {
        campos.put(n, JSONObject().put("type", "NUMBER"))
    }

    val alimento = JSONObject()
        .put("type", "OBJECT")
        .put("properties", campos)
        .put("required", JSONArray(listOf("nombre") + numeros))
    val esquema = JSONObject().put("type", "ARRAY").put("items", alimento)

    val foto = JSONObject().put("mimeType", "image/jpeg").put("data", fotoBase64)
    val partes = JSONArray()
        .put(JSONObject().put("inlineData", foto))
        .put(JSONObject().put("text", INSTRUCCION))

    return JSONObject()
        .put("contents", JSONArray().put(JSONObject().put("parts", partes)))
        .put(
            "generationConfig",
            JSONObject()
                .put("responseMimeType", "application/json")
                .put("responseSchema", esquema)
        )
        .toString()
}

// saca los alimentos de la respuesta de gemini
fun leerRespuesta(respuesta: String): List<Comida> {
    val candidatos = JSONObject(respuesta).optJSONArray("candidates")
    val partes = candidatos?.optJSONObject(0)
        ?.optJSONObject("content")
        ?.optJSONArray("parts")
        ?: throw Exception("Gemini no devolvió resultado, prueba con otra foto")

    var texto = ""
    for (i in 0 until partes.length()) {
        val parte = partes.getJSONObject(i)
        if (!parte.optBoolean("thought")) {
            texto += parte.optString("text")
        }
    }

    val lista = mutableListOf<Comida>()
    val alimentos = JSONArray(texto)
    for (i in 0 until alimentos.length()) {
        val a = alimentos.getJSONObject(i)
        lista.add(
            Comida(
                nombre = a.getString("nombre"),
                gramos = a.getDouble("gramos"),
                calorias100 = a.getDouble("calorias100"),
                proteinas100 = a.getDouble("proteinas100"),
                carbos100 = a.getDouble("carbos100"),
                grasas100 = a.getDouble("grasas100")
            )
        )
    }
    return lista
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
fun analizarFoto(fotoBase64: String, apiKey: String, modelo: String): List<Comida> {
    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelo:generateContent")
    val conexion = url.openConnection() as HttpURLConnection
    try {
        conexion.requestMethod = "POST"
        conexion.connectTimeout = 15000
        conexion.readTimeout = 60000
        conexion.doOutput = true
        conexion.setRequestProperty("Content-Type", "application/json")
        conexion.setRequestProperty("x-goog-api-key", apiKey)
        conexion.outputStream.use { it.write(armarPeticion(fotoBase64).toByteArray()) }

        val codigo = conexion.responseCode
        if (codigo != 200) {
            val detalle = conexion.errorStream?.bufferedReader()?.readText() ?: ""
            throw Exception(mensajeError(codigo, detalle))
        }
        return leerRespuesta(conexion.inputStream.bufferedReader().readText())
    } finally {
        conexion.disconnect()
    }
}
