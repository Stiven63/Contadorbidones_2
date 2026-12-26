package com.sox.contadorcalorias

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

class Paso(val nombre: String, val series: Int, val cuanto: String)
class Rutina(val nombre: String, val detalle: String, val minutos: Int, val met: Double, val descanso: Int, val icono: Int, val pasos: List<Paso>)

val RUTINAS = listOf(
    Rutina("Cuerpo completo en casa", "Sin implementos", 25, 3.8, 45, R.drawable.ic_casa, listOf(
        Paso("Sentadillas", 3, "15 repeticiones"), Paso("Flexiones", 3, "10 repeticiones"),
        Paso("Zancadas", 3, "10 por pierna"), Paso("Puente de glúteos", 3, "15 repeticiones"), Paso("Plancha", 3, "30 segundos")
    )),
    Rutina("Pecho y tríceps", "Gimnasio o mancuernas", 45, 3.5, 90, R.drawable.ic_pesas, listOf(
        Paso("Press de banca", 4, "8 a 10 repeticiones"), Paso("Press inclinado", 3, "10 repeticiones"),
        Paso("Aperturas", 3, "12 repeticiones"), Paso("Fondos", 3, "10 repeticiones"), Paso("Extensión de tríceps", 3, "12 repeticiones")
    )),
    Rutina("Espalda y bíceps", "Gimnasio o mancuernas", 45, 3.5, 90, R.drawable.ic_pesas, listOf(
        Paso("Dominadas o jalón al pecho", 4, "8 repeticiones"), Paso("Remo con barra", 4, "10 repeticiones"),
        Paso("Remo con mancuerna", 3, "10 por lado"), Paso("Curl de bíceps", 3, "12 repeticiones"), Paso("Curl martillo", 3, "12 repeticiones")
    )),
    Rutina("Piernas", "Gimnasio o mancuernas", 50, 5.0, 120, R.drawable.ic_pesas, listOf(
        Paso("Sentadilla", 4, "8 repeticiones"), Paso("Peso muerto rumano", 3, "10 repeticiones"),
        Paso("Prensa o zancadas", 3, "12 repeticiones"), Paso("Curl femoral", 3, "12 repeticiones"), Paso("Pantorrillas", 4, "15 repeticiones")
    )),
    Rutina("Abdomen", "Corta, en el suelo", 12, 3.8, 30, R.drawable.ic_corazon, listOf(
        Paso("Plancha", 3, "40 segundos"), Paso("Abdominal corto", 3, "15 repeticiones"),
        Paso("Elevación de piernas", 3, "12 repeticiones"), Paso("Plancha lateral", 2, "25 segundos por lado")
    )),
    Rutina("HIIT rápido", "Intenso, sin implementos", 15, 7.0, 30, R.drawable.ic_rayo, listOf(
        Paso("Saltos de tijera", 4, "30 segundos"), Paso("Escaladores", 4, "30 segundos"),
        Paso("Sentadilla con salto", 3, "12 repeticiones"), Paso("Burpees", 3, "8 repeticiones")
    ))
)

@Composable
fun ListaRutinas(alElegir: (Rutina) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (r in RUTINAS) {
            Column(
                modifier = Modifier
                    .width(170.dp)
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(BosqueClaro)
                    .clickable { alElegir(r) }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icono(r.icono, Pulpa, Modifier.size(26.dp))
                Text(r.nombre, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${r.minutos} min, ${r.pasos.size} ejercicios", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD9E5DD))
            }
        }
    }
}

@Composable
fun PantallaRutina(rutina: Rutina, peso: Double, alTerminar: (Ejercicio) -> Unit, fecha: String) {
    // cuantas series lleva de cada ejercicio
    var hechas by remember { mutableStateOf(List(rutina.pasos.size) { 0 }) }
    var descanso by remember { mutableStateOf(0) }
    var ultimo by remember { mutableStateOf(0) } // el ejercicio que esta haciendo
    val inicio = remember { System.currentTimeMillis() }
    val totalSeries = rutina.pasos.sumOf { it.series }

    LaunchedEffect(descanso) {
        if (descanso > 0) {
            delay(1000)
            descanso -= 1
        }
    }

    Tarjeta(fondo = if (descanso > 0) Pulpa else Color.White) {
        if (descanso > 0) {
            Text("Descansa", style = MaterialTheme.typography.titleLarge)
            Text("$descanso s", style = MaterialTheme.typography.displayMedium, color = Bosque)
            OutlinedButton(onClick = { descanso = 0 }) { Text("Saltar descanso") }
        } else {
            Text("${hechas.sum()} de $totalSeries series", style = MaterialTheme.typography.titleLarge)
            Barra(hechas.sum() / totalSeries.toDouble(), Cascara)
            Text("Toca un número cuando termines la serie y te cuento el descanso.", color = TintaSuave)
        }
    }
    rutina.pasos.forEachIndexed { i, paso ->
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(paso.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(paso.cuanto, color = TintaSuave)
                }
                if (hechas[i] == paso.series) Icono(R.drawable.ic_listo, Cascara, Modifier.size(26.dp), "Listo")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (serie in 1..paso.series) {
                    val lista = serie <= hechas[i]
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (lista) Cascara else Color(0xFFE6EBD9))
                            .clickable {
                                // tocar la ultima hecha la desmarca
                                val nuevo = if (serie == hechas[i]) serie - 1 else serie
                                if (nuevo > hechas[i]) descanso = rutina.descanso
                                ultimo = i
                                hechas = hechas.mapIndexed { j, h -> if (j == i) nuevo else h }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$serie", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (descanso > 0 && ultimo == i) {
                Text("Descansa $descanso s", style = MaterialTheme.typography.titleLarge, color = FuegoOscuro)
            }
        }
    }
    Button(
        onClick = {
            // el tiempo real si suena logico, si no una parte de lo que dura la rutina
            val reales = ((System.currentTimeMillis() - inicio) / 60000.0).roundToInt()
            val parte = (rutina.minutos * hechas.sum() / totalSeries.toDouble()).roundToInt().coerceAtLeast(1)
            val minutos = if (reales in parte..180) reales else parte
            alTerminar(
                Ejercicio(
                    fecha = fecha, nombre = "Rutina: ${rutina.nombre}", minutos = minutos,
                    calorias = caloriasEjercicio(rutina.met, peso, minutos), met = rutina.met
                )
            )
        },
        enabled = hechas.sum() > 0,
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) { Text("Terminar y guardar") }
}
