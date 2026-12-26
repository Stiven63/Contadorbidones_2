package com.sox.contadorcalorias

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BaseDatos(context: Context) : SQLiteOpenHelper(context, "calorias.db", null, 1) {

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
    }

    override fun onUpgrade(db: SQLiteDatabase, anterior: Int, nueva: Int) {
        // por ahora hay una sola version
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
}
