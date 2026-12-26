package com.sox.contadorcalorias

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.roundToInt

val LETRAS_DIAS = listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do")

@Composable
fun PantallaSemana(
    dias: List<LocalDate>,
    comido: Map<String, Double>,
    ejercicios: List<Ejercicio>,
    meta: Double
) {
    val anotados = comido.values.filter { it > 0 }
    val promedio = if (anotados.isEmpty()) 0 else anotados.average().roundToInt()
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()
    val activos = minutosActivos(ejercicios)

    Cabecera("Tu semana", "Los últimos 7 días") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pastilla(R.drawable.ic_comida, Pulpa, "$promedio", "kcal promedio", Modifier.weight(1f))
            Pastilla(R.drawable.ic_fuego, Sol, "$quemadas", "kcal quemadas", Modifier.weight(1f))
        }
    }
    Cuerpo {
        Tarjeta {
            Text("Calorías que comiste", style = MaterialTheme.typography.titleLarge)
            Barras(dias, dias.map { comido[it.toString()] ?: 0.0 }, Cascara, meta)
            Text(
                if (anotados.isEmpty()) "Cuando anotes comidas las vas a ver aquí."
                else if (meta > 0) "Tu meta es ${aTexto(meta)} kcal. El promedio cuenta solo los días anotados (${anotados.size})."
                else "El promedio cuenta solo los días anotados (${anotados.size}).",
                color = TintaSuave
            )
        }
        Tarjeta {
            Text("Minutos de ejercicio", style = MaterialTheme.typography.titleLarge)
            Barras(
                dias,
                dias.map { d -> ejercicios.filter { it.fecha == d.toString() }.sumOf { it.minutos }.toDouble() },
                Fuego, 0.0
            )
            Text("$activos de $MINUTOS_SEMANA minutos activos", style = MaterialTheme.typography.titleMedium)
            Barra(activos / MINUTOS_SEMANA.toDouble(), Fuego)
            Text("Los ejercicios intensos, como trotar, valen doble.", color = TintaSuave)
        }
    }
}

@Composable
fun Barras(dias: List<LocalDate>, valores: List<Double>, color: Color, meta: Double) {
    val alto = 120
    val mayor = maxOf(valores.max(), meta, 1.0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        valores.forEachIndexed { i, valor ->
            val esHoy = i == valores.lastIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(if (valor > 0) "${valor.roundToInt()}" else "", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((alto * valor / mayor).coerceAtLeast(6.0).dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (valor > 0) color else Color(0xFFE6EBD9))
                )
                Text(
                    LETRAS_DIAS[dias[i].dayOfWeek.value - 1],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (esHoy) FontWeight.Bold else FontWeight.Medium,
                    color = if (esHoy) Tinta else TintaSuave
                )
            }
        }
    }
}
