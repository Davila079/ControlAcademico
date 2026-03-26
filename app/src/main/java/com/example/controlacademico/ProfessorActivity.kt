//PROFESOR, panel de profesor
package com.example.controlacademico

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.integration.android.IntentIntegrator
import java.util.Date

class ProfessorActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_professor)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tvWelcome = findViewById<TextView>(R.id.tvWelcomeProfessor)
        
        // Obtener el nombre del profesor desde Firestore
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val name = document.getString("name") ?: "Profesor"
                        tvWelcome.text = "Bienvenido, $name"
                    }
                }
        }

        findViewById<Button>(R.id.btnScanQR).setOnClickListener {
            val integrator = IntentIntegrator(this)
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            integrator.setPrompt("Escanea el QR del Alumno")
            integrator.setCameraId(0)
            integrator.setBeepEnabled(true)
            integrator.setBarcodeImageEnabled(true)
            integrator.initiateScan()
        }

        findViewById<Button>(R.id.btnViewAttendance).setOnClickListener {
            startActivity(Intent(this, ViewAttendanceActivity::class.java))
        }

        findViewById<Button>(R.id.btnAssignGrades).setOnClickListener {
            startActivity(Intent(this, AssignGradesActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewSchedule).setOnClickListener {
            startActivity(Intent(this, ViewScheduleActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            val sharedPreferences = getSharedPreferences("ControlAcademico", Context.MODE_PRIVATE)
            sharedPreferences.edit().clear().apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
        if (result != null) {
            if (result.contents == null) {
                Toast.makeText(this, "Escaneo cancelado", Toast.LENGTH_SHORT).show()
            } else {
                val studentId = result.contents
                loadSubjectsForAttendance(studentId)
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    private fun loadSubjectsForAttendance(studentId: String) {
        val teacherId = auth.currentUser?.uid ?: return
        db.collection("subjects")
            .whereEqualTo("teacherId", teacherId)
            .whereArrayContains("studentIds", studentId)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    Toast.makeText(this, "El alumno no está inscrito en ninguna de tus materias.", Toast.LENGTH_SHORT).show()
                } else {
                    val documents = result.documents
                    if (documents.size == 1) {
                        recordAttendance(studentId, documents[0].id)
                    } else {
                        val subjects = documents.map { it.toObject(Subject::class.java)!! }
                        val subjectNames = subjects.map { it.name }.toTypedArray()
                        
                        AlertDialog.Builder(this)
                            .setTitle("Seleccionar Materia")
                            .setItems(subjectNames) { _, which ->
                                recordAttendance(studentId, subjects[which].id)
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar materias.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun recordAttendance(studentId: String, subjectId: String) {
        val attendance = Attendance(
            studentId = studentId,
            subjectId = subjectId,
            date = Date(),
            status = "Asistió"
        )

        db.collection("attendance")
            .add(attendance)
            .addOnSuccessListener {
                Toast.makeText(this, "Asistencia registrada con éxito", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al registrar asistencia", Toast.LENGTH_SHORT).show()
            }
    }
}
