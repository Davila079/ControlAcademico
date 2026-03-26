// ESTUDIANTE, ver calificaciones
package com.example.controlacademico

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class ViewGradesActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: GradesAdapter
    private val gradesList = mutableListOf<Pair<Grade, String>>() // Grade and Subject Name

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_grades)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val rvGrades = findViewById<RecyclerView>(R.id.rvGrades)
        adapter = GradesAdapter(gradesList)
        rvGrades.adapter = adapter

        loadGrades()
    }

    private fun loadGrades() {
        val userId = auth.currentUser?.uid ?: return
        
        db.collection("grades").whereEqualTo("studentId", userId)
            .get()
            .addOnSuccessListener { result ->
                gradesList.clear()
                if (result.isEmpty) {
                    Toast.makeText(this, "No tienes calificaciones registradas", Toast.LENGTH_SHORT).show()
                }
                
                var loadedCount = 0
                for (document in result) {
                    val grade = document.toObject(Grade::class.java)
                    // Fetch subject name for each grade
                    db.collection("subjects").document(grade.subjectId).get()
                        .addOnSuccessListener { subjectDoc ->
                            val subjectName = subjectDoc.getString("name") ?: "Materia desconocida"
                            gradesList.add(Pair(grade, subjectName))
                            loadedCount++
                            if (loadedCount == result.size()) {
                                adapter.notifyDataSetChanged()
                            }
                        }
                }
            }
    }

    class GradesAdapter(private val items: List<Pair<Grade, String>>) : 
        RecyclerView.Adapter<GradesAdapter.ViewHolder>() {

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvSubject: TextView = v.findViewById(R.id.tvSubjectName)
            val tvDate: TextView = v.findViewById(R.id.tvGradeDate)
            val tvScore: TextView = v.findViewById(R.id.tvGradeScore)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_grade, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val (grade, subjectName) = items[position]
            holder.tvSubject.text = subjectName
            holder.tvScore.text = grade.score.toString()
            
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            holder.tvDate.text = "Fecha: ${sdf.format(grade.date)}"
        }

        override fun getItemCount(): Int = items.size
    }
}
