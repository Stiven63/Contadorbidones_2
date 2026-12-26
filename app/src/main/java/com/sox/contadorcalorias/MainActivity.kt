package com.sox.contadorcalorias

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // iconos claros arriba, porque la cabecera es oscura
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TemaPalta {
                Box {
                    App()
                    // franja fija para que siempre se lea la hora del celular
                    Box(
                        Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Bosque)
                    )
                }
            }
        }
    }
}

// lo que se escribe en la pantalla de revisar, va como texto para poder editarlo
data class FilaEditable(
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
fun aComida(fila: FilaEditable, fecha: String): Comida? {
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
        mutableStateOf(if (ajustes.getBoolean("perfilVisto", false)) "inicio" else "datos")
    }
    var perfil by remember { mutableStateOf<Perfil?>(null) }
    var fecha by remember { mutableStateOf(LocalDate.now()) }
    var comidas by remember { mutableStateOf(base.listarPorFecha(fecha.toString())) }
    var ejercicios by remember { mutableStateOf(base.listarEjercicios(fecha.toString(), fecha.toString())) }
    var tipo by remember { mutableStateOf(TIPOS[0]) }
    var minutos by remember { mutableStateOf(30) }
    var filas by remember { mutableStateOf(listOf<FilaEditable>()) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun cambiarFecha(nueva: LocalDate) {
        fecha = nueva
        comidas = base.listarPorFecha(nueva.toString())
        ejercicios = base.listarEjercicios(nueva.toString(), nueva.toString())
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
                        FilaEditable(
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
            "plan" -> pantalla = "datos"
            "datos" -> salirPerfil()
            "ejercicio" -> pantalla = "quemar"
            else -> pantalla = "inicio"
        }
    }

    val perfilGuardado = leerPerfil(ajustes)
    val meta = aNumero(ajustes.getString("meta", "") ?: "") ?: 0.0

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (pantalla in listOf("inicio", "quemar", "semana", "perfil")) {
                BarraAbajo(
                    pantalla = pantalla,
                    camaraActiva = !cargando,
                    alCambiar = { pantalla = it },
                    alCamara = {
                        pantalla = "inicio"
                        conKey { camara.launch(uriFoto) }
                    }
                )
            }
        }
    ) { espacio ->
        // con key cada pantalla parte desde arriba
        key(pantalla) {
            Column(
                modifier = Modifier
                    .padding(espacio)
                    .consumeWindowInsets(espacio)
                    .navigationBarsPadding()
                    .imePadding()
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                when (pantalla) {
                    "datos" -> {
                        Cabecera(
                            "Cuéntame de ti",
                            "Con esto calculo tus calorías, tus macros y tu peso recomendado. Queda solo en tu celular."
                        )
                        Cuerpo {
                            PantallaPerfil(
                                ajustes = ajustes,
                                borrador = perfil,
                                alCalcular = {
                                    perfil = it
                                    pantalla = "plan"
                                },
                                alVolver = { salirPerfil() }
                            )
                        }
                    }

                    "plan" -> perfil?.let { p ->
                        Cabecera("Tu plan", "${p.objetivo}, entrenando: ${p.entreno.lowercase()}", { pantalla = "datos" })
                        Cuerpo {
                            PantallaPlan(
                                perfil = p,
                                guardado = false,
                                alUsar = {
                                    guardarPerfil(ajustes, p, it)
                                    salirPerfil()
                                },
                                alCambiar = { pantalla = "datos" }
                            )
                        }
                    }

                    "perfil" -> {
                        Cabecera(
                            "Tu perfil",
                            if (perfilGuardado == null) "Todavía no me cuentas de ti"
                            else "${perfilGuardado.objetivo}, entrenando: ${perfilGuardado.entreno.lowercase()}"
                        )
                        Cuerpo {
                            if (perfilGuardado == null) {
                                Tarjeta(fondo = Pulpa) {
                                    Text("Arma tu plan", style = MaterialTheme.typography.titleLarge)
                                    Text("Calorías, macros y peso recomendado según tu objetivo.")
                                    Button(onClick = { pantalla = "datos" }) { Text("Llenar mi perfil") }
                                }
                            } else {
                                PantallaPlan(perfilGuardado, true, {}, { pantalla = "datos" })
                            }
                            BotonIcono("Ajustes", R.drawable.ic_ajustes, Modifier.fillMaxWidth().height(54.dp)) {
                                pantalla = "ajustes"
                            }
                        }
                    }

                    "quemar" -> PantallaQuemar(
                        fecha = fecha,
                        ejercicios = ejercicios,
                        perfil = perfilGuardado,
                        alElegir = { t, m ->
                            tipo = t
                            minutos = m
                            pantalla = "ejercicio"
                        },
                        alEliminar = {
                            base.eliminarEjercicio(it.id)
                            cambiarFecha(fecha)
                        }
                    )

                    "ejercicio" -> {
                        Cabecera(tipo.nombre, "Se guarda en: ${textoFecha(fecha).lowercase()}", { pantalla = "quemar" })
                        Cuerpo {
                            PantallaEjercicio(tipo, minutos, perfilGuardado?.peso ?: PESO_SI_FALTA) { m, kcal ->
                                base.guardarEjercicio(
                                    Ejercicio(fecha = fecha.toString(), nombre = tipo.nombre, minutos = m, calorias = kcal)
                                )
                                cambiarFecha(fecha)
                                pantalla = "quemar"
                            }
                        }
                    }

                    "semana" -> {
                        val hoy = LocalDate.now()
                        val dias = (6 downTo 0).map { hoy.minusDays(it.toLong()) }
                        val desde = dias.first().toString()
                        PantallaSemana(
                            dias = dias,
                            comido = remember { base.caloriasPorDia(desde, hoy.toString()) },
                            ejercicios = remember { base.listarEjercicios(desde, hoy.toString()) },
                            meta = meta
                        )
                    }

                    "ajustes" -> {
                        Cabecera("Ajustes", alVolver = { pantalla = "inicio" })
                        Cuerpo {
                            PantallaAjustes(
                                keyActual = ajustes.getString("apiKey", "") ?: "",
                                modeloActual = ajustes.getString("modelo", MODELO_INICIAL) ?: MODELO_INICIAL,
                                metaActual = ajustes.getString("meta", "") ?: "",
                                alGuardar = { key, modelo, nuevaMeta ->
                                    // si cambia la meta a mano, los macros del plan ya no calzan
                                    if (nuevaMeta.trim() != (ajustes.getString("meta", "") ?: "")) {
                                        ajustes.edit()
                                            .remove("metaProteinas").remove("metaCarbos").remove("metaGrasas")
                                            .apply()
                                    }
                                    ajustes.edit()
                                        .putString("apiKey", key.trim())
                                        .putString("modelo", modelo.trim().ifEmpty { MODELO_INICIAL })
                                        .putString("meta", nuevaMeta.trim())
                                        .apply()
                                    pantalla = "inicio"
                                }
                            )
                        }
                    }

                    "revisar" -> {
                        Cabecera(
                            "Revisa tu plato",
                            "Los gramos son una estimación. Corrígelos y las calorías se recalculan solas.",
                            { pantalla = "inicio" }
                        )
                        Cuerpo {
                            PantallaRevisar(
                                filas = filas,
                                alCambiar = { filas = it },
                                alGuardar = {
                                    filas.mapNotNull { aComida(it, fecha.toString()) }.forEach { base.guardar(it) }
                                    cambiarFecha(fecha)
                                    pantalla = "inicio"
                                }
                            )
                        }
                    }

                    else -> PantallaInicio(
                        fecha = fecha,
                        comidas = comidas,
                        ejercicios = ejercicios,
                        meta = meta,
                        metaProteinas = ajustes.getInt("metaProteinas", 0),
                        metaCarbos = ajustes.getInt("metaCarbos", 0),
                        metaGrasas = ajustes.getInt("metaGrasas", 0),
                        objetivo = ajustes.getString("objetivo", "") ?: "",
                        cargando = cargando,
                        error = error,
                        alCambiarFecha = { cambiarFecha(it) },
                        alGaleria = { conKey { galeria.launch("image/*") } },
                        alManual = {
                            error = ""
                            filas = listOf(FilaEditable())
                            pantalla = "revisar"
                        },
                        alEliminar = {
                            base.eliminar(it.id)
                            cambiarFecha(fecha)
                        },
                        alPerfil = { pantalla = "datos" }
                    )
                }
            }
        }
    }
}

@Composable
fun BarraAbajo(pantalla: String, camaraActiva: Boolean, alCambiar: (String) -> Unit, alCamara: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BotonBarra("Hoy", R.drawable.ic_casa, pantalla == "inicio") { alCambiar("inicio") }
        BotonBarra("Quemar", R.drawable.ic_fuego, pantalla == "quemar") { alCambiar("quemar") }
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(if (camaraActiva) FuegoOscuro else TintaSuave)
                .clickable(enabled = camaraActiva, onClick = alCamara),
            contentAlignment = Alignment.Center
        ) {
            Icono(R.drawable.ic_camara, Color.White, Modifier.size(28.dp), "Sacar foto")
        }
        BotonBarra("Semana", R.drawable.ic_semana, pantalla == "semana") { alCambiar("semana") }
        BotonBarra("Perfil", R.drawable.ic_persona, pantalla == "perfil") { alCambiar("perfil") }
    }
}

@Composable
fun BotonBarra(texto: String, icono: Int, elegido: Boolean, alTocar: () -> Unit) {
    Column(
        modifier = Modifier.width(66.dp).clip(MaterialTheme.shapes.small).clickable(onClick = alTocar).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.clip(CircleShape).background(if (elegido) Pulpa else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 5.dp)
        ) {
            Icono(icono, if (elegido) Bosque else TintaSuave, Modifier.size(22.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelSmall, color = if (elegido) Bosque else TintaSuave)
    }
}

@Composable
fun PantallaRevisar(
    filas: List<FilaEditable>,
    alCambiar: (List<FilaEditable>) -> Unit,
    alGuardar: () -> Unit
) {
    val comidas = filas.map { aComida(it, "") }

    filas.forEachIndexed { i, fila ->
        fun cambiar(nueva: FilaEditable) {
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

    OutlinedButton(onClick = { alCambiar(filas + FilaEditable()) }, modifier = Modifier.fillMaxWidth()) {
        Text("Agregar otro alimento")
    }
    Text(
        "Total: ${comidas.filterNotNull().sumOf { it.calorias() }.roundToInt()} kcal",
        style = MaterialTheme.typography.titleLarge
    )
    Button(
        onClick = alGuardar,
        enabled = filas.isNotEmpty() && comidas.all { it != null },
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) { Text("Guardar") }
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
    alGuardar: (String, String, String) -> Unit
) {
    var key by remember { mutableStateOf(keyActual) }
    var modelo by remember { mutableStateOf(modeloActual) }
    var meta by remember { mutableStateOf(metaActual) }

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
    Button(onClick = { alGuardar(key, modelo, meta) }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Guardar") }
}
