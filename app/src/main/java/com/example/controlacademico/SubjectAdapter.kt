// ADMINISTRADOR, adaptador para crear materias
package com.example.controlacademico

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SubjectAdapter(
    private var subjects: List<Subject>,
    private val professorsMap: Map<String, String>,
    private val onAssignStudentClick: (Subject) -> Unit
) : RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder>() {

    class SubjectViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvSubjectName)
        val tvSchedule: TextView = itemView.findViewById(R.id.tvSubjectSchedule)
        val tvTeacher: TextView = itemView.findViewById(R.id.tvSubjectTeacher)
        val btnAssignStudent: Button = itemView.findViewById(R.id.btnAssignStudent)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubjectViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_subject, parent, false)
        return SubjectViewHolder(view)
    }

    override fun onBindViewHolder(holder: SubjectViewHolder, position: Int) {
        val subject = subjects[position]
        holder.tvName.text = subject.name
        holder.tvSchedule.text = "Horario: ${subject.schedule}"
        holder.tvTeacher.text = "Profesor: ${professorsMap[subject.teacherId] ?: "Sin asignar"}"
        holder.btnAssignStudent.setOnClickListener { onAssignStudentClick(subject) }
    }

    override fun getItemCount(): Int = subjects.size

    fun updateSubjects(newSubjects: List<Subject>) {
        subjects = newSubjects
        notifyDataSetChanged()
    }
}
