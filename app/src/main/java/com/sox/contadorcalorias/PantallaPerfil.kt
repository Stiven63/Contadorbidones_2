package com.sox.contadorcalorias

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

// null si todavia no llena el perfil
fun leerPerfil(ajustes: SharedPreferences): Perfil? {
    fun texto(campo: String) = ajustes.getString(campo, "") ?: ""
    return Perfil(
        sexo = texto("sexo").ifEmpty { return null },
        edad = texto("edad").toIntOrNull() ?: return null,
        estatura = aNumero(texto("estatura")) ?: return null,
        peso = aNumero(texto("peso")) ?: return null,
        entreno = texto("entreno"),
        objetivo = texto("objetivo"),
        cintura = aNumero(texto("cintura")),
        cuello = aNumero(texto("cuello")),
        cadera = aNumero(texto("cadera")),
        pesoMeta = aNumero(texto("pesoMeta"))
    )
}

// el peso meta queda fijo al guardar, y el plan se calcula siempre a partir de el
fun guardarPerfil(ajustes: SharedPreferences, p: Perfil) {
    ajustes.edit()
        .putString("sexo", p.sexo)
        .putString("edad", p.edad.toString())
        .putString("estatura", aTexto(p.estatura))
        .putString("peso", aTexto(p.peso))
        .putString("entreno", p.entreno)
        .putString("objetivo", p.objetivo)
        .putString("cintura", p.cintura?.let { aTexto(it) } ?: "")
        .putString("cuello", p.cuello?.let { aTexto(it) } ?: "")
        .putString("cadera", p.cadera?.let { aTexto(it) } ?: "")
        .putString("pesoMeta", calcularPlan(p).pesoMeta.toString())
        .putBoolean("perfilVisto", true)
        .apply()
}

@Composable
fun PantallaPerfil(
    ajustes: SharedPreferences,
    borrador: Perfil?,
    alCalcular: (Perfil) -> Unit,
    alVolver: () -> Unit
) {
    fun guardado(campo: String) = ajustes.getString(campo, "") ?: ""

    var sexo by remember { mutableStateOf(borrador?.sexo ?: guardado("sexo")) }
    var edad by remember { mutableStateOf(borrador?.edad?.toString() ?: guardado("edad")) }
    var estatura by remember { mutableStateOf(borrador?.let { aTexto(it.estatura) } ?: guardado("estatura")) }
    var peso by remember { mutableStateOf(borrador?.let { aTexto(it.peso) } ?: guardado("peso")) }
    var entreno by remember { mutableStateOf(borrador?.entreno ?: guardado("entreno")) }
    var objetivo by remember { mutableStateOf(borrador?.objetivo ?: guardado("objetivo")) }
    var cintura by remember { mutableStateOf(borrador?.cintura?.let { aTexto(it) } ?: guardado("cintura")) }
    var cuello by remember { mutableStateOf(borrador?.cuello?.let { aTexto(it) } ?: guardado("cuello")) }
    var cadera by remember { mutableStateOf(borrador?.cadera?.let { aTexto(it) } ?: guardado("cadera")) }
    var error by remember { mutableStateOf("") }

    fun calcular() {
        val e = edad.trim().toIntOrNull()
        val alto = aNumero(estatura)
        val kilos = aNumero(peso)
        val p = if (e != null && alto != null && kilos != null) {
            Perfil(
                sexo, e, alto, kilos, entreno, objetivo,
                aNumero(cintura), aNumero(cuello), if (sexo == "Mujer") aNumero(cadera) else null
            )
        } else null
        val puseMedidas = cintura.isNotBlank() || cuello.isNotBlank() || (sexo == "Mujer" && cadera.isNotBlank())

        error = when {
            sexo.isEmpty() || entreno.isEmpty() || objetivo.isEmpty() -> "Te falta elegir una opción"
            p == null -> "Revisa tu edad, estatura y peso"
            p.edad < 18 -> "Este cálculo es solo para mayores de 18. Si eres menor, míralo con un nutricionista."
            p.edad > 90 -> "Revisa tu edad"
            p.estatura !in 120.0..230.0 -> "La estatura va en centímetros, por ejemplo 175"
            p.peso !in 30.0..300.0 -> "Revisa tu peso, va en kilos"
            puseMedidas && calcularGrasa(p) == null -> "Revisa las medidas en cm, o déjalas todas vacías"
            else -> ""
        }
        if (error.isEmpty() && p != null) alCalcular(p)
    }

    Opciones("Sexo", listOf("Hombre", "Mujer"), sexo) { sexo = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CampoDato("Edad", edad, Modifier.weight(1f)) { edad = it }
        CampoDato("Estatura cm", estatura, Modifier.weight(1.2f)) { estatura = it }
        CampoDato("Peso kg", peso, Modifier.weight(1f)) { peso = it }
    }
    Opciones("¿Cuánto entrenas a la semana?", ENTRENOS, entreno) { entreno = it }
    Opciones("¿Cuál es tu objetivo?", OBJETIVOS, objetivo) { objetivo = it }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Medidas (opcional)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Con esto tu grasa corporal y tu peso ideal salen más exactos. " +
                    "Mide con huincha, sin apretar: cintura a la altura del ombligo y cuello bajo la nuez.",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoDato("Cintura", cintura, Modifier.weight(1f)) { cintura = it }
                CampoDato("Cuello", cuello, Modifier.weight(1f)) { cuello = it }
                if (sexo == "Mujer") {
                    CampoDato("Cadera", cadera, Modifier.weight(1f)) { cadera = it }
                }
            }
        }
    }

    if (error.isNotEmpty()) {
        Text(error, color = MaterialTheme.colorScheme.error)
    }
    Button(onClick = { calcular() }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Calcular mi plan") }
    TextButton(onClick = alVolver) { Text("Ahora no") }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Opciones(titulo: String, lista: List<String>, elegido: String, alElegir: (String) -> Unit) {
    Column {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (opcion in lista) {
                FilterChip(
                    selected = opcion == elegido,
                    onClick = { alElegir(opcion) },
                    label = { Text(opcion) },
                    shape = CircleShape
                )
            }
        }
    }
}

@Composable
fun CampoDato(titulo: String, valor: String, modifier: Modifier, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(titulo, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
