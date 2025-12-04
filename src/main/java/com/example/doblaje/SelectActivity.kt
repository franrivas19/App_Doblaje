package com.example.doblaje

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TableLayout
import org.json.JSONObject
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import java.io.File

class SelectActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_select)

        val addMovie = intent.getBooleanExtra("ADD_MOVIE", false)
        val errorMessage = intent.getStringExtra("ERROR_MESSAGE")
        val start = intent.getBooleanExtra("START", false)

        if(!addMovie) {
            if (errorMessage != null) {
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
            }
            if (start) {
                Toast.makeText(this, "Bienvenido", Toast.LENGTH_LONG).show()
            } else if (errorMessage != null) {
                Toast.makeText(this, "Error", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "Película añadida correctamente.", Toast.LENGTH_LONG).show()
        }

        

        val buttonContainer = findViewById<LinearLayout>(R.id.buttonContainer)
        val textView = findViewById<TextView>(R.id.message)
        val file = File(this.getExternalFilesDir(null), "peliculas.json")

        if (file.exists() && file.length() > 0) {
            buttonContainer.visibility = View.VISIBLE
            Thread {
                // Leer y convertir el archivo a JSONObject
                val json = JSONObject(file.readText())
                
                // Obtener el arreglo "peliculas"
                var peliculasArray = if (json.has("ultimas_peliculas")) {
                    json.getJSONArray("ultimas_peliculas")
                } else {
                    json.getJSONArray("peliculas")
                }
                var index = 0
                var inicio = 0
                var final = 0
                if (peliculasArray.length() > 4) {
                    inicio = peliculasArray.length() - 4
                    final = peliculasArray.length()
                } else {
                    inicio = 0
                    final = peliculasArray.length()
                }
                
                // Actualizar la interfaz de usuario
                runOnUiThread {
                    if (peliculasArray.length() == 0) {
                        textView.text = "No hay películas disponibles recientemente"
                        peliculasArray = json.getJSONArray("peliculas")
                        inicio = 0
                        final = 0
                    } else {
                        textView.text = "Últimas películas añadidas:"
                    }
                    for (i in inicio until final){
                        val pelicula = peliculasArray.getJSONObject(i)
                        val nombrePelicula = pelicula.getString("nombre")
                        
                        // Crear un botón para cada película
                        val button = Button(this)
                        button.text = nombrePelicula.replace("_", " ")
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
                            val nombreSinGuiones = nombrePelicula.replace("_", " ")
                            intent.putExtra("USER_INPUT", nombreSinGuiones)
                            intent.putExtra("MOVIE_SEARCH", true)
                            intent.putExtra("IS_MOVIE", true)
                            startActivity(intent)
                        }
                        buttonContainer.addView(button)
                        index++
                    }
                }
            }.start()
            val childViews = mutableListOf<View>()
            for (i in 0 until buttonContainer.childCount) {
                childViews.add(buttonContainer.getChildAt(i))
            }
            childViews.reverse()
            buttonContainer.removeAllViews()
            for (view in childViews) {
                buttonContainer.addView(view)
            }
            textView.visibility = View.VISIBLE
        } else {
            buttonContainer.visibility = View.GONE
        }

    
        //val btnSrchSurname = findViewById<ImageButton>(R.id.btnSrchSurname)


        val btnAddMovie = findViewById<ImageButton>(R.id.btnAddMovie)
        val btnQueryMovie = findViewById<ImageButton>(R.id.btnSrchMovie)
        val btnQueryActorByName = findViewById<ImageButton>(R.id.btnQueryActorByName)
        val btnRecentMovie = findViewById<ImageButton>(R.id.btnRecentMovie)

        btnAddMovie.setOnClickListener {
            val intent = Intent(this, AddMovieActivity::class.java)
            startActivity(intent)
        }

        btnQueryMovie.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

         btnQueryActorByName.setOnClickListener {
             val intent = Intent(this, SearchActorActivity::class.java)
             startActivity(intent)
         }

        btnRecentMovie.setOnClickListener {
            val intent = Intent(this, ResultsActivity::class.java)
            intent.putExtra("RECENT_MOVIES", true)
            startActivity(intent)
        }
    }
}