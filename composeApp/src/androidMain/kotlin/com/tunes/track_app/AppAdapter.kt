package com.tunes.track_app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Date

class AppAdapter(
    private var appUsageList: MutableList<AppUsage>,
    private val onItemClick: ((AppUsage) -> Unit)? = null
) : RecyclerView.Adapter<AppAdapter.AppViewHolder>() {

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val appIcon: ImageView = itemView.findViewById(R.id.app_icon)
        val appName: TextView = itemView.findViewById(R.id.app_name)
        val timeSpent: TextView = itemView.findViewById(R.id.time_spent)
        val launchCount: TextView = itemView.findViewById(R.id.launch_count)
        val lastUsed: TextView = itemView.findViewById(R.id.last_used)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick?.invoke(appUsageList[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_usage, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val currentItem = appUsageList[position]

        holder.appName.text = currentItem.appName

        currentItem.icon?.let { holder.appIcon.setImageDrawable(it) }

        val timeSpentMinutes = currentItem.timeSpentMs / (1000 * 60)
        holder.timeSpent.text = "${timeSpentMinutes} min"

        holder.launchCount.text = "${currentItem.launchCount} launches"

        val lastUsedDate = Date(currentItem.lastUsed)
        holder.lastUsed.text = DateFormat.getTimeInstance().format(lastUsedDate)
    }

    override fun getItemCount(): Int = appUsageList.size

    fun updateData(newList: MutableList<AppUsage>) {
        appUsageList.clear()
        appUsageList.addAll(newList)
        notifyDataSetChanged()
    }
}