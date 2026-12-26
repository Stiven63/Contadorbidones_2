package com.sox.contadorcalorias

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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

@Composable
fun PantallaQuemar(
    fecha: LocalDate,
    ejercicios: List<Ejercicio>,
    perfil: Perfil?,
    alElegir: (TipoEjercicio, Int) -> Unit,
    alEliminar: (Ejercicio) -> Unit
) {
    var minutos by remember { mutableStateOf(30) }
    val peso = perfil?.peso ?: PESO_SI_FALTA
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()
    val hechos = ejercicios.sumOf { it.minutos }

    Cabecera("Quemar", "Lo que te moviste: ${textoFecha(fecha).lowercase()}") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icono(R.drawable.ic_fuego, Sol, Modifier.size(52.dp))
            Column {
                Text("$quemadas kcal", style = MaterialTheme.typography.displayMedium, color = Color.White)
                Text("quemadas con ejercicio", color = Color(0xFFD9E5DD))
            }
        }
        Spacer(Modifier.height(4.dp))
        Barra(hechos / MINUTOS_DIA.toDouble(), Sol, BosqueClaro)
        Text(
            if (hechos >= MINUTOS_DIA) "$hechos min. Meta de movimiento lista" else "$hechos de $MINUTOS_DIA min de movimiento",
            color = Color.White
        )
    }

    Cuerpo {
        if (ejercicios.isNotEmpty()) {
            Tarjeta {
                Text("Lo que hiciste", style = MaterialTheme.typography.titleLarge)
                for (e in ejercicios) {
                    Fila(
                        iconoDe(e.nombre), Color(0xFFFFE3D9), FuegoOscuro, e.nombre, "${e.minutos} min",
                        "${e.calorias.roundToInt()} kcal"
                    ) { alEliminar(e) }
                }
            }
        }

        Text("¿Cómo te quieres mover?", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in listOf(15, 30, 45, 60)) {
                FilterChip(
                    selected = minutos == m,
                    onClick = { minutos = m },
                    label = { Text("$m min") },
                    shape = CircleShape
                )
            }
        }
        if (perfil == null) {
            Text(
                "Calculado para una persona de 70 kg. Llena tu perfil para que sea con tu peso.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        for (par in TIPOS.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (tipo in par) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(Color.White)
                            .clickable { alElegir(tipo, minutos) }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Redondo(tipo.icono, Color(0xFFFFE3D9), FuegoOscuro)
                        Text(tipo.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${caloriasEjercicio(tipo.met, peso, minutos).roundToInt()} kcal",
                            style = MaterialTheme.typography.titleLarge,
                            color = FuegoOscuro
                        )
                    }
                }
            }
        }

        if (perfil != null) {
            val reposo = gastoReposo(perfil).roundToInt()
            val gastoTotal = calcularPlan(perfil).mantencion
            Tarjeta {
                Text("Lo que gasta tu cuerpo al día", style = MaterialTheme.typography.titleLarge)
                Text("Unas $gastoTotal kcal", style = MaterialTheme.typography.headlineMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().height(18.dp).clip(CircleShape),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.weight(reposo.toFloat()).fillMaxHeight().background(Bosque))
                    Box(Modifier.weight((gastoTotal - reposo).coerceAtLeast(1).toFloat()).fillMaxHeight().background(Fuego))
                }
                Leyenda(Bosque, "En reposo: respirar, pensar, vivir", "$reposo kcal")
                Leyenda(Fuego, "Moverte y tus entrenos de siempre", "${gastoTotal - reposo} kcal")
                Text(
                    "Tu meta de comida ya cuenta todo esto, así que no tienes que quemar lo que comes " +
                        "ni comer menos si un día no entrenas.",
                    color = TintaSuave
                )
            }
        }

        Tarjeta(fondo = Pulpa) {
            Text("¿Cuánto moverse?", style = MaterialTheme.typography.titleLarge)
            Text(
                "La OMS recomienda 150 a 300 minutos moderados a la semana, más fuerza 2 días. " +
                    "Son unos 30 minutos, 5 días."
            )
            Text(
                "Para ti, 30 min caminando rápido son unas " +
                    "${caloriasEjercicio(4.8, peso, 30).roundToInt()} kcal. Descansar también es parte del plan."
            )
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

@Composable
fun PantallaEjercicio(
    tipo: TipoEjercicio,
    minutosInicial: Int,
    peso: Double,
    alGuardar: (Int, Double) -> Unit
) {
    var minutos by remember { mutableStateOf(minutosInicial.toString()) }
    var reloj by remember { mutableStateOf("") }

    val m = minutos.trim().toIntOrNull()
    val minutosBien = m != null && m in 1..480
    val delReloj = aNumero(reloj)
    val relojBien = reloj.isBlank() || (delReloj != null && delReloj in 1.0..5000.0)
    val calorias = if (reloj.isNotBlank()) delReloj ?: 0.0 else caloriasEjercicio(tipo.met, peso, m ?: 0)

    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Redondo(tipo.icono, Color(0xFFFFE3D9), FuegoOscuro)
            Text(tipo.detalle, modifier = Modifier.weight(1f))
        }
        CampoDato("Minutos", minutos, Modifier.fillMaxWidth()) { minutos = it }
        CampoDato("kcal de tu reloj (opcional)", reloj, Modifier.fillMaxWidth()) { reloj = it }
        if (!minutosBien) {
            Text("Los minutos van de 1 a 480", color = MaterialTheme.colorScheme.error)
        } else if (!relojBien) {
            Text("Revisa las kcal del reloj", color = MaterialTheme.colorScheme.error)
        } else {
            Text("${calorias.roundToInt()} kcal", style = MaterialTheme.typography.displayMedium, color = FuegoOscuro)
        }
        Text("Es una estimación, depende de la intensidad.", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
    }
    Button(
        onClick = { alGuardar(m ?: 0, calorias) },
        enabled = minutosBien && relojBien,
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) { Text("Guardar ejercicio") }
}
