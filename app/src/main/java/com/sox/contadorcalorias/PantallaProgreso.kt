package com.sox.contadorcalorias

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

val LETRAS_DIAS = listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do")

// dias seguidos anotando, contando hasta hoy o hasta ayer
fun calcularRacha(dias: Set<String>, hoy: LocalDate): Int {
    var dia = if (hoy.toString() in dias) hoy else hoy.minusDays(1)
    var racha = 0
    while (dia.toString() in dias) {
        racha++
        dia = dia.minusDays(1)
    }
    return racha
}

class Logro(val nombre: String, val detalle: String, val icono: Int, val avance: Int, val meta: Int)

// los logros premian anotar, moverse y cuidarse, nunca comer poco
fun calcularLogros(base: BaseDatos, metaAgua: Int, racha: Int): List<Logro> {
    val dias = base.diasAnotados().size
    val ejercicios = base.listarEjercicios("2000-01-01", "2999-12-31")
    val mejorSemana = minutosActivos(ejercicios.filter { it.fecha > LocalDate.now().minusDays(7).toString() })
    val pesos = base.listarPesos().size
    val noches = base.sueno("2000-01-01", "2999-12-31").values.count { it >= 7 * 60 }
    return listOf(
        Logro("Primer paso", "Anota tu primer día", R.drawable.ic_lapiz, dias, 1),
        Logro("En racha", "7 días seguidos anotando", R.drawable.ic_fuego, racha, 7),
        Logro("Un mes contigo", "30 días anotados", R.drawable.ic_calendario, dias, 30),
        Logro("Primer sudor", "Anota un ejercicio", R.drawable.ic_correr, ejercicios.size, 1),
        Logro("Máquina", "20 ejercicios", R.drawable.ic_pesas, ejercicios.size, 20),
        Logro("Semana OMS", "$MINUTOS_SEMANA minutos activos en 7 días", R.drawable.ic_corazon, mejorSemana, MINUTOS_SEMANA),
        Logro("Bien regado", "Completa tu meta de agua", R.drawable.ic_vaso, base.mejorDiaAgua(), metaAgua),
        Logro("Buen dormir", "7 noches de 7 horas o más", R.drawable.ic_luna, noches, 7),
        Logro("Mil minutos", "1000 minutos de ejercicio", R.drawable.ic_tiempo, ejercicios.sumOf { it.minutos }, 1000),
        Logro("Amigo de la balanza", "Anota tu peso 4 veces", R.drawable.ic_balanza, pesos, 4)
    )
}

@Composable
fun PantallaProgreso(base: BaseDatos, perfil: Perfil?, metaAgua: Int, pesoInicial: Double, alPesarse: () -> Unit) {
    val hoy = LocalDate.now()
    var cantidad by remember { mutableStateOf(7) }
    val dias = (cantidad - 1 downTo 0).map { hoy.minusDays(it.toLong()) }
    val desde = dias.first().toString()
    val comido = remember(cantidad) { base.caloriasPorDia(desde, hoy.toString()) }
    val ejercicios = remember(cantidad) { base.listarEjercicios(desde, hoy.toString()) }
    val sueno = remember(cantidad) { base.sueno(desde, hoy.toString()) }
    val pesos = remember { base.listarPesos() }
    val racha = remember { calcularRacha(base.diasAnotados(), hoy) }
    val logros = remember { calcularLogros(base, metaAgua, racha) }
    val plan = perfil?.let { calcularPlan(it) }

    val anotados = comido.values.filter { it > 0 }
    val totalComido = anotados.sum().roundToInt()
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()

    Cabecera("Progreso", if (racha == 0) "Anota algo hoy y parte tu racha" else "Racha: $racha ${if (racha == 1) "día" else "días"} anotando") {
        if (perfil != null && plan != null) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${aTexto(perfil.peso)} kg", style = MaterialTheme.typography.displayMedium, color = Color.White)
                Text("meta ${aTexto(plan.pesoMeta)} kg", color = Pulpa, style = MaterialTheme.typography.titleLarge)
            }
            val camino = abs(pesoInicial - plan.pesoMeta)
            val andado = if (plan.pesoMeta < pesoInicial) pesoInicial - perfil.peso else perfil.peso - pesoInicial
            if (camino >= 0.5) {
                Barra(andado / camino, Cascara, BosqueClaro)
                val falta = abs(perfil.peso - plan.pesoMeta)
                Text(
                    if (plan.llego) "¡Llegaste a tu meta!" else "Partiste en ${aTexto(pesoInicial)} kg. Te faltan ${aTexto(falta)} kg.",
                    color = Color.White
                )
            }
        }
    }

    Cuerpo {
        Tarjeta {
            Text("Tu peso", style = MaterialTheme.typography.titleLarge)
            if (pesos.size >= 2) {
                LineaPeso(pesos.takeLast(30), plan?.pesoMeta)
            } else {
                Text("Pésate una vez por semana, en ayunas. Con dos pesos ya te dibujo la línea.", color = TintaSuave)
            }
            avisoRitmo(pesos)?.let { Text(it, color = Color(0xFF8A2409)) }
            Button(onClick = alPesarse, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Anotar mi peso") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((d, nombre) in listOf(7 to "Semana", 30 to "Mes")) {
                FilterChip(selected = cantidad == d, onClick = { cantidad = d }, label = { Text(nombre) }, shape = CircleShape)
            }
        }
        Tarjeta {
            Text("Lo que comiste", style = MaterialTheme.typography.titleLarge)
            Barras(dias, dias.map { comido[it.toString()] ?: 0.0 }, Cascara, plan?.calorias ?: 0)
            Leyenda(Cascara, "Comiste en ${anotados.size} días anotados", "$totalComido kcal")
            if (plan != null && anotados.isNotEmpty()) {
                Leyenda(Bosque, "Tu plan para esos días", "${plan.calorias * anotados.size} kcal")
                Text("Promedio: ${anotados.average().roundToInt()} kcal al día. Tu plan es ${plan.calorias}.", color = TintaSuave)
            }
        }
        Tarjeta {
            Text("Lo que quemaste", style = MaterialTheme.typography.titleLarge)
            Barras(
                dias,
                dias.map { d -> ejercicios.filter { it.fecha == d.toString() }.sumOf { it.calorias } },
                Fuego, 0
            )
            if (plan != null) {
                val meta = plan.quemarSemana * cantidad / 7
                Text("$quemadas de $meta kcal", style = MaterialTheme.typography.titleMedium)
                Barra(quemadas / meta.toDouble(), Fuego)
            }
            Text("${minutosActivos(ejercicios)} minutos activos. Lo intenso vale doble.", color = TintaSuave)
        }

        Tarjeta {
            Text("Lo que dormiste", style = MaterialTheme.typography.titleLarge)
            Barras(dias, dias.map { (sueno[it.toString()] ?: 0) / 60.0 }, Noche, 8, true)
            Text(
                if (sueno.isEmpty()) "Anota tu sueño en Hoy y aquí ves cómo vas."
                else "En promedio ${textoMinutos(sueno.values.average().roundToInt())} por noche.",
                color = TintaSuave
            )
        }

        Text("Logros", style = MaterialTheme.typography.titleLarge)
        for (par in logros.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (l in par) TarjetaLogro(l, Modifier.weight(1f))
            }
        }
    }
}

// si baja mas de 1 % por semana es muy rapido
fun avisoRitmo(pesos: List<Peso>): String? {
    if (pesos.size < 2) return null
    val ultimo = pesos.last()
    val hoy = LocalDate.parse(ultimo.fecha)
    val antes = pesos.firstOrNull { ChronoUnit.DAYS.between(LocalDate.parse(it.fecha), hoy) in 7..28 } ?: return null
    val semanas = ChronoUnit.DAYS.between(LocalDate.parse(antes.fecha), hoy) / 7.0
    val porSemana = (antes.kilos - ultimo.kilos) / semanas
    return if (porSemana > antes.kilos * 0.01) {
        "Estás bajando rápido (${aTexto(porSemana)} kg por semana) y así se pierde músculo. Come un poco más, " +
            "y si no lo buscabas, consulta con un profesional."
    } else null
}

@Composable
fun TarjetaLogro(l: Logro, modifier: Modifier) {
    val listo = l.avance >= l.meta
    Column(
        modifier = modifier.height(168.dp).clip(MaterialTheme.shapes.medium)
            .background(if (listo) Pulpa else Color.White)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Redondo(l.icono, if (listo) Cascara else Color(0xFFE6EBD9), if (listo) Color.White else TintaSuave)
            Text(l.nombre, style = MaterialTheme.typography.titleMedium)
            Text(l.detalle, style = MaterialTheme.typography.bodySmall, color = if (listo) Tinta else TintaSuave)
            if (!listo) Text("${l.avance} de ${l.meta}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun LineaPeso(pesos: List<Peso>, meta: Double?) {
    val valores = pesos.map { it.kilos } + listOfNotNull(meta)
    val menor = valores.min() - 1
    val mayor = valores.max() + 1
    val primero = LocalDate.parse(pesos.first().fecha)
    val total = ChronoUnit.DAYS.between(primero, LocalDate.parse(pesos.last().fecha)).coerceAtLeast(1)

    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
        fun alto(kilos: Double) = (size.height * (mayor - kilos) / (mayor - menor)).toFloat()
        if (meta != null) {
            drawLine(
                Cascara, Offset(0f, alto(meta)), Offset(size.width, alto(meta)), 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
            )
        }
        val margen = 8.dp.toPx()
        val puntos = pesos.map {
            val dia = ChronoUnit.DAYS.between(primero, LocalDate.parse(it.fecha))
            Offset(margen + (size.width - 2 * margen) * dia / total, alto(it.kilos))
        }
        val linea = Path()
        puntos.forEachIndexed { i, p -> if (i == 0) linea.moveTo(p.x, p.y) else linea.lineTo(p.x, p.y) }
        drawPath(linea, Bosque, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        for (p in puntos) drawCircle(Bosque, 4.dp.toPx(), p)
        drawCircle(Sol, 7.dp.toPx(), puntos.last())
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${aTexto(pesos.first().kilos)} kg", style = MaterialTheme.typography.labelSmall)
        if (meta != null) Text("- - meta ${aTexto(meta)} kg", style = MaterialTheme.typography.labelSmall, color = Color(0xFF47701F))
        Text("${aTexto(pesos.last().kilos)} kg", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun Barras(dias: List<LocalDate>, valores: List<Double>, color: Color, meta: Int, enHoras: Boolean = false) {
    val alto = 120
    val mayor = maxOf(valores.max(), meta.toDouble(), 1.0)
    val conTexto = dias.size <= 7
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (conTexto) 8.dp else 3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        valores.forEachIndexed { i, valor ->
            val esHoy = i == valores.lastIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (conTexto) {
                    Text(if (valor <= 0) "" else if (enHoras) aTexto(valor) else "${valor.roundToInt()}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((alto * valor / mayor).coerceAtLeast(6.0).dp)
                        .clip(RoundedCornerShape(if (conTexto) 10.dp else 4.dp))
                        .background(if (valor > 0) color else Color(0xFFE6EBD9))
                )
                if (conTexto) {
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
    if (!conTexto) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Hace 30 días", style = MaterialTheme.typography.labelSmall, color = TintaSuave)
            Text("Hoy", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun PantallaPeso(actual: Double?, alGuardar: (Double) -> Unit) {
    var texto by remember { mutableStateOf(actual?.let { aTexto(it) } ?: "") }
    val kilos = aNumero(texto)
    val bien = kilos != null && kilos in 30.0..300.0
    // un cambio muy grande de una vez suele ser un error al escribir
    val raro = bien && actual != null && abs((kilos ?: 0.0) - actual) > 10

    Tarjeta {
        CampoDato("Peso en kg", texto, Modifier.fillMaxWidth()) { texto = it }
        if (raro) Text("Es harto cambio de una vez. ¿Lo escribiste bien?", color = Color(0xFF8A2409))
        Text(
            "Mejor en ayunas y siempre a la misma hora. El peso sube y baja hasta 2 kg en el día por el agua, " +
                "así que mira la línea y no un solo número.",
            color = TintaSuave
        )
    }
    Button(
        onClick = { alGuardar(kilos ?: 0.0) }, enabled = bien,
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) { Text("Guardar y ajustar mi plan") }
}
