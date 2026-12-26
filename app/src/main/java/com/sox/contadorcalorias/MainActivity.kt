package com.sox.contadorcalorias

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

val colores = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFC8E6C9), // opcion elegida
    onSecondaryContainer = Color(0xFF1B5E20),
    background = Color(0xFFF6F8F4),
    surface = Color(0xFFF6F8F4),
    surfaceContainerHighest = Color.White, // fondo de las tarjetas
    onSurface = Color(0xFF1B1F1B),
    onSurfaceVariant = Color(0xFF4A524A),
    outline = Color(0xFF7A857A)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = colores) {
                App()
            }
        }
    }
}

// lo que se escribe en la pantalla de revisar, va como texto para poder editarlo
data class Fila(
    val nombre: String = "",
    val gramos: String = "100",
    val calorias: String = "",
    val proteinas: String = "0",
    val carbos: String = "0",
    val grasas: String = "0"
)

fun aNumero(texto: String): Double? {
    val numero = texto.trim().replace(",", ".").toDoubleOrNull() ?: return null
    return if (numero >= 0) numero else null
}

fun aTexto(numero: Double): String {
    val redondeado = (numero * 10).roundToInt() / 10.0
    return if (redondeado % 1.0 == 0.0) redondeado.toInt().toString() else redondeado.toString()
}

// devuelve null si falta algo o hay un numero malo
fun aComida(fila: Fila, fecha: String): Comida? {
    if (fila.nombre.isBlank()) return null
    return Comida(
        fecha = fecha,
        nombre = fila.nombre.trim(),
        gramos = aNumero(fila.gramos) ?: return null,
        calorias100 = aNumero(fila.calorias) ?: return null,
        proteinas100 = aNumero(fila.proteinas) ?: return null,
        carbos100 = aNumero(fila.carbos) ?: return null,
        grasas100 = aNumero(fila.grasas) ?: return null
    )
}

// achica la foto y la pasa a base64
fun prepararFoto(context: Context, uri: Uri): String {
    val origen = ImageDecoder.createSource(context.contentResolver, uri)
    val foto = ImageDecoder.decodeBitmap(origen) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val mayor = max(info.size.width, info.size.height)
        if (mayor > 1024) {
            val escala = 1024.0 / mayor
            decoder.setTargetSize(
                max(1, (info.size.width * escala).toInt()),
                max(1, (info.size.height * escala).toInt())
            )
        }
    }
    val salida = ByteArrayOutputStream()
    foto.compress(Bitmap.CompressFormat.JPEG, 85, salida)
    return Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
}

@Composable
fun App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val base = remember { BaseDatos(context.applicationContext) }
    val ajustes = remember { context.getSharedPreferences("ajustes", Context.MODE_PRIVATE) }

    // la primera vez parte preguntando los datos
    var pantalla by remember {
        mutableStateOf(if (ajustes.getBoolean("perfilVisto", false)) "inicio" else "perfil")
    }
    var perfil by remember { mutableStateOf<Perfil?>(null) }
    var fecha by remember { mutableStateOf(LocalDate.now()) }
    var comidas by remember { mutableStateOf(base.listarPorFecha(fecha.toString())) }
    var filas by remember { mutableStateOf(listOf<Fila>()) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun cambiarFecha(nueva: LocalDate) {
        fecha = nueva
        comidas = base.listarPorFecha(nueva.toString())
    }

    fun analizar(uri: Uri) {
        val key = ajustes.getString("apiKey", "") ?: ""
        val modelo = ajustes.getString("modelo", MODELO_INICIAL) ?: MODELO_INICIAL
        cargando = true
        error = ""
        scope.launch {
            try {
                val lista = withContext(Dispatchers.IO) {
                    analizarFoto(prepararFoto(context, uri), key, modelo)
                }
                if (lista.isEmpty()) {
                    error = "No encontré comida en la foto"
                } else {
                    filas = lista.map {
                        Fila(
                            it.nombre, aTexto(it.gramos), aTexto(it.calorias100),
                            aTexto(it.proteinas100), aTexto(it.carbos100), aTexto(it.grasas100)
                        )
                    }
                    pantalla = "revisar"
                }
            } catch (e: IOException) {
                error = "No se pudo conectar o abrir la foto. Revisa tu internet."
            } catch (e: org.json.JSONException) {
                error = "Gemini respondió algo raro, intenta de nuevo"
            } catch (e: Exception) {
                error = e.message ?: "Algo falló"
            }
            cargando = false
        }
    }

    val archivoFoto = remember { File(context.cacheDir, "foto.jpg") }
    val uriFoto = remember {
        FileProvider.getUriForFile(context, context.packageName + ".fotos", archivoFoto)
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { listo ->
        if (listo) analizar(uriFoto)
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) analizar(uri)
    }

    fun conKey(accion: () -> Unit) {
        error = ""
        if (ajustes.getString("apiKey", "").isNullOrBlank()) {
            pantalla = "ajustes"
        } else {
            try {
                accion()
            } catch (e: android.content.ActivityNotFoundException) {
                error = "No encontré una app para abrir la cámara o la galería"
            }
        }
    }

    fun salirPerfil() {
        ajustes.edit().putBoolean("perfilVisto", true).apply()
        perfil = null
        pantalla = "inicio"
    }

    BackHandler(enabled = pantalla != "inicio") {
        when (pantalla) {
            "plan" -> pantalla = "perfil"
            "perfil" -> salirPerfil()
            else -> pantalla = "inicio"
        }
    }

    Scaffold { espacio ->
        Column(
            modifier = Modifier
                .padding(espacio)
                .imePadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (pantalla) {
                "perfil" -> PantallaPerfil(
                    ajustes = ajustes,
                    borrador = perfil,
                    alCalcular = {
                        perfil = it
                        pantalla = "plan"
                    },
                    alVolver = { salirPerfil() }
                )

                "plan" -> perfil?.let { p ->
                    PantallaPlan(
                        perfil = p,
                        alUsar = {
                            guardarPerfil(ajustes, p, it)
                            salirPerfil()
                        },
                        alVolver = { pantalla = "perfil" }
                    )
                }

                "ajustes" -> PantallaAjustes(
                    keyActual = ajustes.getString("apiKey", "") ?: "",
                    modeloActual = ajustes.getString("modelo", MODELO_INICIAL) ?: MODELO_INICIAL,
                    metaActual = ajustes.getString("meta", "") ?: "",
                    alGuardar = { key, modelo, meta ->
                        // si cambia la meta a mano, los macros del plan ya no calzan
                        if (meta.trim() != (ajustes.getString("meta", "") ?: "")) {
                            ajustes.edit()
                                .remove("metaProteinas").remove("metaCarbos").remove("metaGrasas")
                                .apply()
                        }
                        ajustes.edit()
                            .putString("apiKey", key.trim())
                            .putString("modelo", modelo.trim().ifEmpty { MODELO_INICIAL })
                            .putString("meta", meta.trim())
                            .apply()
                        pantalla = "inicio"
                    },
                    alVolver = { pantalla = "inicio" }
                )

                "revisar" -> PantallaRevisar(
                    filas = filas,
                    alCambiar = { filas = it },
                    alGuardar = {
                        filas.mapNotNull { aComida(it, fecha.toString()) }.forEach { base.guardar(it) }
                        cambiarFecha(fecha)
                        pantalla = "inicio"
                    },
                    alVolver = { pantalla = "inicio" }
                )

                else -> PantallaInicio(
                    fecha = fecha,
                    comidas = comidas,
                    meta = aNumero(ajustes.getString("meta", "") ?: "") ?: 0.0,
                    metaProteinas = ajustes.getInt("metaProteinas", 0),
                    metaCarbos = ajustes.getInt("metaCarbos", 0),
                    metaGrasas = ajustes.getInt("metaGrasas", 0),
                    objetivo = ajustes.getString("objetivo", "") ?: "",
                    cargando = cargando,
                    error = error,
                    alCambiarFecha = { cambiarFecha(it) },
                    alCamara = { conKey { camara.launch(uriFoto) } },
                    alGaleria = { conKey { galeria.launch("image/*") } },
                    alManual = {
                        error = ""
                        filas = listOf(Fila())
                        pantalla = "revisar"
                    },
                    alEliminar = {
                        base.eliminar(it.id)
                        cambiarFecha(fecha)
                    },
                    alPerfil = { pantalla = "perfil" },
                    alAjustes = { pantalla = "ajustes" }
                )
            }
        }
    }
}

@Composable
fun PantallaInicio(
    fecha: LocalDate,
    comidas: List<Comida>,
    meta: Double,
    metaProteinas: Int,
    metaCarbos: Int,
    metaGrasas: Int,
    objetivo: String,
    cargando: Boolean,
    error: String,
    alCambiarFecha: (LocalDate) -> Unit,
    alCamara: () -> Unit,
    alGaleria: () -> Unit,
    alManual: () -> Unit,
    alEliminar: (Comida) -> Unit,
    alPerfil: () -> Unit,
    alAjustes: () -> Unit
) {
    val hoy = LocalDate.now()
    val textoFecha = if (fecha == hoy) "Hoy" else fecha.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = { alCambiarFecha(fecha.minusDays(1)) }, enabled = !cargando) { Text("Anterior") }
        Text(textoFecha, style = MaterialTheme.typography.titleLarge)
        TextButton(
            onClick = { alCambiarFecha(fecha.plusDays(1)) },
            enabled = !cargando && fecha.isBefore(hoy)
        ) { Text("Siguiente") }
    }

    val total = comidas.sumOf { it.calorias() }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (objetivo.isNotEmpty()) {
                Text("Objetivo: $objetivo")
            }
            Text("${total.roundToInt()} kcal", style = MaterialTheme.typography.displayMedium)
            if (meta > 0) {
                LinearProgressIndicator(
                    progress = { (total / meta).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    trackColor = Color(0x55FFFFFF)
                )
                val quedan = (meta - total).roundToInt()
                Text(
                    "Meta del día: ${aTexto(meta)} kcal" +
                        if (quedan >= 0) "  ·  Te quedan $quedan" else "  ·  Te pasaste por ${-quedan}"
                )
            }
            Row {
                Macro("Proteínas", comidas.sumOf { it.proteinas() }, metaProteinas, Modifier.weight(1f))
                Macro("Carbos", comidas.sumOf { it.carbos() }, metaCarbos, Modifier.weight(1f))
                Macro("Grasas", comidas.sumOf { it.grasas() }, metaGrasas, Modifier.weight(1f))
            }
        }
    }

    if (cargando) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text("Analizando la foto...")
        }
    } else {
        Button(onClick = alCamara, modifier = Modifier.fillMaxWidth()) { Text("Sacar foto") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = alGaleria, modifier = Modifier.weight(1f)) { Text("Galería") }
            OutlinedButton(onClick = alManual, modifier = Modifier.weight(1f)) { Text("A mano") }
        }
    }

    if (error.isNotEmpty()) {
        Text(error, color = MaterialTheme.colorScheme.error)
    }

    if (comidas.isEmpty()) {
        Text("Todavía no hay comidas este día")
    }
    for (comida in comidas) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(comida.nombre, style = MaterialTheme.typography.titleMedium)
                    Text("${aTexto(comida.gramos)} g  ·  ${comida.calorias().roundToInt()} kcal")
                }
                TextButton(onClick = { alEliminar(comida) }) { Text("Borrar") }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = alPerfil, enabled = !cargando) { Text("Mi perfil") }
        TextButton(onClick = alAjustes, enabled = !cargando) { Text("Ajustes") }
    }
}

@Composable
fun Macro(titulo: String, gramos: Double, meta: Int, modifier: Modifier) {
    Column(modifier = modifier) {
        Text("${gramos.roundToInt()} g", style = MaterialTheme.typography.titleLarge)
        Text(
            if (meta > 0) "$titulo\nde $meta g" else titulo,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun PantallaRevisar(
    filas: List<Fila>,
    alCambiar: (List<Fila>) -> Unit,
    alGuardar: () -> Unit,
    alVolver: () -> Unit
) {
    val comidas = filas.map { aComida(it, "") }

    Text("Revisa antes de guardar", style = MaterialTheme.typography.titleLarge)
    Text("Los gramos son una estimación. Corrígelos y las calorías se recalculan solas.")

    filas.forEachIndexed { i, fila ->
        fun cambiar(nueva: Fila) {
            alCambiar(filas.mapIndexed { j, f -> if (j == i) nueva else f })
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fila.nombre,
                    onValueChange = { cambiar(fila.copy(nombre = it)) },
                    label = { Text("Alimento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero("Gramos", fila.gramos, Modifier.weight(1f)) { cambiar(fila.copy(gramos = it)) }
                    CampoNumero("kcal x 100 g", fila.calorias, Modifier.weight(1f)) { cambiar(fila.copy(calorias = it)) }
                }
                Text("Por cada 100 g:", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero("Prot.", fila.proteinas, Modifier.weight(1f)) { cambiar(fila.copy(proteinas = it)) }
                    CampoNumero("Carbos", fila.carbos, Modifier.weight(1f)) { cambiar(fila.copy(carbos = it)) }
                    CampoNumero("Grasas", fila.grasas, Modifier.weight(1f)) { cambiar(fila.copy(grasas = it)) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val comida = comidas[i]
                    Text(
                        if (comida == null) "Falta un dato" else "${comida.calorias().roundToInt()} kcal",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = { alCambiar(filas.filterIndexed { j, _ -> j != i }) }) {
                        Text("Quitar")
                    }
                }
            }
        }
    }

    OutlinedButton(onClick = { alCambiar(filas + Fila()) }, modifier = Modifier.fillMaxWidth()) {
        Text("Agregar otro alimento")
    }
    Text(
        "Total: ${comidas.filterNotNull().sumOf { it.calorias() }.roundToInt()} kcal",
        style = MaterialTheme.typography.titleLarge
    )
    Button(
        onClick = alGuardar,
        enabled = filas.isNotEmpty() && comidas.all { it != null },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Guardar") }
    TextButton(onClick = alVolver) { Text("Cancelar") }
}

@Composable
fun CampoNumero(titulo: String, valor: String, modifier: Modifier, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(titulo) },
        singleLine = true,
        isError = aNumero(valor) == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
fun PantallaAjustes(
    keyActual: String,
    modeloActual: String,
    metaActual: String,
    alGuardar: (String, String, String) -> Unit,
    alVolver: () -> Unit
) {
    var key by remember { mutableStateOf(keyActual) }
    var modelo by remember { mutableStateOf(modeloActual) }
    var meta by remember { mutableStateOf(metaActual) }

    Text("Ajustes", style = MaterialTheme.typography.titleLarge)
    Text("Crea tu API key gratis en aistudio.google.com y pégala aquí. Queda guardada solo en este celular.")
    OutlinedTextField(
        value = key,
        onValueChange = { key = it },
        label = { Text("API key de Gemini") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = modelo,
        onValueChange = { modelo = it },
        label = { Text("Modelo") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = meta,
        onValueChange = { meta = it },
        label = { Text("Meta diaria en kcal (opcional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = { alGuardar(key, modelo, meta) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar") }
    TextButton(onClick = alVolver) { Text("Volver") }
}
