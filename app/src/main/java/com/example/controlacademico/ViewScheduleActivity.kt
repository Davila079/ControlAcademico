// PROFESOR, ESTUDIANTE, ver horario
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

class ViewScheduleActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: ScheduleAdapter
    private val scheduleList = mutableListOf<Triple<Subject, String, String>>() // Subject, Teacher Name, User Role

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_schedule)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val rvSchedule = findViewById<RecyclerView>(R.id.rvSchedule)
        adapter = ScheduleAdapter(scheduleList)
        rvSchedule.adapter = adapter

        loadUserAndSchedule()
    }

    private fun loadUserAndSchedule() {
        val userId = auth.currentUser?.uid ?: return
        
        db.collection("users").document(userId).get()
            .addOnSuccessListener { userDoc ->
                val role = userDoc.getString("role") ?: "Alumno"
                if (role == "Profesor") {
                    loadProfessorSchedule(userId)
                } else {
                    loadStudentSchedule(userId)
                }
            }
    }

    private fun loadProfessorSchedule(teacherId: String) {
        db.collection("subjects").whereEqualTo("teacherId", teacherId)
            .get()
            .addOnSuccessListener { result ->
                processSubjects(result)
            }
    }

    private fun loadStudentSchedule(studentId: String) {
        db.collection("subjects").whereArrayContains("studentIds", studentId)
            .get()
            .addOnSuccessListener { result ->
                processSubjects(result)
            }
    }

    private fun processSubjects(result: com.google.firebase.firestore.QuerySnapshot) {
        scheduleList.clear()
        if (result.isEmpty) {
            Toast.makeText(this, "No hay materias registradas", Toast.LENGTH_SHORT).show()
            adapter.notifyDataSetChanged()
            return
        }

        var loadedCount = 0
        for (document in result) {
            val subject = document.toObject(Subject::class.java)
            db.collection("users").document(subject.teacherId).get()
                .addOnSuccessListener { teacherDoc ->
                    val teacherName = teacherDoc.getString("name") ?: "Profesor desconocido"
                    scheduleList.add(Triple(subject, teacherName, ""))
                    loadedCount++
                    if (loadedCount == result.size()) {
                        // Sort by day if needed (optional)
                        adapter.notifyDataSetChanged()
                    }
                }
        }
    }

    class ScheduleAdapter(private val items: List<Triple<Subject, String, String>>) : 
        RecyclerView.Adapter<ScheduleAdapter.ViewHolder>() {

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvName: TextView = v.findViewById(R.id.tvSubjectName)
            val tvDays: TextView = v.findViewById(R.id.tvScheduleDays)
            val tvTime: TextView = v.findViewById(R.id.tvScheduleTime)
            val tvTeacher: TextView = v.findViewById(R.id.tvTeacherName)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_schedule, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val (subject, teacherName, _) = items[position]
            holder.tvName.text = subject.name
            holder.tvDays.text = subject.days.joinToString(", ")
            holder.tvTime.text = "${subject.startTime} - ${subject.endTime}"
            holder.tvTeacher.text = "Profesor: $teacherName"
        }

        override fun getItemCount(): Int = items.size
    }
}
