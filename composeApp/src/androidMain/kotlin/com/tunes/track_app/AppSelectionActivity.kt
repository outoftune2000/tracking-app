package com.tunes.track_app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton

class AppSelectionActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: InstalledAppsAdapter
    private lateinit var installedAppsRepository: InstalledAppsRepository
    private lateinit var searchBar: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_selection)

        val fabBack = findViewById<FloatingActionButton>(R.id.fab_back)
        fabBack.setOnClickListener { finish() }

        installedAppsRepository = InstalledAppsRepository(this)

        recyclerView = findViewById(R.id.installed_apps_recycler)
        searchBar = findViewById(R.id.search_bar)
        val saveButton = findViewById<MaterialButton>(R.id.save_button)

        recyclerView.layoutManager = LinearLayoutManager(this)

        val apps = installedAppsRepository.getInstalledApps().toMutableList()
        adapter = InstalledAppsAdapter(apps) { app, isChecked ->
            if (isChecked) {
                SharedPrefsManager.addTrackedApp(this, app.packageName)
            } else {
                SharedPrefsManager.removeTrackedApp(this, app.packageName)
            }
        }
        recyclerView.adapter = adapter

        searchBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        saveButton.setOnClickListener {
            setResult(RESULT_OK)
            finish()
        }
    }
}