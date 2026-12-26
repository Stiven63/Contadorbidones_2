package com.sox.contadorcalorias

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

fun textoFecha(fecha: LocalDate): String {
    val hoy = LocalDate.now()
    return when (fecha) {
        hoy -> "Hoy"
        hoy.minusDays(1) -> "Ayer"
        else -> fecha.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
    }
}

@Composable
fun PantallaInicio(
    fecha: LocalDate,
    comidas: List<Comida>,
    ejercicios: List<Ejercicio>,
    meta: Double,
    metaProteinas: Int,
    metaCarbos: Int,
    metaGrasas: Int,
    objetivo: String,
    cargando: Boolean,
    error: String,
    alCambiarFecha: (LocalDate) -> Unit,
    alGaleria: () -> Unit,
    alManual: () -> Unit,
    alEliminar: (Comida) -> Unit,
    alPerfil: () -> Unit
) {
    val total = comidas.sumOf { it.calorias() }.roundToInt()
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()
    val puedeAvanzar = !cargando && fecha.isBefore(LocalDate.now())

    Cabecera("Contador", if (objetivo.isEmpty()) "" else "Objetivo: ${objetivo.lowercase()}") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { alCambiarFecha(fecha.minusDays(1)) }, enabled = !cargando) {
                Icono(R.drawable.ic_izquierda, Color.White, texto = "Día anterior")
            }
            Text(textoFecha(fecha), style = MaterialTheme.typography.titleLarge, color = Color.White)
            IconButton(
                onClick = { alCambiarFecha(fecha.plusDays(1)) },
                enabled = puedeAvanzar,
                modifier = Modifier.alpha(if (puedeAvanzar) 1f else 0.3f)
            ) {
                Icono(R.drawable.ic_derecha, Color.White, texto = "Día siguiente")
            }
        }
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Palta(total, meta.roundToInt())
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val quedan = meta.roundToInt() - total
            if (meta > 0) {
                Pastilla(
                    R.drawable.ic_meta, Pulpa, "${abs(quedan)}",
                    if (quedan >= 0) "te quedan" else "sobre la meta", Modifier.weight(1f)
                )
            }
            Pastilla(R.drawable.ic_fuego, Sol, "$quemadas", "quemadas", Modifier.weight(1f))
        }
    }

    Cuerpo {
        if (cargando) {
            Tarjeta(fondo = Pulpa) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Bosque)
                    Text("Mirando tu plato...", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        if (error.isNotEmpty()) {
            Tarjeta(fondo = Color(0xFFFFE6DE)) {
                Text(error, color = Color(0xFF8A2409))
            }
        }
        if (meta <= 0) {
            Tarjeta(fondo = Pulpa) {
                Text("Arma tu plan", style = MaterialTheme.typography.titleLarge)
                Text("Con tus datos calculo cuánto comer según tu objetivo.")
                OutlinedButton(onClick = alPerfil) { Text("Llenar mi perfil") }
            }
        }

        Tarjeta {
            Macro("Proteínas", comidas.sumOf { it.proteinas() }, metaProteinas, R.drawable.ic_proteina, Fuego)
            Macro("Carbos", comidas.sumOf { it.carbos() }, metaCarbos, R.drawable.ic_carbo, Sol)
            Macro("Grasas", comidas.sumOf { it.grasas() }, metaGrasas, R.drawable.ic_grasa, Cascara)
        }

        Tarjeta {
            Text("Lo que comiste", style = MaterialTheme.typography.titleLarge)
            if (comidas.isEmpty()) {
                Text("Todavía no hay nada anotado. Toca la cámara y sácale una foto a tu plato.", color = TintaSuave)
            }
            for (comida in comidas) {
                Fila(
                    R.drawable.ic_comida, Pulpa, Bosque, comida.nombre, "${aTexto(comida.gramos)} g",
                    "${comida.calorias().roundToInt()} kcal"
                ) { alEliminar(comida) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonIcono("Galería", R.drawable.ic_galeria, Modifier.weight(1f), !cargando, alGaleria)
                BotonIcono("A mano", R.drawable.ic_lapiz, Modifier.weight(1f), !cargando, alManual)
            }
        }
    }
}

@Composable
fun Pastilla(@DrawableRes icono: Int, color: Color, numero: String, texto: String, modifier: Modifier) {
    Row(
        modifier = modifier.clip(MaterialTheme.shapes.medium).background(BosqueClaro).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icono(icono, color, Modifier.size(24.dp))
        Column {
            Text(numero, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(texto, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD9E5DD))
        }
    }
}

@Composable
fun Macro(titulo: String, gramos: Double, meta: Int, @DrawableRes icono: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Redondo(icono, color.copy(alpha = 0.22f), Tinta)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(if (meta > 0) "${gramos.roundToInt()} de $meta g" else "${gramos.roundToInt()} g")
            }
            if (meta > 0) {
                Barra(gramos / meta, color)
            }
        }
    }
}

// una comida o un ejercicio de la lista
@Composable
fun Fila(
    @DrawableRes icono: Int,
    fondo: Color,
    color: Color,
    nombre: String,
    detalle: String,
    calorias: String,
    alBorrar: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Redondo(icono, fondo, color)
        Column(modifier = Modifier.weight(1f)) {
            Text(nombre, style = MaterialTheme.typography.titleMedium)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
        Text(calorias, style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = alBorrar) {
            Icono(R.drawable.ic_basura, TintaSuave, Modifier.size(20.dp), "Borrar $nombre")
        }
    }
}

@Composable
fun BotonIcono(
    texto: String,
    @DrawableRes icono: Int,
    modifier: Modifier,
    activo: Boolean = true,
    alTocar: () -> Unit
) {
    OutlinedButton(onClick = alTocar, modifier = modifier, enabled = activo, shape = CircleShape) {
        Icono(icono, Bosque, Modifier.size(18.dp))
        Text(texto, modifier = Modifier.padding(start = 8.dp))
    }
}
