//PROFESOR y ESTUDIANTE, ver asistencia
package com.example.controlacademico

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class ViewAttendanceActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: AttendanceAdapter
    private val displayList = mutableListOf<AttendanceDisplayData>()
    
    var userRole: String = "Alumno"
    private val subjectsList = mutableListOf<Subject>()
    private var currentSubject: Subject? = null

    data class AttendanceDisplayData(
        val studentId: String,
        val displayName: String,
        val attendance: Attendance?, 
        val subjectId: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_attendance)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val rvAttendance = findViewById<RecyclerView>(R.id.rvAttendance)
        adapter = AttendanceAdapter(displayList, 
            onJustify = { attendance -> justifyAttendance(attendance) },
            onMarkAbsent = { studentId, subjectId -> markAsAbsent(studentId, subjectId) }
        )
        rvAttendance.adapter = adapter

        findViewById<Button>(R.id.btnManualAbsence).setOnClickListener {
            showManualAbsenceDialog()
        }

        checkUserRole()
    }

    private fun checkUserRole() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).get()
            .addOnSuccessListener { doc ->
                userRole = doc.getString("role") ?: "Alumno"
                if (userRole == "Profesor") {
                    findViewById<View>(R.id.layoutSubjectFilter).visibility = View.VISIBLE
                    loadProfessorSubjects()
                } else {
                    loadStudentAttendance(userId)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error de red: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun loadProfessorSubjects() {
        val teacherId = auth.currentUser?.uid ?: return
        db.collection("subjects").whereEqualTo("teacherId", teacherId).get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    Toast.makeText(this, "No eres profesor de ninguna materia", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                
                subjectsList.clear()
                val names = mutableListOf<String>()
                for (doc in result) {
                    val sub = doc.toObject(Subject::class.java).copy(id = doc.id)
                    subjectsList.add(sub)
                    names.add(sub.name)
                }
                
                val spinner = findViewById<Spinner>(R.id.spinnerSubjects)
                val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = spinnerAdapter
                
                spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: AdapterView<*>?, p1: View?, position: Int, p3: Long) {
                        currentSubject = subjectsList[position]
                        loadAttendanceForSubject(subjectsList[position])
                    }
                    override fun onNothingSelected(p0: AdapterView<*>?) {}
                }
            }
    }

    private fun loadAttendanceForSubject(subject: Subject) {
        if (subject.studentIds.isEmpty()) {
            displayList.clear()
            adapter.notifyDataSetChanged()
            Toast.makeText(this, "Materia sin alumnos inscritos", Toast.LENGTH_SHORT).show()
            return
        }

        val studentIdsToFetch = if (subject.studentIds.size > 10) subject.studentIds.take(10) else subject.studentIds

        // 1. Obtener nombres de los alumnos
        db.collection("users").whereIn(FieldPath.documentId(), studentIdsToFetch).get()
            .addOnSuccessListener { usersResult ->
                val studentsMap = usersResult.documents.associate { it.id to (it.getString("name") ?: "Alumno") }
                
                // 2. Obtener todas las asistencias de esta materia (sin filtro de fecha hoy para ver historial)
                db.collection("attendance")
                    .whereEqualTo("subjectId", subject.id)
                    .get()
                    .addOnSuccessListener { attendanceResult ->
                        val attendanceMap = mutableMapOf<String, Attendance>()
                        // Agrupamos por estudiante (tomando la más reciente si hay varias)
                        for (doc in attendanceResult.documents) {
                            val att = doc.toObject(Attendance::class.java)!!.copy(id = doc.id)
                            attendanceMap[att.studentId] = att
                        }

                        displayList.clear()
                        for (id in studentIdsToFetch) {
                            val name = studentsMap[id] ?: "ID: $id"
                            displayList.add(AttendanceDisplayData(id, name, attendanceMap[id], subject.id))
                        }
                        adapter.notifyDataSetChanged()
                        
                        if (displayList.isEmpty()) {
                            Toast.makeText(this, "No se pudieron cargar los datos", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("ViewAttendance", "Error asistencias", e)
                        Toast.makeText(this, "Error asistencias: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { e ->
                Log.e("ViewAttendance", "Error alumnos", e)
                Toast.makeText(this, "Error alumnos: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun loadStudentAttendance(studentId: String) {
        db.collection("attendance").whereEqualTo("studentId", studentId).get()
            .addOnSuccessListener { result ->
                displayList.clear()
                if (result.isEmpty) {
                    Toast.makeText(this, "No tienes registros aún", Toast.LENGTH_SHORT).show()
                    adapter.notifyDataSetChanged()
                    return@addOnSuccessListener
                }

                var loaded = 0
                for (doc in result) {
                    val attendance = doc.toObject(Attendance::class.java).copy(id = doc.id)
                    db.collection("subjects").document(attendance.subjectId).get()
                        .addOnSuccessListener { subDoc ->
                            val subName = subDoc.getString("name") ?: "Materia"
                            displayList.add(AttendanceDisplayData(studentId, subName, attendance, attendance.subjectId))
                            loaded++
                            if (loaded == result.size()) adapter.notifyDataSetChanged()
                        }
                        .addOnFailureListener { loaded++; if (loaded == result.size()) adapter.notifyDataSetChanged() }
                }
            }
    }

    private fun justifyAttendance(attendance: Attendance) {
        db.collection("attendance").document(attendance.id)
            .update("status", "Justificado")
            .addOnSuccessListener {
                Toast.makeText(this, "Cambio realizado", Toast.LENGTH_SHORT).show()
                currentSubject?.let { loadAttendanceForSubject(it) }
            }
    }

    private fun markAsAbsent(studentId: String, subjectId: String) {
        val attendance = Attendance(
            studentId = studentId,
            subjectId = subjectId,
            date = Date(),
            status = "Inasistencia"
        )
        db.collection("attendance").add(attendance).addOnSuccessListener {
            Toast.makeText(this, "Falta marcada", Toast.LENGTH_SHORT).show()
            currentSubject?.let { loadAttendanceForSubject(it) }
        }
    }

    private fun showManualAbsenceDialog() {
        val subject = currentSubject ?: return
        if (subject.studentIds.isEmpty()) return

        db.collection("users").whereIn(FieldPath.documentId(), subject.studentIds.take(10)).get()
            .addOnSuccessListener { result ->
                val students = result.documents.map { it.id to (it.getString("name") ?: "Alumno") }
                val names = students.map { it.second }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Marcar Inasistencia")
                    .setItems(names) { _, which -> markAsAbsent(students[which].first, subject.id) }
                    .setNegativeButton("Cerrar", null).show()
            }
    }

    class AttendanceAdapter(
        private val items: List<AttendanceDisplayData>,
        private val onJustify: (Attendance) -> Unit,
        private val onMarkAbsent: (String, String) -> Unit
    ) : RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvName: TextView = v.findViewById(R.id.tvStudentOrSubjectName)
            val tvDate: TextView = v.findViewById(R.id.tvAttendanceDate)
            val tvStatus: TextView = v.findViewById(R.id.tvAttendanceStatus)
            val btnAction: Button = v.findViewById(R.id.btnJustify)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_attendance, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val data = items[position]
            holder.tvName.text = data.displayName
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val isProfessor = (holder.itemView.context as ViewAttendanceActivity).userRole == "Profesor"

            if (data.attendance == null) {
                holder.tvStatus.text = "Pendiente"
                holder.tvDate.text = "Sin registro"
                if (isProfessor) {
                    holder.btnAction.visibility = View.VISIBLE
                    holder.btnAction.text = "Falta"
                    holder.btnAction.setOnClickListener { onMarkAbsent(data.studentId, data.subjectId) }
                } else holder.btnAction.visibility = View.GONE
            } else {
                holder.tvStatus.text = "Estado: ${data.attendance.status}"
                holder.tvDate.text = "Fecha: ${sdf.format(data.attendance.date)}"
                
                if (isProfessor && data.attendance.status == "Inasistencia") {
                    holder.btnAction.visibility = View.VISIBLE
                    holder.btnAction.text = "Justificar"
                    holder.btnAction.setOnClickListener { onJustify(data.attendance) }
                } else holder.btnAction.visibility = View.GONE
            }
        }
        override fun getItemCount(): Int = items.size
    }
}
