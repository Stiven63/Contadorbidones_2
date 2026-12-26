package com.sox.contadorcalorias

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Peso(val fecha: String, val kilos: Double)

class BaseDatos(context: Context) : SQLiteOpenHelper(context, "calorias.db", null, 4) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE comida (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fecha TEXT NOT NULL,
                nombre TEXT NOT NULL,
                gramos REAL NOT NULL,
                calorias100 REAL NOT NULL,
                proteinas100 REAL NOT NULL,
                carbos100 REAL NOT NULL,
                grasas100 REAL NOT NULL
            )"""
        )
        crearEjercicio(db)
        crearVersion3(db)
        crearSueno(db)
    }

    private fun crearSueno(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE sueno (fecha TEXT PRIMARY KEY, minutos INTEGER NOT NULL)")
    }

    private fun crearEjercicio(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE ejercicio (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fecha TEXT NOT NULL,
                nombre TEXT NOT NULL,
                minutos INTEGER NOT NULL,
                calorias REAL NOT NULL
            )"""
        )
    }

    private fun crearVersion3(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE comida ADD COLUMN momento TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE ejercicio ADD COLUMN met REAL NOT NULL DEFAULT 5")
        db.execSQL("CREATE TABLE peso (fecha TEXT PRIMARY KEY, kilos REAL NOT NULL)")
        db.execSQL("CREATE TABLE agua (fecha TEXT PRIMARY KEY, vasos INTEGER NOT NULL)")
    }

    // al actualizar la app no se borra nada de lo anotado
    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) {
        if (anterior < 2) crearEjercicio(db)
        if (anterior < 3) crearVersion3(db)
        if (anterior < 4) crearSueno(db)
    }

    // ---- comidas ----

    fun guardar(comida: Comida) {
        val datos = ContentValues()
        datos.put("fecha", comida.fecha)
        datos.put("nombre", comida.nombre)
        datos.put("gramos", comida.gramos)
        datos.put("calorias100", comida.calorias100)
        datos.put("proteinas100", comida.proteinas100)
        datos.put("carbos100", comida.carbos100)
        datos.put("grasas100", comida.grasas100)
        datos.put("momento", comida.momento)
        writableDatabase.insertOrThrow("comida", null, datos)
    }

    private fun leerComidas(cursor: Cursor): List<Comida> {
        val lista = mutableListOf<Comida>()
        while (cursor.moveToNext()) {
            lista.add(
                Comida(
                    id = cursor.getLong(0),
                    fecha = cursor.getString(1),
                    nombre = cursor.getString(2),
                    gramos = cursor.getDouble(3),
                    calorias100 = cursor.getDouble(4),
                    proteinas100 = cursor.getDouble(5),
                    carbos100 = cursor.getDouble(6),
                    grasas100 = cursor.getDouble(7),
                    momento = cursor.getString(8)
                )
            )
        }
        cursor.close()
        return lista
    }

    private val columnas = "id, fecha, nombre, gramos, calorias100, proteinas100, carbos100, grasas100, momento"

    fun listarPorFecha(fecha: String): List<Comida> =
        leerComidas(readableDatabase.rawQuery("SELECT $columnas FROM comida WHERE fecha = ? ORDER BY id", arrayOf(fecha)))

    // las ultimas comidas distintas, para repetirlas con un toque
    fun recientes(): List<Comida> =
        leerComidas(
            readableDatabase.rawQuery(
                "SELECT $columnas FROM comida WHERE id IN (SELECT MAX(id) FROM comida GROUP BY nombre) ORDER BY id DESC LIMIT 8",
                null
            )
        )

    fun eliminar(id: Long) {
        writableDatabase.delete("comida", "id = ?", arrayOf(id.toString()))
    }

    // cuanto comio cada dia
    fun caloriasPorDia(desde: String, hasta: String): Map<String, Double> {
        val dias = mutableMapOf<String, Double>()
        val cursor = readableDatabase.rawQuery(
            "SELECT fecha, SUM(calorias100 * gramos / 100) FROM comida WHERE fecha BETWEEN ? AND ? GROUP BY fecha",
            arrayOf(desde, hasta)
        )
        while (cursor.moveToNext()) {
            dias[cursor.getString(0)] = cursor.getDouble(1)
        }
        cursor.close()
        return dias
    }

    // ---- ejercicios ----

    fun guardarEjercicio(e: Ejercicio) {
        val datos = ContentValues()
        datos.put("fecha", e.fecha)
        datos.put("nombre", e.nombre)
        datos.put("minutos", e.minutos)
        datos.put("calorias", e.calorias)
        datos.put("met", e.met)
        writableDatabase.insertOrThrow("ejercicio", null, datos)
    }

    fun listarEjercicios(desde: String, hasta: String): List<Ejercicio> {
        val lista = mutableListOf<Ejercicio>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, fecha, nombre, minutos, calorias, met FROM ejercicio WHERE fecha BETWEEN ? AND ? ORDER BY id",
            arrayOf(desde, hasta)
        )
        while (cursor.moveToNext()) {
            lista.add(
                Ejercicio(
                    cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                    cursor.getInt(3), cursor.getDouble(4), cursor.getDouble(5)
                )
            )
        }
        cursor.close()
        return lista
    }

    fun eliminarEjercicio(id: Long) {
        writableDatabase.delete("ejercicio", "id = ?", arrayOf(id.toString()))
    }

    // ---- peso y agua, uno por dia ----

    fun guardarPeso(fecha: String, kilos: Double) {
        val datos = ContentValues()
        datos.put("fecha", fecha)
        datos.put("kilos", kilos)
        writableDatabase.insertWithOnConflict("peso", null, datos, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun listarPesos(): List<Peso> {
        val lista = mutableListOf<Peso>()
        val cursor = readableDatabase.rawQuery("SELECT fecha, kilos FROM peso ORDER BY fecha", null)
        while (cursor.moveToNext()) lista.add(Peso(cursor.getString(0), cursor.getDouble(1)))
        cursor.close()
        return lista
    }

    fun vasos(fecha: String): Int {
        val cursor = readableDatabase.rawQuery("SELECT vasos FROM agua WHERE fecha = ?", arrayOf(fecha))
        val cantidad = if (cursor.moveToNext()) cursor.getInt(0) else 0
        cursor.close()
        return cantidad
    }

    fun guardarVasos(fecha: String, vasos: Int) {
        val datos = ContentValues()
        datos.put("fecha", fecha)
        datos.put("vasos", vasos)
        writableDatabase.insertWithOnConflict("agua", null, datos, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // minutos dormidos por dia, la fecha es la del dia en que desperto
    fun sueno(desde: String, hasta: String): Map<String, Int> {
        val dias = mutableMapOf<String, Int>()
        val cursor = readableDatabase.rawQuery(
            "SELECT fecha, minutos FROM sueno WHERE fecha BETWEEN ? AND ?", arrayOf(desde, hasta)
        )
        while (cursor.moveToNext()) dias[cursor.getString(0)] = cursor.getInt(1)
        cursor.close()
        return dias
    }

    fun guardarSueno(fecha: String, minutos: Int?) {
        if (minutos == null) {
            writableDatabase.delete("sueno", "fecha = ?", arrayOf(fecha))
            return
        }
        val datos = ContentValues()
        datos.put("fecha", fecha)
        datos.put("minutos", minutos)
        writableDatabase.insertWithOnConflict("sueno", null, datos, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun mejorDiaAgua(): Int {
        val cursor = readableDatabase.rawQuery("SELECT COALESCE(MAX(vasos), 0) FROM agua", null)
        cursor.moveToNext()
        val mayor = cursor.getInt(0)
        cursor.close()
        return mayor
    }

    // dias en que anoto algo, para la racha
    fun diasAnotados(): Set<String> {
        val dias = mutableSetOf<String>()
        val cursor = readableDatabase.rawQuery("SELECT fecha FROM comida UNION SELECT fecha FROM ejercicio", null)
        while (cursor.moveToNext()) dias.add(cursor.getString(0))
        cursor.close()
        return dias
    }
}
