package com.sox.contadorcalorias

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BaseDatos(context: Context) : SQLiteOpenHelper(context, "calorias.db", null, 2) {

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

    // la version 1 no tenia ejercicios, las comidas quedan igual
    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) {
        if (anterior < 2) crearEjercicio(db)
    }

    fun guardar(comida: Comida) {
        val datos = ContentValues()
        datos.put("fecha", comida.fecha)
        datos.put("nombre", comida.nombre)
        datos.put("gramos", comida.gramos)
        datos.put("calorias100", comida.calorias100)
        datos.put("proteinas100", comida.proteinas100)
        datos.put("carbos100", comida.carbos100)
        datos.put("grasas100", comida.grasas100)
        writableDatabase.insertOrThrow("comida", null, datos)
    }

    fun listarPorFecha(fecha: String): List<Comida> {
        val lista = mutableListOf<Comida>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, fecha, nombre, gramos, calorias100, proteinas100, carbos100, grasas100 " +
                "FROM comida WHERE fecha = ? ORDER BY id",
            arrayOf(fecha)
        )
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
                    grasas100 = cursor.getDouble(7)
                )
            )
        }
        cursor.close()
        return lista
    }

    fun eliminar(id: Long) {
        writableDatabase.delete("comida", "id = ?", arrayOf(id.toString()))
    }

    fun guardarEjercicio(e: Ejercicio) {
        val datos = ContentValues()
        datos.put("fecha", e.fecha)
        datos.put("nombre", e.nombre)
        datos.put("minutos", e.minutos)
        datos.put("calorias", e.calorias)
        writableDatabase.insertOrThrow("ejercicio", null, datos)
    }

    fun listarEjercicios(desde: String, hasta: String): List<Ejercicio> {
        val lista = mutableListOf<Ejercicio>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, fecha, nombre, minutos, calorias FROM ejercicio WHERE fecha BETWEEN ? AND ? ORDER BY id",
            arrayOf(desde, hasta)
        )
        while (cursor.moveToNext()) {
            lista.add(
                Ejercicio(
                    cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                    cursor.getInt(3), cursor.getDouble(4)
                )
            )
        }
        cursor.close()
        return lista
    }

    fun eliminarEjercicio(id: Long) {
        writableDatabase.delete("ejercicio", "id = ?", arrayOf(id.toString()))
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
}
