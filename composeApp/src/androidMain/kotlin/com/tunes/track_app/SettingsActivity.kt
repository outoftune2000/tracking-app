package com.tunes.track_app

import android.os.Bundle
import android.widget.CompoundButton
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {

    private lateinit var darkThemeSwitch: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val fabBack = findViewById<FloatingActionButton>(R.id.fab_back)
        fabBack.setOnClickListener { finish() }

        darkThemeSwitch = findViewById(R.id.dark_theme_switch)
        darkThemeSwitch.isChecked = isDark

        darkThemeSwitch.setOnCheckedChangeListener { _: CompoundButton, isChecked: Boolean ->
            SharedPrefsManager.setDarkTheme(this, isChecked)
            recreate()
        }
    }
}