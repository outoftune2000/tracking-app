package com.tunes.track_app

import android.content.pm.ApplicationInfo
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class InstalledAppsAdapter(
    private var apps: MutableList<InstalledApp>,
    private val onCheckedChanged: (InstalledApp, Boolean) -> Unit
) : RecyclerView.Adapter<InstalledAppsAdapter.AppViewHolder>() {

    private var filteredApps: MutableList<InstalledApp> = apps.toMutableList()

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val appIcon: ImageView = itemView.findViewById(R.id.app_icon)
        val appName: TextView = itemView.findViewById(R.id.app_name)
        val appCheckbox: CheckBox = itemView.findViewById(R.id.app_checkbox)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_installed_app, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = filteredApps[position]
        holder.appName.text = app.appName
        holder.appIcon.setImageDrawable(app.icon)

        holder.appCheckbox.setOnCheckedChangeListener(null)
        holder.appCheckbox.isChecked = app.isTracked

        holder.appCheckbox.setOnCheckedChangeListener { _, isChecked ->
            onCheckedChanged(app, isChecked)
            val idx = apps.indexOf(app)
            if (idx >= 0) {
                apps[idx] = app.copy(isTracked = isChecked)
            }
        }
    }

    override fun getItemCount(): Int = filteredApps.size

    fun filter(query: String) {
        filteredApps = if (query.isEmpty()) {
            apps.toMutableList()
        } else {
            apps.filter { it.appName.lowercase().contains(query.lowercase()) }.toMutableList()
        }
        notifyDataSetChanged()
    }

    fun updateApps(newApps: MutableList<InstalledApp>) {
        apps = newApps
        filteredApps = newApps.toMutableList()
        notifyDataSetChanged()
    }

    fun getApps(): List<InstalledApp> = apps
}