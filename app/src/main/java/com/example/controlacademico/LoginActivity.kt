//TODOS, panel inicio de sesión
package com.example.controlacademico

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvRegister: TextView
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Inicializar vistas
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)
        progressBar = findViewById(R.id.progressBar)

        // Configurar listeners
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                loginUser(email, password)
            } else {
                showError("Por favor llena todos los campos")
            }
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // Verificar sesión guardada
        val sharedPreferences = getSharedPreferences("ControlAcademico", Context.MODE_PRIVATE)
        val savedEmail = sharedPreferences.getString("email", null)
        val savedPassword = sharedPreferences.getString("password", null)

        if (savedEmail != null && savedPassword != null) {
            loginUser(savedEmail, savedPassword)
        }
    }

    private fun loginUser(email: String, password: String) {
        setLoading(true)
        
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    db.collection("users").document(user?.uid ?: "")
                        .get()
                        .addOnSuccessListener { document ->
                            setLoading(false)
                            if (document != null && document.exists()) {
                                // Guardar credenciales solo si el login fue exitoso
                                val sharedPreferences = getSharedPreferences("ControlAcademico", Context.MODE_PRIVATE)
                                sharedPreferences.edit().apply {
                                    putString("email", email)
                                    putString("password", password)
                                    apply()
                                }
                                val role = document.getString("role") ?: "Alumno"
                                navigateToRoleActivity(role)
                            } else {
                                auth.signOut()
                                showDetailedError("Perfil no encontrado", "Tu cuenta de autenticación existe, pero no hay un perfil de usuario asignado.")
                            }
                        }
                        .addOnFailureListener {
                            setLoading(false)
                            showDetailedError("Error de Base de Datos", "No se pudo obtener tu información de perfil.")
                        }
                } else {
                    setLoading(false)
                    // Limpiar credenciales guardadas si falló
                    val sharedPreferences = getSharedPreferences("ControlAcademico", Context.MODE_PRIVATE)
                    sharedPreferences.edit().clear().apply()
                    
                    val errorMessage = when (task.exception?.message) {
                        "The email address is badly formatted." -> "El correo electrónico no tiene un formato válido."
                        "There is no user record corresponding to this identifier. The user may have been deleted." -> "Usuario no registrado."
                        "The password is invalid or the user does not have a password." -> "Contraseña incorrecta."
                        else -> task.exception?.message ?: "Error desconocido"
                    }
                    showDetailedError("Fallo de inicio de sesión", errorMessage)
                }
            }
    }

    private fun setLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !isLoading
        etEmail.isEnabled = !isLoading
        etPassword.isEnabled = !isLoading
    }

    private fun showError(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show()
    }

    private fun showDetailedError(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Aceptar", null)
            .show()
    }

    private fun navigateToRoleActivity(role: String) {
        val intent = when (role) {
            "Administrador" -> Intent(this, AdminActivity::class.java)
            "Profesor" -> Intent(this, ProfessorActivity::class.java)
            else -> Intent(this, StudentActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
