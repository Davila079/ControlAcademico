//PROFESOR, asignar notas
package com.example.controlacademico

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class AssignGradesActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: StudentGradeAdapter
    private val studentsList = mutableListOf<User>()
    private val subjectsList = mutableListOf<Subject>()
    private var selectedSubjectId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assign_grades)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val spinnerSubjects = findViewById<Spinner>(R.id.spinnerSubjects)
        val rvStudents = findViewById<RecyclerView>(R.id.rvStudentsToGrade)
        
        adapter = StudentGradeAdapter(studentsList) { student, score ->
            saveGrade(student.uid, score)
        }
        rvStudents.adapter = adapter

        loadProfessorSubjects(spinnerSubjects)

        spinnerSubjects.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedSubjectId = subjectsList[position].id
                loadStudentsForSubject(subjectsList[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadProfessorSubjects(spinner: Spinner) {
        val teacherId = auth.currentUser?.uid ?: return
        db.collection("subjects").whereEqualTo("teacherId", teacherId)
            .get()
            .addOnSuccessListener { result ->
                subjectsList.clear()
                val subjectNames = mutableListOf<String>()
                for (doc in result) {
                    val subject = doc.toObject(Subject::class.java)
                    subjectsList.add(subject)
                    subjectNames.add(subject.name)
                }
                val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, subjectNames)
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = spinnerAdapter
            }
    }

    private fun loadStudentsForSubject(subject: Subject) {
        if (subject.studentIds.isEmpty()) {
            studentsList.clear()
            adapter.notifyDataSetChanged()
            Toast.makeText(this, "No hay alumnos inscritos en esta materia", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("users").whereIn("uid", subject.studentIds)
            .get()
            .addOnSuccessListener { result ->
                studentsList.clear()
                for (doc in result) {
                    studentsList.add(doc.toObject(User::class.java))
                }
                adapter.notifyDataSetChanged()
            }
    }

    private fun saveGrade(studentId: String, score: Double) {
        val subjectId = selectedSubjectId ?: return
        val grade = Grade(studentId, subjectId, score, Date())
        
        // Usar un ID compuesto para que cada alumno tenga una única nota por materia
        val gradeId = "${studentId}_${subjectId}"
        
        db.collection("grades").document(gradeId).set(grade)
            .addOnSuccessListener {
                Toast.makeText(this, "Calificación guardada correctamente", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al guardar la calificación", Toast.LENGTH_SHORT).show()
            }
    }

    class StudentGradeAdapter(
        private val students: List<User>,
        private val onSaveClick: (User, Double) -> Unit
    ) : RecyclerView.Adapter<StudentGradeAdapter.ViewHolder>() {

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvName: TextView = v.findViewById(R.id.tvStudentName)
            val etGrade: TextInputEditText = v.findViewById(R.id.etGrade)
            val btnSave: Button = v.findViewById(R.id.btnSaveGrade)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_student_grade, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val student = students[position]
            holder.tvName.text = student.name
            
            holder.btnSave.setOnClickListener {
                val scoreStr = holder.etGrade.text.toString()
                if (scoreStr.isNotEmpty()) {
                    val score = scoreStr.toDoubleOrNull()
                    if (score != null) {
                        onSaveClick(student, score)
                    } else {
                        Toast.makeText(holder.itemView.context, "Ingresa un número válido", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(holder.itemView.context, "Ingresa una nota", Toast.LENGTH_SHORT).show()
                }
            }
        }

        override fun getItemCount(): Int = students.size
    }
}
