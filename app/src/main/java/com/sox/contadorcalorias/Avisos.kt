package com.sox.contadorcalorias

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

class Aviso(val clave: String, val titulo: String, val detalle: String, val hora: Int, val minuto: Int, @DrawableRes val icono: Int)

val AVISOS = listOf(
    Aviso("Desayuno", "Desayuno", "Para anotar lo primero del día", 9, 0, R.drawable.ic_comida),
    Aviso("Almuerzo", "Almuerzo", "Te dice cuánto te queda", 13, 30, R.drawable.ic_comida),
    Aviso("agua", "Agua en la tarde", "Solo si te falta", 16, 0, R.drawable.ic_vaso),
    Aviso("mover", "Moverse", "Solo si no has anotado ejercicio", 18, 0, R.drawable.ic_fuego),
    Aviso("Once", "Once o cena", "Con lo que te queda del día", 20, 0, R.drawable.ic_comida),
    Aviso("resumen", "Resumen del día", "Lo que comiste y lo que gastaste", 22, 0, R.drawable.ic_actividad),
    Aviso("peso", "Pesarse", "Los lunes en la mañana", 8, 15, R.drawable.ic_balanza),
    Aviso("dormir", "Dormir", "Para ir cerrando el día", 23, 0, R.drawable.ic_luna),
    Aviso("despertar", "Despertar", "Buenos días y tus metas de hoy", 8, 0, R.drawable.ic_sol),
    Aviso("agua2", "Agua en la mañana", "Solo si vas atrasado", 11, 30, R.drawable.ic_vaso)
)

const val CANAL = "recordatorios"

fun avisoActivo(ajustes: SharedPreferences, a: Aviso) = ajustes.getBoolean("aviso_${a.clave}", true)

// guardo la hora como minutos desde las 00:00
fun horaAviso(ajustes: SharedPreferences, a: Aviso) = ajustes.getInt("hora_${a.clave}", a.hora * 60 + a.minuto)

fun textoHora(minutos: Int) = "%02d:%02d".format(minutos / 60, minutos % 60)

private fun intentoAviso(context: Context, a: Aviso): PendingIntent {
    val intento = Intent(context, AvisoReceiver::class.java).putExtra("clave", a.clave)
    return PendingIntent.getBroadcast(
        context, AVISOS.indexOf(a), intento,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

// deja programada la proxima vez de cada aviso
fun programarAvisos(context: Context) {
    val ajustes = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
    val alarmas = context.getSystemService(AlarmManager::class.java)
    val ahora = LocalDateTime.now()
    for (a in AVISOS) {
        val intento = intentoAviso(context, a)
        alarmas.cancel(intento)
        if (!avisoActivo(ajustes, a)) continue
        val minutos = horaAviso(ajustes, a)
        var cuando = LocalDate.now().atTime(minutos / 60, minutos % 60)
        while (!cuando.isAfter(ahora) || (a.clave == "peso" && cuando.dayOfWeek != DayOfWeek.MONDAY)) {
            cuando = cuando.plusDays(1)
        }
        alarmas.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            cuando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            intento
        )
    }
}

// titulo y texto del aviso segun como va el dia, o null si no hace falta avisar
fun textoAviso(clave: String, base: BaseDatos, ajustes: SharedPreferences): Pair<String, String>? {
    val hoy = LocalDate.now().toString()
    val comidas = base.listarPorFecha(hoy)
    val ejercicios = base.listarEjercicios(hoy, hoy)
    val total = comidas.sumOf { it.calorias() }.roundToInt()
    val quemadas = ejercicios.sumOf { it.calorias }.roundToInt()
    val perfil = leerPerfil(ajustes) ?: return null
    val plan = calcularPlan(perfil)
    val quedan = plan.calorias - total
    val quedanTexto = if (quedan > 0) "Te quedan $quedan kcal de tu plan." else "Ya completaste tu plan de hoy."

    return when (clave) {
        "Desayuno" ->
            if (comidas.any { it.momento == clave }) null
            else "¿Qué desayunaste?" to "Anótalo y parte sumando. Hoy te tocan ${plan.proteinas} g de proteína."
        "Almuerzo" ->
            if (comidas.any { it.momento == clave }) null else "Hora de almorzar" to "$quedanTexto Sácale una foto al plato."
        "Once" ->
            if (comidas.any { it.momento == "Once" || it.momento == "Cena" }) null
            else "¿Once o cena?" to if (quedan > 0) "$quedanTexto Si no sabes qué comer, pídeme ideas." else quedanTexto
        "agua", "agua2" -> {
            val meta = metaVasos(ajustes)
            val llevas = base.vasos(hoy)
            // en la mañana basta con llevar un cuarto de la meta
            val listo = if (clave == "agua2") llevas * 4 >= meta else llevas >= meta
            if (listo) null else "Un vasito de agua" to "Llevas ${textoLitros(llevas)} de ${textoLitros(meta)}."
        }
        "dormir" -> "A dormir" to
            "Si te acuestas ahora, a las ${textoHora(horaAviso(ajustes, avisoDe("despertar")))} despiertas descansado. Deja el celular lejos."
        "despertar" -> "Buenos días" to
            "Hoy: ${plan.calorias} kcal y ${textoLitros(metaVasos(ajustes))} de agua. Parte con un vaso y anota cómo dormiste."
        "mover" ->
            if (ejercicios.isNotEmpty()) null
            else "¿Te moviste hoy?" to "Anótalo como te salga: \"troté 25 minutos\". Si toca descanso, también cuenta."
        "resumen" -> "Así fue tu día" to
            "Comiste $total de ${plan.calorias} kcal y quemaste $quemadas entrenando. Si te faltó anotar algo, aún puedes."
        "peso" -> "Lunes de balanza" to
            "Pésate en ayunas y anótalo. Tu plan se ajusta solo rumbo a los ${aTexto(plan.pesoMeta)} kg."
        else -> null
    }
}

fun mostrarAviso(context: Context, clave: String) {
    val avisos = NotificationManagerCompat.from(context)
    if (!avisos.areNotificationsEnabled()) return
    val base = BaseDatos(context)
    val textos = try {
        textoAviso(clave, base, context.getSharedPreferences("ajustes", Context.MODE_PRIVATE))
    } finally {
        base.close()
    } ?: return

    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(CANAL, "Recordatorios", NotificationManager.IMPORTANCE_DEFAULT)
    )
    val abrir = PendingIntent.getActivity(
        context, 100, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val aviso = AVISOS.first { it.clave == clave }
    val notificacion = NotificationCompat.Builder(context, CANAL)
        .setSmallIcon(aviso.icono)
        .setColor(android.graphics.Color.rgb(0x12, 0x35, 0x2A))
        .setContentTitle(textos.first)
        .setContentText(textos.second)
        .setStyle(NotificationCompat.BigTextStyle().bigText(textos.second))
        .setContentIntent(abrir)
        .setAutoCancel(true)
        .build()
    try {
        avisos.notify(AVISOS.indexOf(aviso), notificacion)
    } catch (e: SecurityException) {
        // la persona quito el permiso, no se muestra nada
    }
}

// lo llama la alarma, y tambien el celular al encenderse para programar todo de nuevo
class AvisoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra("clave")?.let { mostrarAviso(context, it) }
        programarAvisos(context)
    }
}
