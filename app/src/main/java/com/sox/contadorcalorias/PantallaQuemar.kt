package com.sox.contadorcalorias

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.roundToInt

val Durazno = Color(0xFFFFE3D9)

@Composable
fun PantallaQuemar(
    fecha: LocalDate,
    ejercicios: List<Ejercicio>,
    semana: List<Ejercicio>,
    perfil: Perfil?,
    cargando: Boolean,
    error: String,
    alGuardar: (List<Ejercicio>) -> Unit,
    alPreguntar: (String) -> Unit,
    alElegir: (TipoEjercicio) -> Unit,
    alRutina: (Rutina) -> Unit,
    alEliminar: (Ejercicio) -> Unit
) {
    val peso = perfil?.peso ?: PESO_SI_FALTA
    val plan = perfil?.let { calcularPlan(it) }
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()
    val quemadasSemana = semana.sumOf { it.calorias }.roundToInt()
    var texto by remember { mutableStateOf("") }
    var buscado by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf("Todo") }

    Cabecera("Quemar", textoFecha(fecha)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icono(R.drawable.ic_fuego, Sol, Modifier.size(52.dp))
            Column {
                Text("$quemadas kcal", style = MaterialTheme.typography.displayMedium, color = Color.White)
                Text(
                    "quemadas en ${textoMinutos(ejercicios.sumOf { it.minutos })} de ejercicio",
                    color = Color(0xFFD9E5DD)
                )
            }
        }
        if (plan != null) {
            Barra(quemadasSemana / plan.quemarSemana.toDouble(), Sol, BosqueClaro)
            Text("Esta semana: $quemadasSemana de ${plan.quemarSemana} kcal", color = Color.White)
        }
    }

    Cuerpo {
        Tarjeta(fondo = Pulpa) {
            Text("¿Qué hiciste?", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                placeholder = { Text("Ej: jugué fútbol 1 hora en cemento 5x5") },
                modifier = Modifier.fillMaxWidth()
            )
            val entendidos = entenderEjercicios(texto)
            for (e in entendidos) {
                val m = e.minutos ?: 30
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Redondo(e.tipo.icono, Color.White, FuegoOscuro)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(e.tipo.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (e.minutos == null) "30 min, no me dijiste cuánto" else textoMinutos(m),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "${caloriasEjercicio(e.tipo.met, peso, m).roundToInt()} kcal",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            if (entendidos.isNotEmpty()) {
                Button(
                    onClick = {
                        alGuardar(entendidos.map {
                            val m = it.minutos ?: 30
                            Ejercicio(
                                fecha = fecha.toString(), nombre = it.tipo.nombre, minutos = m,
                                calorias = caloriasEjercicio(it.tipo.met, peso, m), met = it.tipo.met
                            )
                        })
                        texto = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Agregar") }
            } else if (texto.trim().length > 3) {
                Text("No lo tengo en mi lista, pero la IA lo puede calcular.", style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = { alPreguntar(texto) },
                    enabled = !cargando,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(if (cargando) "Calculando..." else "Calcular con IA") }
            }
            if (error.isNotEmpty()) Text(error, color = Color(0xFF8A2409))
        }

        if (ejercicios.isNotEmpty()) {
            Tarjeta {
                Text("Lo que hiciste", style = MaterialTheme.typography.titleLarge)
                for (e in ejercicios) {
                    Fila(
                        iconoDe(e.nombre), Durazno, FuegoOscuro, e.nombre, textoMinutos(e.minutos),
                        "${e.calorias.roundToInt()} kcal"
                    ) { alEliminar(e) }
                }
            }
        }

        Text("Rutinas guiadas", style = MaterialTheme.typography.titleLarge)
        ListaRutinas(alRutina)

        Text("Todas las actividades", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = buscado,
            onValueChange = { buscado = it },
            placeholder = { Text("Buscar") },
            leadingIcon = { Icono(R.drawable.ic_buscar, TintaSuave, Modifier.size(20.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (g in GRUPOS) {
                FilterChip(selected = g == grupo, onClick = { grupo = g }, label = { Text(g) }, shape = CircleShape)
            }
        }
        val filtro = limpiar(buscado.trim())
        val lista = TIPOS.filter {
            (grupo == "Todo" || it.grupo == grupo) &&
                (filtro.isEmpty() || limpiar(it.nombre).contains(filtro) || it.palabras.contains(filtro))
        }
        Tarjeta {
            if (lista.isEmpty()) Text("No la encontré. Escríbela arriba y la calculo con IA.", color = TintaSuave)
            else Text("Calorías en 30 minutos con tu peso", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
            for (t in lista) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { alElegir(t) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Redondo(t.icono, Durazno, FuegoOscuro)
                    Text(t.nombre, modifier = Modifier.weight(1f))
                    Text(
                        "${caloriasEjercicio(t.met, peso, 30).roundToInt()} kcal",
                        style = MaterialTheme.typography.titleMedium, color = FuegoOscuro
                    )
                }
            }
        }
    }
}

@Composable
fun Leyenda(color: Color, texto: String, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Text(texto, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium)
    }
}

// reposo y movimiento en una sola barra
@Composable
fun BarraGasto(reposo: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().height(18.dp).clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.weight(reposo.toFloat()).fillMaxHeight().background(Bosque))
        Box(Modifier.weight((total - reposo).coerceAtLeast(1).toFloat()).fillMaxHeight().background(Fuego))
    }
    Leyenda(Bosque, "En reposo: respirar, pensar, vivir", "$reposo kcal")
    Leyenda(Fuego, "Moverte y entrenar", "${total - reposo} kcal")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaEjercicio(tipo: TipoEjercicio, peso: Double, alGuardar: (Int, Double, Double) -> Unit) {
    var minutos by remember { mutableStateOf("30") }
    var reloj by remember { mutableStateOf("") }
    var intensidad by remember { mutableStateOf("Normal") }

    val met = tipo.met * when (intensidad) {
        "Suave" -> 0.85
        "Fuerte" -> 1.15
        else -> 1.0
    }
    val m = minutos.trim().toIntOrNull()
    val minutosBien = m != null && m in 1..600
    val delReloj = aNumero(reloj)
    val relojBien = reloj.isBlank() || (delReloj != null && delReloj in 1.0..5000.0)
    val calorias = if (reloj.isNotBlank()) delReloj ?: 0.0 else caloriasEjercicio(met, peso, m ?: 0)

    Tarjeta {
        Text("¿Cuánto rato?", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (opcion in listOf(10, 15, 20, 25, 30, 45, 60, 90, 120)) {
                FilterChip(
                    selected = m == opcion,
                    onClick = { minutos = opcion.toString() },
                    label = { Text(textoMinutos(opcion)) },
                    shape = CircleShape
                )
            }
        }
        CampoDato("O escribe los minutos", minutos, Modifier.fillMaxWidth()) { minutos = it }
        Opciones("¿Qué tan fuerte le diste?", listOf("Suave", "Normal", "Fuerte"), intensidad) { intensidad = it }
        CampoDato("kcal de tu reloj (opcional)", reloj, Modifier.fillMaxWidth()) { reloj = it }
    }
    Tarjeta(fondo = Durazno) {
        if (!minutosBien) {
            Text("Los minutos van de 1 a 600", color = MaterialTheme.colorScheme.error)
        } else if (!relojBien) {
            Text("Revisa las kcal del reloj", color = MaterialTheme.colorScheme.error)
        } else {
            Text("${calorias.roundToInt()} kcal", style = MaterialTheme.typography.displayMedium, color = FuegoOscuro)
        }
        Text("Es una estimación con tu peso de ${aTexto(peso)} kg.", style = MaterialTheme.typography.bodySmall)
    }
    Button(
        onClick = { alGuardar(m ?: 0, calorias, met) },
        enabled = minutosBien && relojBien,
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) { Text("Guardar ejercicio") }
}
