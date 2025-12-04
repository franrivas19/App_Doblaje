package com.example.doblaje

import android.os.Bundle
import android.widget.TextView
import android.widget.Button
import android.app.Activity
import android.widget.TableLayout
import android.widget.TableRow
import org.json.JSONObject
import java.io.File
import android.content.Intent
import androidx.core.content.ContextCompat
import android.widget.ImageButton
import androidx.core.graphics.drawable.DrawableCompat

class ResultsActivity : Activity() {
    private lateinit var peliculasList: List<Pelicula>
    private lateinit var peliculasRecientesList: List<Pelicula>


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_results)

        val backButton = findViewById<ImageButton>(R.id.backButton)
        backButton.setOnClickListener {
           finish()
        }

        val button = findViewById<Button>(R.id.button)
        button.setOnClickListener{
            finish()
        }


        peliculasList = readJSONfromDevice()
        peliculasRecientesList = readJSONfromDevice(ultimas = true)
        // Se invierte el orden de las películas recientes
        peliculasRecientesList = peliculasRecientesList.reversed()
        if (intent.hasExtra("MOVIE_SEARCH")) {
            if (!intent.hasExtra("USER_INPUT") ) {
                showMessage("No se encontraron resultados")
                return
            }

            if (peliculasList.isNotEmpty() && peliculasList[0].nombre == "Error") {
                handleFileError()
                return
            }

            val userInput = intent.getStringExtra("USER_INPUT")
            if (userInput == null || userInput == "") {
                // Mostrar todas las películas
                displayAllMoviesSeries()
                return
            } else if (userInput == "Peliculas" || userInput == "peliculas") {
                displayAllMovies()
                return
            } else if (userInput == "Series" || userInput == "series") {
                displayAllSeries()
                return
            }

            val realName = intent.getBooleanExtra("REAL_NAME", false)

            val filteredPeliculas = filterPeliculas(userInput, realName)

            if (filteredPeliculas.isEmpty()) {
                showMessage("No se encontraron resultados para '$userInput'")
                return
            }

            displayResults(filteredPeliculas, userInput)
        }
        else if (intent.hasExtra("ACTOR_NAME")) {
            val actorName = intent.getStringExtra("ACTOR_NAME")
            if (actorName == null || actorName == "") {
                // Mostrar todos los actores
                displayButtonsActores()
                return
            }
            var filteredPeliculasActor: List<ActorPelicula>


            if (intent.hasExtra("REAL_ACTOR_NAME")) 
                filteredPeliculasActor= filterPeliculasByActorNameEquals(actorName)
            else
                 filteredPeliculasActor = filterPeliculasByActorName(actorName)


            if (filteredPeliculasActor.isEmpty()) {
                showMessage("Estos son los resultados de la búsqueda de '$actorName'")
                return
            }

            val messageTxt = findViewById<TextView>(R.id.message)
            messageTxt.text = "Peliculas: " + filteredPeliculasActor.size
            messageTxt.visibility = TextView.VISIBLE
            displayActorDetails(filteredPeliculasActor, actorName)

        } else if (intent.hasExtra("RECENT_MOVIES")) {
            if (peliculasRecientesList.isEmpty()) {
                showMessage("No se encontraron resultados")
                return
            }
            displayAllRecentMovies()
        } else {
            showMessage("No se encontraron resultados")
        }
    }

    private fun readJSONfromDevice(ultimas: Boolean = false): List<Pelicula> {
        val filename = "peliculas.json"
        val file = File(getExternalFilesDir(null), filename)
        val text = file.readText()
        val peliculasList: MutableList<Pelicula> = mutableListOf()
        var peliculas = JSONObject(text).getJSONArray("peliculas")
        if (ultimas)
            peliculas = JSONObject(text).getJSONArray("ultimas_peliculas")
        for (i in 0 until peliculas.length()) {
            val pelicula = peliculas.getJSONObject(i)
            val nombre = pelicula.getString("nombre")
            val year = pelicula.getInt("año")
            val actoresArray = pelicula.getJSONArray("actores")
            val actoresList = mutableListOf<Actor>()
            for (j in 0 until actoresArray.length()) {
                val actor = actoresArray.getJSONObject(j)
                val actorOriginal = actor.getString("actor_original")
                val actorDoblaje = actor.getString("actor_doblaje")
                val personaje = actor.getString("personaje")
                actoresList.add(Actor(actorOriginal, actorDoblaje, personaje))
            }
            peliculasList.add(Pelicula(nombre, year, actoresList))
        }

        return peliculasList
    }

    private fun filterPeliculas(userInput: String, realName: Boolean): List<Pelicula> {
        return if (realName) {
            peliculasList.filter { pelicula ->
                pelicula.nombre.equals(userInput, ignoreCase = true)
            }
        } else {
            peliculasList.filter { pelicula ->
                pelicula.nombre.replace("_", " ").contains(userInput, ignoreCase = true)
            }
        }
    }

    private fun displayAllRecentMovies() {
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        tableLayout.visibility = TableLayout.VISIBLE
        tableLayout.removeAllViews()
        showMessage("Se encontraron ${peliculasRecientesList.size} resultados. Por favor, elija uno.")
        displayButtons(peliculasRecientesList)
    }

    private fun displayAllMovies() {
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        tableLayout.visibility = TableLayout.VISIBLE
        tableLayout.removeAllViews()
        var onlyPeliculasList: List<Pelicula> = peliculasList
        onlyPeliculasList = onlyPeliculasList.filter { pelicula ->
            !pelicula.nombre.contains("TEMPORADA", ignoreCase = true)
        }
        showMessage("Se encontraron ${onlyPeliculasList.size} resultados. Por favor, elija uno.")
        displayButtons(onlyPeliculasList)
    }

    private fun displayAllSeries(){
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        tableLayout.visibility = TableLayout.VISIBLE
        tableLayout.removeAllViews()
        var onlySeriesList: List<Pelicula> = peliculasList
        onlySeriesList = onlySeriesList.filter { pelicula ->
            pelicula.nombre.contains("TEMPORADA", ignoreCase = true)
        }
        showMessage("Se encontraron ${onlySeriesList.size} resultados. Por favor, elija uno.")
        displayButtons(onlySeriesList)
    }

    private fun displayAllMoviesSeries() {
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        tableLayout.visibility = TableLayout.VISIBLE
        tableLayout.removeAllViews()
        showMessage("Se encontraron ${peliculasList.size} resultados. Por favor, elija uno.")
        displayButtons(peliculasList)
    }

    private fun compareLengthStrings(s1: String, s2: String, s3: String): String{
        return when {
            s1.length >= s2.length && s1.length >= s3.length -> s1
            s2.length >= s1.length && s2.length >= s3.length -> s2
            else -> s3
        }
    }

    private fun displayResults(filteredPeliculas: List<Pelicula>, userInput: String) {
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        tableLayout.visibility = TableLayout.VISIBLE
        tableLayout.removeAllViews()

        if (filteredPeliculas.size > 1) {
            showMessage("Se encontraron ${filteredPeliculas.size} resultados para '$userInput'. Por favor, elija uno.")
            displayButtons(filteredPeliculas)
        } else {
            displayPeliculaDetails(filteredPeliculas[0])
        }

        val button = findViewById<Button>(R.id.button)
        button.setOnClickListener {
            finish()
        }
    }

    private fun displayActorDetails(filteredPeliculasActor: List<ActorPelicula>, actorName: String) {
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        val messageTextView = findViewById<TextView>(R.id.message)
        tableLayout.visibility = TableLayout.VISIBLE
        tableLayout.removeAllViews()
        var actorNameFormatted = actorName.split(", ").reversed().joinToString(" ") { it.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString()}}
        messageTextView.visibility = TextView.VISIBLE
        messageTextView.text = "$actorNameFormatted. Número de películas: ${filteredPeliculasActor.size}"
        var index = 0
        for (pel in filteredPeliculasActor) {
            val row = TableRow(this)
            row.isBaselineAligned = false
            row.layoutParams = TableRow.LayoutParams(
                TableRow.LayoutParams.WRAP_CONTENT,
                TableRow.LayoutParams.WRAP_CONTENT
            )
            row.background = resources.getDrawable(R.drawable.table_pelicula, null)

            val cellMovieName = TextView(this)
            cellMovieName.text = pel.pelicula.replace("_", " ")
            cellMovieName.textSize = 14f 
            cellMovieName.setTypeface(null, android.graphics.Typeface.ITALIC)
            cellMovieName.gravity = android.view.Gravity.CENTER_VERTICAL
            cellMovieName.setPadding(8,8,8,8)
            cellMovieName.layoutParams = TableRow.LayoutParams(
                0,
                TableRow.LayoutParams.WRAP_CONTENT,
                1.2f
            )
            row.addView(cellMovieName)

            val cellYear = TextView(this)
            cellYear.text = pel.año.toString()
            cellYear.textSize = 14f 
            cellYear.setTypeface(null, android.graphics.Typeface.BOLD)
            cellYear.gravity = android.view.Gravity.CENTER
            cellYear.setPadding(8,8,8,8)
            cellYear.layoutParams = TableRow.LayoutParams(
                0,
                TableRow.LayoutParams.WRAP_CONTENT,
                0.75f
            ).apply {
                setMargins(10, 0, 10, 0)
            }
            row.addView(cellYear)

            val cellPersonaje = TextView(this)
            cellPersonaje.text = pel.personaje
            cellPersonaje.textSize = 14f 
            cellPersonaje.setTypeface(null, android.graphics.Typeface.NORMAL)
            cellPersonaje.gravity = android.view.Gravity.CENTER_VERTICAL
            cellPersonaje.setPadding(8,8,8,8)
            cellPersonaje.layoutParams = TableRow.LayoutParams(
                0,
                TableRow.LayoutParams.WRAP_CONTENT,
                1.2f
            )
            row.addView(cellPersonaje)

            if (index % 2 == 0) {
                row.setBackgroundColor(ContextCompat.getColor(this, R.color.even_row_color))
            } else {
                row.setBackgroundColor(ContextCompat.getColor(this, R.color.odd_row_color))
            }

            tableLayout.addView(row)
            index++
        }
    }

    private fun displayButtons(filteredPeliculas: List<Pelicula>) {
        val buttonContainer = findViewById<TableLayout>(R.id.buttonContainer)
        var index = 0
        for (pelicula in filteredPeliculas) {
            val button = Button(this)
            button.text = pelicula.nombre.replace("_", " ")
            button.textSize = 14f
            button.setTextColor(ContextCompat.getColor(this, R.color.white))
            val drawable = ContextCompat.getDrawable(this, R.drawable.rounded_button)?.mutate()
            val wrappedDrawable = DrawableCompat.wrap(drawable!!) // Hacerlo "tintable"

            // Cambiar el color dinámicamente según la posición
            when (index % 4) {
                0 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color1))
                1 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color2))
                2 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color3))
                3 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color4))
            }

            // Aplicar el drawable tintado al botón
            button.background = wrappedDrawable
            val layoutParams = TableLayout.LayoutParams(
                TableLayout.LayoutParams.WRAP_CONTENT,
                TableLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 10, 0, 10)
            }
            button.layoutParams = layoutParams
            button.setOnClickListener {
                val intent = Intent(this, ResultsActivity::class.java)
                intent.putExtra("USER_INPUT", pelicula.nombre)
                intent.putExtra("MOVIE_SEARCH", true)
                intent.putExtra("REAL_NAME", true)
                startActivity(intent)
            }
            buttonContainer.addView(button)
            index++
        }
    }

    private fun displayButtonsActores() {
        val buttonContainer = findViewById<TableLayout>(R.id.buttonContainer)
        var index = 0
        // Obtener una lista de todos los actores de doble de todas las películas, unicos
        val actoresSet = mutableSetOf<String>()
        for (pelicula in peliculasList) {
            for (actor in pelicula.actores) {
                if (!actoresSet.contains(actor.actorDoblaje))
                    actoresSet.add(actor.actorDoblaje)
            }
        }


        for (nombre in actoresSet) {
            val button = Button(this)
            button.text = nombre.split(", ").reversed().joinToString(" ") { it.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString()}}
            button.textSize = 14f
            button.setTextColor(ContextCompat.getColor(this, R.color.white))
            val drawable = ContextCompat.getDrawable(this, R.drawable.rounded_button)?.mutate()
            val wrappedDrawable = DrawableCompat.wrap(drawable!!) // Hacerlo "tintable"

            // Cambiar el color dinámicamente según la posición
            when (index % 4) {
                0 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color1))
                1 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color2))
                2 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color3))
                3 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color4))
            }

            // Aplicar el drawable tintado al botón
            button.background = wrappedDrawable
            val layoutParams = TableLayout.LayoutParams(
                TableLayout.LayoutParams.WRAP_CONTENT,
                TableLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 10, 0, 10)
            }
            button.layoutParams = layoutParams
            button.setOnClickListener {
                val intent = Intent(this, ResultsActivity::class.java)
                intent.putExtra("ACTOR_NAME", nombre)
                intent.putExtra("REAL_ACTOR_NAME", true)
                startActivity(intent)
            }
            buttonContainer.addView(button)
            index++
        }
    }

    private fun displayPeliculaDetails(pelicula: Pelicula) {
        val tableLayout = findViewById<TableLayout>(R.id.tableLayout)
        val messageTextView = findViewById<TextView>(R.id.message)
        messageTextView.visibility = TextView.VISIBLE
        messageTextView.text = "Resultados de ${pelicula.nombre.replace("_", " ")} (${pelicula.año})"
        var index = 0
        for (actor in pelicula.actores) {
            val row = TableRow(this)
            row.isBaselineAligned = false
            row.layoutParams = TableRow.LayoutParams(
                TableRow.LayoutParams.WRAP_CONTENT,
                TableRow.LayoutParams.WRAP_CONTENT
            )
            row.background = resources.getDrawable(R.drawable.table_pelicula, null)

            // Vemos cual es la cadena más larga
            var mayor = compareLengthStrings(actor.actorOriginal, actor.actorDoblaje, actor.personaje)
            var height = 150
            if (mayor.length in 14..19) {
                height = 175
            }else if (mayor.length > 19) {
                height = 200
            }

            val cellActorOriginal = TextView(this)
            cellActorOriginal.text = actor.actorOriginal
            cellActorOriginal.textSize = 14f 
            cellActorOriginal.setTypeface(null, android.graphics.Typeface.ITALIC)
            cellActorOriginal.layoutParams = TableRow.LayoutParams(
                0,
                height,
                1.2f
            )
            cellActorOriginal.gravity = android.view.Gravity.CENTER_VERTICAL
            cellActorOriginal.setPadding(8,8,8,8)
            row.addView(cellActorOriginal)

            val cellActorDoblaje = Button(this)
            cellActorDoblaje.text = actor.actorDoblaje
            cellActorDoblaje.textSize = 14f 
            cellActorDoblaje.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent))
            cellActorDoblaje.setTypeface(null, android.graphics.Typeface.BOLD)
            cellActorDoblaje.gravity = android.view.Gravity.CENTER
            cellActorDoblaje.setPadding(8,8,8,8)
            cellActorDoblaje.layoutParams = TableRow.LayoutParams(
                0,
                height,
                1.2f
            ).apply {
                setMargins(10, 0, 10, 0)
            }
            cellActorDoblaje.setOnClickListener {
                val intent = Intent(this, ResultsActivity::class.java)
                intent.putExtra("ACTOR_NAME", actor.actorDoblaje)
                intent.putExtra("REAL_ACTOR_NAME", true)
                startActivity(intent)
            }
            row.addView(cellActorDoblaje)

            val cellPersonaje = TextView(this)
            cellPersonaje.text = actor.personaje
            cellPersonaje.textSize = 14f 
            cellPersonaje.setTypeface(null, android.graphics.Typeface.NORMAL)
            cellPersonaje.gravity = android.view.Gravity.CENTER_VERTICAL
            cellPersonaje.setPadding(8,8,8,8)
            cellPersonaje.layoutParams = TableRow.LayoutParams(
                0,
                height,
                1.2f
            )
            row.addView(cellPersonaje)

            if (index % 2 == 0) {
                row.setBackgroundColor(ContextCompat.getColor(this, R.color.even_row_color))
            } else {
                row.setBackgroundColor(ContextCompat.getColor(this, R.color.odd_row_color))
            }

            tableLayout.addView(row)
            index++
        }
    }

    private fun showMessage(message: String) {
        val messageTextView = findViewById<TextView>(R.id.message)
        messageTextView.visibility = TextView.VISIBLE
        messageTextView.text = message
    }

    private fun handleFileError() {
        val messageTextView = findViewById<TextView>(R.id.message)
        messageTextView.visibility = TextView.VISIBLE
        messageTextView.text = "No se pudo leer el archivo 'peliculas.json'. Se va a crear uno nuevo. Reemplace el archivo con uno con contenido válido." +
                "El archivo se encuentra en la siguiente ruta: ${getExternalFilesDir(null)}/peliculas.json"

        val fileToDelete = File(filesDir, "peliculas.json")
        if (fileToDelete.exists()) {
            fileToDelete.delete()
        }

        val file = File(getExternalFilesDir(null), "peliculas.json")
        file.writeText("{ \"peliculas\": [] }")

        messageTextView.text = "Ahora el archivo se encuentra en la siguiente ruta:${getExternalFilesDir(null)}/peliculas.json"
    }

    private fun substring(input: String, target: String): Boolean {
        return target.contains(input, ignoreCase = false)
    }

    private fun filterPeliculasByActorName(actorName: String): List<ActorPelicula> {
        println("Entro en fliter 1")
        val actorNameUpper = actorName.uppercase()
        val listaPeliculas = peliculasList

        // Actores que contienen el input (normalizados)
        val actoresCoincidentes = mutableSetOf<String>()
        for (pelicula in listaPeliculas) {
            for (actor in pelicula.actores) {
                val nombreActor = actor.actorDoblaje.uppercase()
                if (substring(actorNameUpper, nombreActor)) {
                    actoresCoincidentes.add(actor.actorDoblaje)
                }
            }
        }

        // Si hay más de un actor con el mismo nombre (coincidencias), mostrar botones para elegir
        if (actoresCoincidentes.size > 1) {
            val buttonContainer = findViewById<TableLayout>(R.id.buttonContainer)
            buttonContainer.removeAllViews()
            val messageTextView = findViewById<TextView>(R.id.message)
            messageTextView.visibility = TextView.VISIBLE
            messageTextView.text = "Se encontraron ${actoresCoincidentes.size} actores. Elija uno."

            var index = 0
            for (nombre in actoresCoincidentes) {
                val button = Button(this)
                button.text = nombre.uppercase()
                button.textSize = 14f
                button.setTextColor(ContextCompat.getColor(this, R.color.white))
                val drawable = ContextCompat.getDrawable(this, R.drawable.rounded_button)?.mutate()
                val wrappedDrawable = DrawableCompat.wrap(drawable!!)
                when (index % 4) {
                    0 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color1))
                    1 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color2))
                    2 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color3))
                    3 -> DrawableCompat.setTint(wrappedDrawable, ContextCompat.getColor(this, R.color.color4))
                }
                button.background = wrappedDrawable
                button.layoutParams = TableLayout.LayoutParams(
                    TableLayout.LayoutParams.WRAP_CONTENT,
                    TableLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 10, 0, 10) }
                button.setOnClickListener {
                    val intent = Intent(this, ResultsActivity::class.java)
                    intent.putExtra("ACTOR_NAME", nombre)
                    intent.putExtra("REAL_ACTOR_NAME", true)
                    intent.putExtra("ACTORES_COINCIDENTES", true)
                    startActivity(intent)
                }
                buttonContainer.addView(button)
                index++
            }

            // No devolvemos lista para que no se muestren detalles todavía
            return emptyList()
        }
        else{
            // Un solo actor coincidente: devolver sus películas
            val actorPeliculas = mutableListOf<ActorPelicula>()
            val nombreUnico = actoresCoincidentes.firstOrNull()
            if (nombreUnico != null) {
                for (pelicula in listaPeliculas) {
                    for (actor in pelicula.actores) {
                        if (actor.actorDoblaje.equals(nombreUnico, ignoreCase = true)) {
                            actorPeliculas.add(ActorPelicula(pelicula.nombre, pelicula.año, actor.personaje))
                        }
                    }
                }
            }
            return actorPeliculas
        }
    }

    private fun filterPeliculasByActorNameEquals(actorName: String?): List<ActorPelicula> {
        if (actorName == null) {
            return emptyList()
        }
        val actorNameUpper = actorName.uppercase()
        val actorPeliculas = mutableListOf<ActorPelicula>()
        val listaPeliculas = peliculasList
        for (pelicula in listaPeliculas) {
            for (actor in pelicula.actores) {
                if (actor.actorDoblaje.equals(actorNameUpper, ignoreCase = false)) {
                    actorPeliculas.add(ActorPelicula(pelicula.nombre, pelicula.año, actor.personaje))
                }
            }
        }
        return actorPeliculas
    }
}


data class Pelicula(val nombre: String, val año: Int, val actores: List<Actor>)
data class Actor(val actorOriginal: String, val actorDoblaje: String, val personaje: String)
data class ActorPelicula(val pelicula: String, val año: Int, val personaje: String)

