package com.tunes.track_app

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import android.text.format.DateFormat
import java.util.Date

class TaskAdapter(
    private var tasks: MutableList<Task>,
    private val onTaskChecked: (Task) -> Unit,
    private val onTaskClicked: (Task) -> Unit,
    private val onTaskLongPressed: (Task) -> Boolean
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val checkbox: CheckBox = itemView.findViewById(R.id.task_checkbox)
        val title: TextView = itemView.findViewById(R.id.task_title)
        val description: TextView = itemView.findViewById(R.id.task_description)
        val categoryChip: TextView = itemView.findViewById(R.id.task_category)
        val priorityDot: View = itemView.findViewById(R.id.priority_dot)
        val dueDate: TextView = itemView.findViewById(R.id.task_due_date)
        val deleteBtn: ImageView = itemView.findViewById(R.id.task_delete)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onTaskClicked(tasks[position])
                }
            }
            itemView.setOnLongClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onTaskLongPressed(tasks[position])
                } else false
            }
            checkbox.setOnCheckedChangeListener { _, isChecked ->
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onTaskChecked(tasks[position].copy(isCompleted = isChecked))
                }
            }
            deleteBtn.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onTaskLongPressed(tasks[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]

        holder.checkbox.setOnCheckedChangeListener(null)
        holder.checkbox.isChecked = task.isCompleted

        holder.title.text = task.title
        if (task.isCompleted) {
            holder.title.paintFlags = holder.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.title.alpha = 0.5f
        } else {
            holder.title.paintFlags = holder.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            holder.title.alpha = 1.0f
        }

        if (task.description.isNotBlank()) {
            holder.description.visibility = View.VISIBLE
            holder.description.text = task.description
            if (task.isCompleted) {
                holder.description.alpha = 0.5f
            } else {
                holder.description.alpha = 1.0f
            }
        } else {
            holder.description.visibility = View.GONE
        }

        holder.categoryChip.text = task.category.label

        val priorityColor = when (task.priority) {
            TaskPriority.HIGH -> 0xFFF44336.toInt()
            TaskPriority.MEDIUM -> 0xFFFF9800.toInt()
            TaskPriority.LOW -> 0xFF4CAF50.toInt()
        }
        holder.priorityDot.setBackgroundColor(priorityColor)

        if (task.dueDate != null) {
            holder.dueDate.visibility = View.VISIBLE
            val dateFormat = DateFormat.getDateFormat(holder.itemView.context)
            holder.dueDate.text = dateFormat.format(Date(task.dueDate))

            if (!task.isCompleted && task.dueDate < System.currentTimeMillis()) {
                holder.dueDate.setTextColor(0xFFF44336.toInt())
            }
        } else {
            holder.dueDate.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = tasks.size

    fun updateData(newTasks: MutableList<Task>) {
        tasks.clear()
        tasks.addAll(newTasks)
        notifyDataSetChanged()
    }

    fun removeTask(taskId: Long) {
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index != -1) {
            tasks.removeAt(index)
            notifyItemRemoved(index)
        }
    }
}