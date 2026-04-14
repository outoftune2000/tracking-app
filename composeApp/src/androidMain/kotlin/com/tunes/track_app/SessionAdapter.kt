package com.tunes.track_app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Date

class SessionAdapter(
    private var sessions: MutableList<UsageSession>
) : RecyclerView.Adapter<SessionAdapter.SessionViewHolder>() {

    inner class SessionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val sessionTime: TextView = itemView.findViewById(R.id.session_time)
        val sessionDuration: TextView = itemView.findViewById(R.id.session_duration)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        val session = sessions[position]

        val dateTimeFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        holder.sessionTime.text = dateTimeFormat.format(Date(session.startTimeMs))

        val durationMin = session.durationMs / 60000.0
        if (durationMin < 1) {
            val sec = session.durationMs / 1000
            holder.sessionDuration.text = "${sec}s"
        } else {
            holder.sessionDuration.text = String.format("%.1f min", durationMin)
        }
    }

    override fun getItemCount(): Int = sessions.size

    fun updateData(newSessions: MutableList<UsageSession>) {
        sessions.clear()
        sessions.addAll(newSessions)
        notifyDataSetChanged()
    }
}