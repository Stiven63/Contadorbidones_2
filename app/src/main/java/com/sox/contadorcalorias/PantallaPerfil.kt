package com.sox.contadorcalorias

import android.content.SharedPreferences
import androidx.annotation.DrawableRes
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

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
        cadera = aNumero(texto("cadera"))
    )
}

fun guardarPerfil(ajustes: SharedPreferences, p: Perfil, plan: Plan) {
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
        .putString("meta", plan.calorias.toString())
        .putInt("metaProteinas", plan.proteinas)
        .putInt("metaCarbos", plan.carbos)
        .putInt("metaGrasas", plan.grasas)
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
                "Sirven para estimar tu grasa corporal y tu peso en definición. " +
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

@Composable
fun PantallaPlan(perfil: Perfil, guardado: Boolean, alUsar: (Plan) -> Unit, alCambiar: () -> Unit) {
    val plan = calcularPlan(perfil)

    Tarjeta(fondo = Pulpa) {
        Text("${plan.calorias} kcal", style = MaterialTheme.typography.displayMedium, color = Bosque)
        Text("al día. Para mantener tu peso serían unas ${plan.mantencion} kcal.")
    }
    Tarjeta {
        Text("Tus macros", style = MaterialTheme.typography.titleLarge)
        DatoIcono(R.drawable.ic_proteina, Fuego, "Proteínas", "${plan.proteinas} g")
        DatoIcono(R.drawable.ic_carbo, Sol, "Carbos", "${plan.carbos} g")
        DatoIcono(R.drawable.ic_grasa, Cascara, "Grasas", "${plan.grasas} g")
    }

    if (plan.aviso.isNotEmpty()) {
        Text(plan.aviso, color = MaterialTheme.colorScheme.error)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tu peso", style = MaterialTheme.typography.titleLarge)
            Dato("Ahora", "${aTexto(perfil.peso)} kg")
            Dato("Saludable para tu estatura", "${plan.pesoMin.roundToInt()} a ${plan.pesoMax.roundToInt()} kg")
            if (plan.grasaCorporal != null && plan.pesoDefinicion != null) {
                Dato("Grasa corporal estimada", "${plan.grasaCorporal.roundToInt()} %")
                Dato("Recomendado en definición", "${plan.pesoDefinicion.roundToInt()} kg")
                if (perfil.peso <= plan.pesoDefinicion + 0.5) {
                    Text("Ya estás en un peso de definición, no necesitas bajar más.")
                }
            } else {
                Text("Agrega cintura y cuello para calcular tu peso recomendado en definición.")
            }
        }
    }

    Text(
        "Son estimaciones para adultos sanos. El rango por estatura no distingue músculo de grasa. " +
            "Si estás embarazada o tienes alguna enfermedad, míralo con un nutricionista.",
        style = MaterialTheme.typography.bodySmall
    )
    if (!guardado) {
        Button(onClick = { alUsar(plan) }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text("Usar este plan")
        }
    }
    OutlinedButton(onClick = alCambiar, modifier = Modifier.fillMaxWidth().height(54.dp)) {
        Text("Cambiar mis datos")
    }
}

@Composable
fun DatoIcono(@DrawableRes icono: Int, color: Color, titulo: String, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Redondo(icono, color.copy(alpha = 0.22f), Tinta)
        Text(titulo, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun Dato(titulo: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(titulo, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium)
    }
}
