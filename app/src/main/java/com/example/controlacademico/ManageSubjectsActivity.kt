// ADMINISTRADOR, crea materias
package com.example.controlacademico

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class ManageSubjectsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: SubjectAdapter
    private val subjectsList = mutableListOf<Subject>()
    private val professorsList = mutableListOf<User>()
    private val professorsMap = mutableMapOf<String, String>()
    
    private val selectedDays = mutableListOf<String>()
    private val days = arrayOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_subjects)

        db = FirebaseFirestore.getInstance()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            finish() // Use finish() to return to previous activity
        }

        val etSubjectName = findViewById<TextInputEditText>(R.id.etSubjectName)
        val etSelectedDays = findViewById<TextInputEditText>(R.id.etSelectedDays)
        val etStartTime = findViewById<TextInputEditText>(R.id.etStartTime)
        val etEndTime = findViewById<TextInputEditText>(R.id.etEndTime)
        val spinnerProfessors = findViewById<Spinner>(R.id.spinnerProfessors)
        val btnCreateSubject = findViewById<Button>(R.id.btnCreateSubject)
        val rvSubjects = findViewById<RecyclerView>(R.id.rvSubjects)

        etSelectedDays.setOnClickListener {
            showDaysPickerDialog(etSelectedDays)
        }

        etStartTime.setOnClickListener { showTimePicker(etStartTime) }
        etEndTime.setOnClickListener { showTimePicker(etEndTime) }

        rvSubjects.layoutManager = LinearLayoutManager(this)
        adapter = SubjectAdapter(subjectsList, professorsMap) { subject ->
            showAssignStudentsDialog(subject)
        }
        rvSubjects.adapter = adapter

        loadProfessors(spinnerProfessors)
        loadSubjects()

        btnCreateSubject.setOnClickListener {
            val name = etSubjectName.text.toString().trim()
            val start = etStartTime.text.toString()
            val end = etEndTime.text.toString()
            val selectedProfIndex = spinnerProfessors.selectedItemPosition
            
            if (name.isNotEmpty() && selectedDays.isNotEmpty() && start.isNotEmpty() && end.isNotEmpty() && selectedProfIndex != Spinner.INVALID_POSITION) {
                val professorId = professorsList[selectedProfIndex].uid
                val subjectId = db.collection("subjects").document().id
                
                val scheduleString = "${selectedDays.joinToString(", ")} $start - $end"
                
                val subject = Subject(
                    id = subjectId,
                    name = name,
                    teacherId = professorId,
                    studentIds = emptyList(),
                    days = selectedDays.toList(),
                    startTime = start,
                    endTime = end,
                    schedule = scheduleString
                )

                db.collection("subjects").document(subjectId).set(subject)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Materia creada", Toast.LENGTH_SHORT).show()
                        etSubjectName.text?.clear()
                        etSelectedDays.text?.clear()
                        selectedDays.clear()
                        etStartTime.text?.clear()
                        etEndTime.text?.clear()
                        loadSubjects()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al crear materia", Toast.LENGTH_SHORT).show()
                    }
            } else {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDaysPickerDialog(editText: TextInputEditText) {
        val checkedDays = BooleanArray(days.size) { index ->
            selectedDays.contains(days[index])
        }

        AlertDialog.Builder(this)
            .setTitle("Seleccionar días")
            .setMultiChoiceItems(days, checkedDays) { _, which, isChecked ->
                if (isChecked) {
                    if (!selectedDays.contains(days[which])) {
                        selectedDays.add(days[which])
                    }
                } else {
                    selectedDays.remove(days[which])
                }
            }
            .setPositiveButton("Aceptar") { _, _ ->
                editText.setText(selectedDays.joinToString(", "))
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showTimePicker(editText: EditText) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePickerDialog = TimePickerDialog(this, { _, selectedHour, selectedMinute ->
            val formattedTime = String.format("%02d:%02d", selectedHour, selectedMinute)
            editText.setText(formattedTime)
        }, hour, minute, true)

        timePickerDialog.show()
    }

    private fun loadProfessors(spinner: Spinner) {
        db.collection("users").whereEqualTo("role", "Profesor")
            .get()
            .addOnSuccessListener { result ->
                professorsList.clear()
                val profNames = mutableListOf<String>()
                for (document in result) {
                    val user = document.toObject(User::class.java)
                    professorsList.add(user)
                    profNames.add(user.name)
                    professorsMap[user.uid] = user.name
                }
                val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, profNames)
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = spinnerAdapter
                adapter.notifyDataSetChanged()
            }
    }

    private fun loadSubjects() {
        db.collection("subjects")
            .get()
            .addOnSuccessListener { result ->
                subjectsList.clear()
                for (document in result) {
                    val subject = document.toObject(Subject::class.java)
                    subjectsList.add(subject)
                }
                adapter.updateSubjects(subjectsList)
            }
    }

    private fun showAssignStudentsDialog(subject: Subject) {
        db.collection("users").whereEqualTo("role", "Alumno")
            .get()
            .addOnSuccessListener { result ->
                val students = mutableListOf<User>()
                val studentNames = mutableListOf<String>()
                val checkedItems = BooleanArray(result.size())
                
                result.forEachIndexed { index, document ->
                    val student = document.toObject(User::class.java)
                    students.add(student)
                    studentNames.add(student.name)
                    if (subject.studentIds.contains(student.uid)) {
                        checkedItems[index] = true
                    }
                }

                val selectedStudentIds = subject.studentIds.toMutableList()

                AlertDialog.Builder(this)
                    .setTitle("Asignar Alumnos a ${subject.name}")
                    .setMultiChoiceItems(studentNames.toTypedArray(), checkedItems) { _, which, isChecked ->
                        if (isChecked) {
                            selectedStudentIds.add(students[which].uid)
                        } else {
                            selectedStudentIds.remove(students[which].uid)
                        }
                    }
                    .setPositiveButton("Guardar") { _, _ ->
                        updateSubjectStudents(subject.id, selectedStudentIds)
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
    }

    private fun updateSubjectStudents(subjectId: String, studentIds: List<String>) {
        db.collection("subjects").document(subjectId)
            .update("studentIds", studentIds)
            .addOnSuccessListener {
                Toast.makeText(this, "Alumnos actualizados", Toast.LENGTH_SHORT).show()
                loadSubjects()
            }
    }
}
