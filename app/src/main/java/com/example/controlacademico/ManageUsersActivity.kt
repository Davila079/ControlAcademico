//ADMINISTRADOR, panel de admin, crear usuarios
package com.example.controlacademico

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class ManageUsersActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: UserAdapter
    private val usersList = mutableListOf<User>()



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_users)

        db = FirebaseFirestore.getInstance()
        val rvUsers = findViewById<RecyclerView>(R.id.rvUsers)
        rvUsers.layoutManager = LinearLayoutManager(this)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            finish() // Use finish() to return to previous activity
        }

        adapter = UserAdapter(usersList) { user ->
            showChangeRoleDialog(user)
        }
        rvUsers.adapter = adapter

        loadUsers()
    }

    private fun loadUsers() {
        db.collection("users")
            .get()
            .addOnSuccessListener { result ->
                usersList.clear()
                for (document in result) {
                    val user = document.toObject(User::class.java)
                    usersList.add(user)
                }
                adapter.updateUsers(usersList)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar usuarios", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showChangeRoleDialog(user: User) {
        val roles = arrayOf("Administrador", "Profesor", "Alumno")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Cambiar rol para ${user.name}")
        builder.setItems(roles) { _, which ->
            val newRole = roles[which]
            updateUserRole(user.uid, newRole)
        }
        builder.show()
    }

    private fun updateUserRole(uid: String, newRole: String) {
        db.collection("users").document(uid)
            .update("role", newRole)
            .addOnSuccessListener {
                Toast.makeText(this, "Rol actualizado a $newRole", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al actualizar rol", Toast.LENGTH_SHORT).show()
            }
    }
}
