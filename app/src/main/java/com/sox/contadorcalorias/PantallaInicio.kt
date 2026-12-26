package com.sox.contadorcalorias

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    vasos: Int,
    recientes: List<Comida>,
    perfil: Perfil?,
    racha: Int,
    cargando: Boolean,
    error: String,
    alCambiarFecha: (LocalDate) -> Unit,
    alGaleria: () -> Unit,
    alEscribir: () -> Unit,
    alIdeas: () -> Unit,
    alRepetir: (Comida) -> Unit,
    alVasos: (Int) -> Unit,
    alEliminar: (Comida) -> Unit,
    alPerfil: () -> Unit
) {
    val plan = perfil?.let { calcularPlan(it) }
    val meta = plan?.calorias ?: 0
    val total = comidas.sumOf { it.calorias() }.roundToInt()
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()
    val puedeAvanzar = !cargando && fecha.isBefore(LocalDate.now())

    val detalle = when {
        plan == null -> ""
        perfil.objetivo == "Mantener" || plan.llego -> "Manteniendo tus ${aTexto(plan.pesoMeta)} kg"
        else -> "${perfil.objetivo}: de ${aTexto(perfil.peso)} a ${aTexto(plan.pesoMeta)} kg"
    }
    Cabecera("Calorías", detalle) {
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
            Palta(total, meta)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (plan != null) {
                // con 5 % de margen ya se cuenta como dia cumplido
                val quedan = meta - total
                val justo = abs(quedan) <= meta * 0.05
                Pastilla(
                    if (justo) R.drawable.ic_listo else R.drawable.ic_meta, Pulpa, "${abs(quedan)}",
                    if (justo) "y estás justo" else if (quedan > 0) "te quedan" else "sobre tu plan", Modifier.weight(1f)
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
        if (plan == null) {
            Tarjeta(fondo = Pulpa) {
                Text("Arma tu plan", style = MaterialTheme.typography.titleLarge)
                Text("Con tus datos calculo tu peso ideal y cuánto comer para llegar.")
                OutlinedButton(onClick = alPerfil) { Text("Llenar mi perfil") }
            }
        }

        Tarjeta {
            Text("Lo que comiste", style = MaterialTheme.typography.titleLarge)
            if (comidas.isEmpty()) {
                Text("Nada anotado todavía. Sácale una foto a tu plato con la cámara, o escríbelo.", color = TintaSuave)
            }
            for (momento in MOMENTOS + "") {
                val delMomento = comidas.filter { it.momento == momento }
                if (delMomento.isEmpty()) continue
                Row {
                    Text(
                        momento.ifEmpty { "Sin horario" }, style = MaterialTheme.typography.labelLarge,
                        color = TintaSuave, modifier = Modifier.weight(1f)
                    )
                    Text("${delMomento.sumOf { it.calorias() }.roundToInt()} kcal", color = TintaSuave)
                }
                for (comida in delMomento) {
                    Fila(
                        R.drawable.ic_comida, Pulpa, Bosque, comida.nombre, "${aTexto(comida.gramos)} g",
                        "${comida.calorias().roundToInt()} kcal"
                    ) { alEliminar(comida) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonIcono("Escribir", R.drawable.ic_escribir, Modifier.weight(1f), !cargando, alEscribir)
                BotonIcono("Galería", R.drawable.ic_galeria, Modifier.weight(1f), !cargando, alGaleria)
            }
            BotonIcono("¿Qué puedo comer?", R.drawable.ic_idea, Modifier.fillMaxWidth(), !cargando, alIdeas)
            if (recientes.isNotEmpty()) {
                Text("Repetir", style = MaterialTheme.typography.labelLarge, color = TintaSuave)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in recientes) {
                        AssistChip(
                            onClick = { alRepetir(c) },
                            label = { Text("${c.nombre}, ${c.calorias().roundToInt()}") },
                            shape = CircleShape
                        )
                    }
                }
            }
        }

        Tarjeta {
            Macro("Proteínas", comidas.sumOf { it.proteinas() }, plan?.proteinas ?: 0, R.drawable.ic_proteina, Fuego)
            Macro("Carbos", comidas.sumOf { it.carbos() }, plan?.carbos ?: 0, R.drawable.ic_carbo, Sol)
            Macro("Grasas", comidas.sumOf { it.grasas() }, plan?.grasas ?: 0, R.drawable.ic_grasa, Cascara)
        }

        if (plan != null) {
            val gasto = gastoDelDia(plan, perfil.peso, ejercicios)
            Tarjeta {
                Text("Balance del día", style = MaterialTheme.typography.titleLarge)
                Leyenda(Cascara, "Comiste", "$total kcal")
                Barra(total / maxOf(gasto, total, 1).toDouble(), Cascara)
                Leyenda(Fuego, "Gastas en el día completo", "$gasto kcal")
                Barra(gasto / maxOf(gasto, total, 1).toDouble(), Fuego)
                Text(
                    "Tu gasto parte en ${plan.gastoBase} y sube solo cuando anotas ejercicio. " +
                        "Tu plan de $meta ya cuenta tus entrenos: no comas menos si un día descansas.",
                    color = TintaSuave
                )
            }
        }

        val metaVasos = vasosMeta(perfil?.sexo ?: "Hombre")
        Tarjeta(fondo = Celeste) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Agua", style = MaterialTheme.typography.titleLarge)
                    Text("$vasos de $metaVasos vasos")
                }
                FilledIconButton(onClick = { alVasos(vasos - 1) }, enabled = vasos > 0) {
                    Icono(R.drawable.ic_menos, Color.White, texto = "Quitar vaso")
                }
                FilledIconButton(onClick = { alVasos(vasos + 1) }, enabled = vasos < 20) {
                    Icono(R.drawable.ic_mas, Color.White, texto = "Agregar vaso")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 1..metaVasos) {
                    Icono(R.drawable.ic_vaso, if (i <= vasos) Color(0xFF1F6F93) else Color(0xFFA9CBD8), Modifier.weight(1f))
                }
            }
        }
        if (racha >= 2) {
            Text("Llevas $racha días seguidos anotando.", style = MaterialTheme.typography.titleMedium)
        }
    }
}

// escribir lo que comio, con ia o a mano
@Composable
fun PantallaEscribir(cargando: Boolean, error: String, alCalcular: (String) -> Unit, alManual: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    Tarjeta {
        OutlinedTextField(
            value = texto,
            onValueChange = { texto = it },
            placeholder = { Text("Ej: 2 huevos revueltos, una marraqueta con palta y un té") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (error.isNotEmpty()) Text(error, color = Color(0xFF8A2409))
        Button(
            onClick = { alCalcular(texto) },
            enabled = !cargando && texto.trim().length > 2,
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text(if (cargando) "Calculando..." else "Calcular") }
    }
    BotonIcono("Poner los datos a mano", R.drawable.ic_lapiz, Modifier.fillMaxWidth(), !cargando, alManual)
}

@Composable
fun PantallaIdeas(
    momento: String,
    quedan: Int,
    ideas: List<Idea>,
    cargando: Boolean,
    error: String,
    alPedir: (String) -> Unit,
    alElegir: (Comida) -> Unit
) {
    var gusto by remember { mutableStateOf("") }
    Tarjeta(fondo = Pulpa) {
        Text(
            if (quedan > 0) "Te quedan $quedan kcal. Te busco algo rico para: ${momento.lowercase()}."
            else "Ya completaste tu plan. Si tienes hambre, come algo liviano igual: un día no cambia nada."
        )
        OutlinedTextField(
            value = gusto,
            onValueChange = { gusto = it },
            placeholder = { Text("Ej: tengo pollo y arroz, sin lácteos") },
            modifier = Modifier.fillMaxWidth()
        )
        if (error.isNotEmpty()) Text(error, color = Color(0xFF8A2409))
        Button(
            onClick = { alPedir(gusto) }, enabled = !cargando,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text(if (cargando) "Pensando..." else if (ideas.isEmpty()) "Dame ideas" else "Dame otras") }
    }
    for (idea in ideas) {
        Tarjeta {
            Text(idea.comida.nombre, style = MaterialTheme.typography.titleLarge)
            Text(
                "${idea.comida.calorias().roundToInt()} kcal, ${idea.comida.proteinas().roundToInt()} g de proteína",
                style = MaterialTheme.typography.titleMedium, color = FuegoOscuro
            )
            Text(idea.preparacion)
            OutlinedButton(onClick = { alElegir(idea.comida) }) { Text("Me la comí") }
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
