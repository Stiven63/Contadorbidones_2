package com.sox.contadorcalorias

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    // sube cada vez que se vuelve a la app
    private var vueltas by mutableStateOf(0)

    override fun onResume() {
        super.onResume()
        vueltas++
    }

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
                    App(vueltas)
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
fun App(vueltas: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val base = remember { BaseDatos(context.applicationContext) }
    val ajustes = remember { context.getSharedPreferences("ajustes", Context.MODE_PRIVATE) }

    // la primera vez parte preguntando los datos
    var pantalla by remember {
        mutableStateOf(if (ajustes.getBoolean("perfilVisto", false)) "inicio" else "datos")
    }
    var perfil by remember { mutableStateOf(leerPerfil(ajustes)) }
    var borrador by remember { mutableStateOf<Perfil?>(null) }
    var fecha by remember { mutableStateOf(LocalDate.now()) }
    var momento by remember { mutableStateOf("Almuerzo") }
    var tipo by remember { mutableStateOf(TIPOS[0]) }
    var rutina by remember { mutableStateOf(RUTINAS[0]) }
    var filas by remember { mutableStateOf(listOf<FilaEditable>()) }
    var ideas by remember { mutableStateOf(listOf<Idea>()) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var conPermiso by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }

    // cada vez que se guarda o borra algo esto sube, y las listas se leen de nuevo
    var cambios by remember { mutableStateOf(0) }
    val comidas = remember(fecha, cambios) { base.listarPorFecha(fecha.toString()) }
    val ejercicios = remember(fecha, cambios) { base.listarEjercicios(fecha.toString(), fecha.toString()) }
    val vasos = remember(fecha, cambios) { base.vasos(fecha.toString()) }
    val metaAgua = remember(cambios) { metaVasos(ajustes) }
    val sueno = remember(fecha, cambios) { base.sueno(fecha.toString(), fecha.toString())[fecha.toString()] }
    val recientes = remember(cambios) { base.recientes() }
    val racha = remember(cambios) { calcularRacha(base.diasAnotados(), LocalDate.now()) }
    // la semana parte el lunes
    val semana = remember(fecha, cambios) {
        val lunes = fecha.with(DayOfWeek.MONDAY)
        base.listarEjercicios(lunes.toString(), lunes.plusDays(6).toString())
    }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        conPermiso = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    fun pedirPermiso() {
        if (Build.VERSION.SDK_INT >= 33 && !ajustes.getBoolean("permisoPedido", false)) {
            ajustes.edit().putBoolean("permisoPedido", true).apply()
            permiso.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // si ya dijo que no, Android solo deja activarlo desde los ajustes del celular
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }

    fun usarPerfil(p: Perfil) {
        val antes = perfil
        guardarPerfil(ajustes, p)
        perfil = leerPerfil(ajustes)
        // si cambia de objetivo o de meta, el camino parte de nuevo desde el peso de hoy
        if (antes == null || antes.objetivo != p.objetivo || !ajustes.contains("pesoInicial")) {
            ajustes.edit().putString("pesoInicial", p.peso.toString()).apply()
        }
        if (antes == null || antes.peso != p.peso || base.listarPesos().isEmpty()) {
            base.guardarPeso(LocalDate.now().toString(), p.peso)
        }
        programarAvisos(context)
        cambios++
    }

    // si quedo abierta de un dia para otro, pasa sola al dia nuevo
    var ultimoDia by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(vueltas) {
        val hoy = LocalDate.now()
        if (hoy != ultimoDia) {
            ultimoDia = hoy
            fecha = hoy
        }
        conPermiso = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    LaunchedEffect(Unit) {
        // quien viene de una version anterior ya tenia perfil pero no peso meta
        perfil?.let { if (it.pesoMeta == null) usarPerfil(it) }
        programarAvisos(context)
    }
    LaunchedEffect(perfil == null) {
        if (perfil != null && Build.VERSION.SDK_INT >= 33 && !conPermiso && !ajustes.getBoolean("permisoPedido", false)) pedirPermiso()
    }

    fun gemini() = Gemini(
        ajustes.getString("apiKey", "") ?: "",
        ajustes.getString("modelo", MODELO_INICIAL) ?: MODELO_INICIAL
    )

    // corre algo que usa internet sin pegar la pantalla, y muestra el error si falla
    fun conInternet(accion: suspend () -> Unit) {
        cargando = true
        error = ""
        scope.launch {
            try {
                accion()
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

    fun revisar(lista: List<Comida>) {
        filas = lista.map {
            FilaEditable(
                it.nombre, aTexto(it.gramos), aTexto(it.calorias100),
                aTexto(it.proteinas100), aTexto(it.carbos100), aTexto(it.grasas100)
            )
        }
        pantalla = "revisar"
    }

    fun analizar(uri: Uri) = conInternet {
        val lista = withContext(Dispatchers.IO) { gemini().comidaDeFoto(prepararFoto(context, uri)) }
        if (lista.isEmpty()) error = "No encontré comida en la foto" else revisar(lista)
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

    fun elegirMomento() {
        momento = momentoPorHora(LocalTime.now().hour)
    }

    fun ir(nueva: String) {
        error = ""
        pantalla = nueva
    }

    fun salirDatos() {
        ajustes.edit().putBoolean("perfilVisto", true).apply()
        borrador = null
        ir("inicio")
    }

    fun volver() {
        when (pantalla) {
            "plan" -> pantalla = "datos"
            "datos" -> salirDatos()
            "ejercicio", "rutina" -> ir("quemar")
            "pesarse" -> ir("progreso")
            "avisos", "ajustes", "metas" -> ir("perfil")
            else -> ir("inicio")
        }
    }
    BackHandler(enabled = pantalla != "inicio") { volver() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (pantalla in listOf("inicio", "quemar", "progreso", "perfil")) {
                BarraAbajo(
                    pantalla = pantalla,
                    camaraActiva = !cargando,
                    alCambiar = { ir(it) },
                    alCamara = {
                        ir("inicio")
                        elegirMomento()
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
                            "Con esto calculo tu peso ideal y cuánto comer para llegar. Queda solo en tu celular."
                        )
                        Cuerpo {
                            PantallaPerfil(
                                ajustes = ajustes,
                                borrador = borrador,
                                alCalcular = {
                                    borrador = it
                                    pantalla = "plan"
                                },
                                alVolver = { salirDatos() }
                            )
                        }
                    }

                    "plan" -> borrador?.let { p ->
                        Cabecera("Tu plan", "${p.objetivo}, entrenando: ${p.entreno.lowercase()}", { volver() })
                        Cuerpo {
                            PantallaPlan(
                                perfil = p,
                                guardado = false,
                                alMover = { borrador = p.copy(pesoMeta = it) },
                                alUsar = {
                                    usarPerfil(p)
                                    salirDatos()
                                },
                                alCambiar = { volver() }
                            )
                        }
                    }

                    "perfil" -> {
                        val p = perfil
                        Cabecera(
                            "Tu plan",
                            if (p == null) "Todavía no me cuentas de ti"
                            else "${p.objetivo}, entrenando: ${p.entreno.lowercase()}"
                        )
                        Cuerpo {
                            if (p == null) {
                                Tarjeta(fondo = Pulpa) {
                                    Text("Arma tu plan", style = MaterialTheme.typography.titleLarge)
                                    Text("Peso ideal, calorías y macros según tu objetivo.")
                                    Button(onClick = { ir("datos") }) { Text("Llenar mi perfil") }
                                }
                            } else {
                                PantallaPlan(p, true, { usarPerfil(p.copy(pesoMeta = it)) }, {}, { ir("datos") })
                            }
                            BotonGrande("Agua, calorías y sueño", R.drawable.ic_meta) { ir("metas") }
                            BotonGrande("Recordatorios", R.drawable.ic_campana) { ir("avisos") }
                            BotonGrande("Ajustes", R.drawable.ic_ajustes) { ir("ajustes") }
                        }
                    }

                    "metas" -> {
                        Cabecera("Tus metas", "Lo que buscas cumplir cada día", { volver() })
                        Cuerpo { PantallaMetas(ajustes, perfil?.let { calcularPlan(it) }) { cambios++ } }
                    }

                    "avisos" -> {
                        Cabecera("Recordatorios", "Te aviso según cómo va tu día, no de más", { volver() })
                        Cuerpo { PantallaAvisos(ajustes, conPermiso) { pedirPermiso() } }
                    }

                    "quemar" -> PantallaQuemar(
                        fecha = fecha,
                        ejercicios = ejercicios,
                        semana = semana,
                        perfil = perfil,
                        cargando = cargando,
                        error = error,
                        alGuardar = { lista ->
                            lista.forEach { base.guardarEjercicio(it) }
                            cambios++
                        },
                        alPreguntar = { texto ->
                            conKey {
                                conInternet {
                                    val lista = withContext(Dispatchers.IO) {
                                        gemini().ejercicios(texto, fecha.toString(), perfil?.peso ?: PESO_SI_FALTA)
                                    }
                                    if (lista.isEmpty()) error = "No entendí qué ejercicio fue"
                                    lista.forEach { base.guardarEjercicio(it) }
                                    cambios++
                                }
                            }
                        },
                        alElegir = {
                            tipo = it
                            ir("ejercicio")
                        },
                        alRutina = {
                            rutina = it
                            ir("rutina")
                        },
                        alEliminar = {
                            base.eliminarEjercicio(it.id)
                            cambios++
                        }
                    )

                    "ejercicio" -> {
                        Cabecera(tipo.nombre, "Se guarda en: ${textoFecha(fecha).lowercase()}", { volver() })
                        Cuerpo {
                            PantallaEjercicio(tipo, perfil?.peso ?: PESO_SI_FALTA) { m, kcal, met ->
                                base.guardarEjercicio(
                                    Ejercicio(fecha = fecha.toString(), nombre = tipo.nombre, minutos = m, calorias = kcal, met = met)
                                )
                                cambios++
                                ir("quemar")
                            }
                        }
                    }

                    "rutina" -> {
                        Cabecera(rutina.nombre, "${rutina.detalle}, unos ${rutina.minutos} min", { volver() })
                        Cuerpo {
                            PantallaRutina(rutina, perfil?.peso ?: PESO_SI_FALTA, {
                                base.guardarEjercicio(it)
                                cambios++
                                ir("quemar")
                            }, fecha.toString())
                        }
                    }

                    "progreso" -> PantallaProgreso(
                        base = base,
                        perfil = perfil,
                        metaAgua = metaAgua,
                        pesoInicial = ajustes.getString("pesoInicial", "")?.toDoubleOrNull() ?: perfil?.peso ?: 0.0,
                        alPesarse = { ir("pesarse") }
                    )

                    "pesarse" -> {
                        Cabecera("Tu peso de hoy", "Con esto tu plan se ajusta solo", { volver() })
                        Cuerpo {
                            PantallaPeso(perfil?.peso) { kilos ->
                                base.guardarPeso(LocalDate.now().toString(), kilos)
                                val p = perfil
                                if (p != null) usarPerfil(p.copy(peso = kilos)) else cambios++
                                ir("progreso")
                            }
                        }
                    }

                    "ajustes" -> {
                        Cabecera("Ajustes", alVolver = { volver() })
                        Cuerpo {
                            PantallaAjustes(
                                keyActual = ajustes.getString("apiKey", "") ?: "",
                                modeloActual = ajustes.getString("modelo", MODELO_INICIAL) ?: MODELO_INICIAL,
                                alGuardar = { key, modelo ->
                                    ajustes.edit()
                                        .putString("apiKey", key.trim())
                                        .putString("modelo", modelo.trim().ifEmpty { MODELO_INICIAL })
                                        .apply()
                                    ir("inicio")
                                }
                            )
                        }
                    }

                    "escribir" -> {
                        Cabecera("¿Qué comiste?", "Escríbelo como lo dirías y calculo todo", { volver() })
                        Cuerpo {
                            PantallaEscribir(
                                cargando = cargando,
                                error = error,
                                alCalcular = { texto ->
                                    conKey {
                                        conInternet {
                                            val lista = withContext(Dispatchers.IO) { gemini().comidaDeTexto(texto) }
                                            if (lista.isEmpty()) error = "No entendí qué comida fue" else revisar(lista)
                                        }
                                    }
                                },
                                alManual = {
                                    filas = listOf(FilaEditable())
                                    ir("revisar")
                                }
                            )
                        }
                    }

                    "ideas" -> {
                        val plan = perfil?.let { calcularPlan(it) }
                        val quedan = (plan?.calorias ?: 2000) - comidas.sumOf { it.calorias() }.roundToInt()
                        val faltaProteina = (plan?.proteinas ?: 100) - comidas.sumOf { it.proteinas() }.roundToInt()
                        Cabecera("¿Qué puedo comer?", alVolver = { volver() })
                        Cuerpo {
                            PantallaIdeas(
                                momento, quedan, ideas, cargando, error,
                                alPedir = { gusto ->
                                    conKey {
                                        conInternet {
                                            // un plato normal, ni gigante ni diminuto aunque quede poco
                                            val kcal = quedan.coerceIn(250, 800)
                                            ideas = withContext(Dispatchers.IO) {
                                                gemini().ideas(momento, kcal, faltaProteina.coerceIn(15, 50), gusto)
                                            }
                                        }
                                    }
                                },
                                alElegir = { revisar(listOf(it)) }
                            )
                        }
                    }

                    "revisar" -> {
                        Cabecera(
                            "Revisa tu plato",
                            "Los gramos son una estimación. Corrígelos y las calorías se recalculan solas.",
                            { volver() }
                        )
                        Cuerpo {
                            Opciones("¿Cuándo fue?", MOMENTOS, momento) { momento = it }
                            PantallaRevisar(
                                filas = filas,
                                alCambiar = { filas = it },
                                alGuardar = {
                                    filas.mapNotNull { aComida(it, fecha.toString()) }
                                        .forEach { base.guardar(it.copy(momento = momento)) }
                                    cambios++
                                    ir("inicio")
                                }
                            )
                        }
                    }

                    else -> PantallaInicio(
                        fecha = fecha,
                        comidas = comidas,
                        ejercicios = ejercicios,
                        ajustes = ajustes,
                        vasos = vasos,
                        metaAgua = metaAgua,
                        sueno = sueno,
                        quemadasSemana = semana.sumOf { it.calorias }.roundToInt(),
                        recientes = recientes,
                        perfil = perfil,
                        racha = racha,
                        cargando = cargando,
                        error = error,
                        alCambiarFecha = { fecha = it },
                        alGaleria = {
                            elegirMomento()
                            conKey { galeria.launch("image/*") }
                        },
                        alEscribir = {
                            elegirMomento()
                            ir("escribir")
                        },
                        alIdeas = {
                            elegirMomento()
                            ideas = listOf()
                            ir("ideas")
                        },
                        alRepetir = {
                            base.guardar(
                                it.copy(id = 0, fecha = fecha.toString(), momento = momentoPorHora(LocalTime.now().hour))
                            )
                            cambios++
                        },
                        alVasos = {
                            base.guardarVasos(fecha.toString(), it)
                            cambios++
                        },
                        alSueno = {
                            base.guardarSueno(fecha.toString(), it)
                            cambios++
                        },
                        alEliminar = {
                            base.eliminar(it.id)
                            cambios++
                        },
                        alPerfil = { ir("datos") }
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
        BotonBarra("Progreso", R.drawable.ic_semana, pantalla == "progreso") { alCambiar("progreso") }
        BotonBarra("Plan", R.drawable.ic_meta, pantalla == "perfil") { alCambiar("perfil") }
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
    alGuardar: (String, String) -> Unit
) {
    var key by remember { mutableStateOf(keyActual) }
    var modelo by remember { mutableStateOf(modeloActual) }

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
    Button(onClick = { alGuardar(key, modelo) }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Guardar") }
}
