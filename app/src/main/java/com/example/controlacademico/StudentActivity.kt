//ESTUDIANTE, panel de estudiante
package com.example.controlacademico

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StudentActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tvWelcome = findViewById<TextView>(R.id.tvWelcomeStudent)
        
        // Obtener el nombre del alumno desde Firestore
        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("users").document(userId).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val name = document.getString("name") ?: "Estudiante"
                        tvWelcome.text = "Bienvenido, $name"
                    }
                }
        }

        findViewById<Button>(R.id.btnGenerateQR).setOnClickListener {
            startActivity(Intent(this, QRCodeActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewAttendance).setOnClickListener {
            startActivity(Intent(this, ViewAttendanceActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewGrades).setOnClickListener {
            startActivity(Intent(this, ViewGradesActivity::class.java))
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
}
