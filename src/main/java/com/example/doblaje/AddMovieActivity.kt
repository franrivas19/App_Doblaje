package com.example.doblaje

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.app.Activity
import android.content.Intent
import android.widget.ImageButton
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.doblaje.Functions

class AddMovieActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_movie)

        val intent = intent
        val action = intent.action
        val type = intent.type

        val editText = findViewById<EditText>(R.id.editText)
        val button = findViewById<Button>(R.id.button)

        if (Intent.ACTION_SEND == action && type != null) {
            if ("text/plain" == type) {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (sharedText != null) {
                    editText.setText(sharedText)
                }
            }
        }

        val backButton = findViewById<ImageButton>(R.id.backButton)
        backButton.setOnClickListener {
            val intent = Intent(this, SelectActivity::class.java)
            startActivity(intent)
        }

        button.setOnClickListener {
            val userInput = editText.text.toString()
            CoroutineScope(Dispatchers.IO).launch {
                val pelicula = scrapeMovieDetails(userInput)
                withContext(Dispatchers.Main) {
                    if (pelicula.nombre.isEmpty()) {
                        val intent = Intent(this@AddMovieActivity, SelectActivity::class.java).apply {
                            intent.putExtra("ADD_MOVIE", false)
                            intent.putExtra("ERROR_MESSAGE", "Error al leer los detalles de la película.")
                        }
                        startActivity(intent)
                        return@withContext
                    }
                    val guardado = saveMovieToJSON(pelicula)
                    if (!guardado) {
                        val intent = Intent(this@AddMovieActivity, SelectActivity::class.java).apply {
                            putExtra("ADD_MOVIE", false)
                            putExtra("ERROR_MESSAGE", "La película ya existe en la base de datos.")
                            putExtra("START", false)
                        }
                        startActivity(intent)
                        return@withContext
                    }
                    val intent = Intent(this@AddMovieActivity, SelectActivity::class.java).apply {
                        putExtra("ADD_MOVIE", true)
                    }
                    startActivity(intent)
                }
            }
        }
    }
}

fun Activity.saveMovieToJSON(movie: MovieDetails): Boolean {
    val gson = GsonBuilder().setPrettyPrinting().create()
    val file = File(this.getExternalFilesDir(null), "peliculas.json")

    // Crear el objeto base si no existe el archivo
    val jsonObject = if (file.exists()) {
        val existingJson = file.readText()
        JsonParser.parseString(existingJson).asJsonObject
    } else {
        JsonObject().apply {
            add("peliculas", JsonArray())
            add("ultimas_peliculas", JsonArray())
        }
    }

    val peliculasArray = jsonObject.getAsJsonArray("peliculas")

    // Verifica duplicados directamente
    val exists = peliculasArray.any { it.asJsonObject.get("nombre").asString == movie.nombre }
    if (exists) return false

    // Añadir película nueva
    val movieJson = JsonParser.parseString(gson.toJson(movie))

    peliculasArray.add(movieJson)

    // Añadir a ultimas_peliculas
    val ultimasPeliculasArray = jsonObject.getAsJsonArray("ultimas_peliculas")
        ?: JsonArray().also { jsonObject.add("ultimas_peliculas", it) }

    ultimasPeliculasArray.add(movieJson)

    // Guardar sin ordenar, más rápido
    file.writeText(gson.toJson(jsonObject))

    // Ordenar el JSON
    Functions.ordenarJson(file)

    return true
}



fun scrapeMovieDetails(url: String): MovieDetails {
    val doc: Document = try {
        Jsoup.connect(url).get()
    } catch (e: Exception) {
        e.printStackTrace()
        return MovieDetails(nombre = "", año = "", actores = emptyList())
    }
    var title = doc.select("title").text()
    title = title.replace(" - Ficha eldoblaje.com - Doblaje", "").replace(" ", "_").replace(".", "").replace(":", "")
    
    val yearTd = doc.select("td.trebuchett").firstOrNull { it.text().contains("Año de Grabación:") }
    val year = yearTd?.text()?.split(":")?.get(1)?.trim() ?: "Desconocido"

    val table = doc.select("table[border=0][cellspacing=4][cellpadding=9]").first()
    val actors = mutableListOf<Map<String, String>>()

    table?.select("tr")?.drop(1)?.forEach { row ->
        val cells = row.select("td")
        if (cells.size >= 3) {
            val originalActor = cells[0].text().trim().uppercase()
            val dubbingActor = cells[1].text().trim().uppercase()
            val character = cells[2].text().trim().uppercase()

            actors.add(
                mapOf(
                    "actor_original" to originalActor,
                    "actor_doblaje" to dubbingActor,
                    "personaje" to character
                )
            )
        }
    }

    return MovieDetails(
        nombre = title,
        año = year,
        actores = actors
    )
}

data class MovieDetails(
    val nombre: String,
    val año: String,
    val actores: List<Map<String, String>>
)
