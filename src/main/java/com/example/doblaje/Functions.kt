package com.example.doblaje

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import java.io.File

class Functions {
    companion object {
        fun ordenarJson(file: File) {
            val gson = GsonBuilder().setPrettyPrinting().create()
            val json = file.readText()
            val jsonObject = JsonParser.parseString(json).asJsonObject
            val peliculasArray = jsonObject.getAsJsonArray("peliculas")

            // Ordena por año (numérico si es posible)
            val sortedArray = peliculasArray.sortedBy {
                val yearStr = it.asJsonObject.get("año").asString
                yearStr.toIntOrNull() ?: Int.MAX_VALUE
            }

            val newPeliculasArray = JsonArray()
            sortedArray.forEach { newPeliculasArray.add(it) }

            jsonObject.remove("peliculas")
            jsonObject.add("peliculas", newPeliculasArray)

            file.writeText(gson.toJson(jsonObject))
        }
    }
}