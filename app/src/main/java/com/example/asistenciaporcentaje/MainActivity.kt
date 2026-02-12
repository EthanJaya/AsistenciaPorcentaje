package com.example.asistenciaporcentaje

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase

class MainActivity : AppCompatActivity() {


    private val ref = FirebaseDatabase.getInstance().getReference("asistencias")

    private lateinit var etCurso: EditText
    private lateinit var etMateria: EditText
    private lateinit var etDias: EditText
    private lateinit var tvResultados: TextView

    private val diasSemana = 5.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etCurso = findViewById(R.id.etCurso)
        etMateria = findViewById(R.id.etMateria)
        etDias = findViewById(R.id.etDias)
        tvResultados = findViewById(R.id.tvResultados)

        findViewById<Button>(R.id.btnGuardarMostrar).setOnClickListener { guardarYMostrar() }
        findViewById<Button>(R.id.btnVerTodas).setOnClickListener { verTodas() }
    }

    private fun guardarYMostrar() {
        val curso = etCurso.text.toString().trim()
        val materia = etMateria.text.toString().trim()
        val dias = etDias.text.toString().toIntOrNull()

        if (curso.isEmpty()) {
            toast("Escribe el curso")
            return
        }
        if (materia.isEmpty()) {
            toast("Escribe la materia")
            return
        }
        if (dias == null) {
            toast("Escribe los días (0 a 5)")
            return
        }
        if (dias !in 0..5) {
            toast("Los días deben ser entre 0 y 5")
            return
        }

        val porcentaje = (dias / diasSemana) * 100.0
        val data = mapOf(
            "curso" to curso,
            "materia" to materia,
            "dias_asistidos" to dias,
            "dias_semana" to 5,
            "porcentaje_semanal" to porcentaje,
            "timestamp" to System.currentTimeMillis()
        )


        val cursoKey = keySafe(curso)
        val materiaKey = keySafe(materia)

        // Guarda/actualiza la materia dentro del curso
        ref.child(cursoKey).child(materiaKey).setValue(data)
            .addOnSuccessListener {
                tvResultados.text =
                    "Guardado en Firebase\n" +
                            "Curso: $curso\n" +
                            "Materia: $materia\n" +
                            "Días asistidos: $dias / 5\n" +
                            "Porcentaje semanal: ${"%.2f".format(porcentaje)}%"
            }
            .addOnFailureListener { e ->
                tvResultados.text = "Error al guardar: ${e.message}"
            }
    }

    private fun verTodas() {
        val curso = etCurso.text.toString().trim()

        if (curso.isNotEmpty()) {
            // Listar materias SOLO del curso escrito
            val cursoKey = keySafe(curso)
            ref.child(cursoKey).get()
                .addOnSuccessListener { snapshot ->
                    if (!snapshot.exists()) {
                        tvResultados.text = "No hay materias guardadas para el curso: $curso"
                        return@addOnSuccessListener
                    }

                    val sb = StringBuilder()
                    sb.append("Materias guardadas en: $curso\n\n")

                    for (materiaNode in snapshot.children) {
                        val materia = materiaNode.child("materia").value?.toString() ?: materiaNode.key
                        val dias = materiaNode.child("dias_asistidos").value?.toString() ?: "0"
                        val porcentaje = materiaNode.child("porcentaje_semanal").value?.toString() ?: "0"

                        sb.append("• $materia → $dias/5 = ${formatearPorcentaje(porcentaje)}%\n")
                    }

                    tvResultados.text = sb.toString()
                }
                .addOnFailureListener { e ->
                    tvResultados.text = "Error al leer: ${e.message}"
                }

        } else {
            // Si NO escribió curso: listar TODO lo guardado en BD
            ref.get()
                .addOnSuccessListener { snapshot ->
                    if (!snapshot.exists()) {
                        tvResultados.text = "No hay datos en la BD"
                        return@addOnSuccessListener
                    }

                    val sb = StringBuilder()
                    sb.append("Todos los cursos y materias:\n\n")

                    for (cursoNode in snapshot.children) {
                        val cursoNombre = cursoNode.children.firstOrNull()
                            ?.child("curso")?.value?.toString() ?: cursoNode.key

                        sb.append("Curso: $cursoNombre\n")

                        for (materiaNode in cursoNode.children) {
                            val materia = materiaNode.child("materia").value?.toString() ?: materiaNode.key
                            val dias = materiaNode.child("dias_asistidos").value?.toString() ?: "0"
                            val porcentaje = materiaNode.child("porcentaje_semanal").value?.toString() ?: "0"

                            sb.append("   - $materia → $dias/5 = ${formatearPorcentaje(porcentaje)}%\n")
                        }
                        sb.append("\n")
                    }

                    tvResultados.text = sb.toString()
                }
                .addOnFailureListener { e ->
                    tvResultados.text = "Error al leer: ${e.message}"
                }
        }
    }

    private fun keySafe(text: String): String {
        return text
            .replace(".", "_")
            .replace("#", "_")
            .replace("$", "_")
            .replace("[", "_")
            .replace("]", "_")
            .replace("/", "_")
            .trim()
    }

    private fun formatearPorcentaje(valor: String): String {
        return valor.toDoubleOrNull()?.let { "%.2f".format(it) } ?: valor
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
