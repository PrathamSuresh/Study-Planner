package com.example.batch_18_cie

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class NameActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply saved light/dark choice before anything is drawn (this is the first screen)
        val sp = getSharedPreferences("planner", MODE_PRIVATE)
        if (sp.getBoolean("darkMode", false)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))   // white status bar icons

        val remember = sp.getBoolean("remember", false)
        val savedName = sp.getString("name", "") ?: ""

        // "Remember me" was ticked last time: skip this screen
        if (remember && savedName.isNotEmpty()) {
            openMain(savedName)
            return
        }

        setContentView(R.layout.activity_name)
        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val tvSubtitle = findViewById<TextView>(R.id.tvSubtitle)
        val cardName = findViewById<MaterialCardView>(R.id.cardName)
        val etName = findViewById<EditText>(R.id.etName)
        val cbRemember = findViewById<CheckBox>(R.id.cbRemember)
        val btnStart = findViewById<MaterialButton>(R.id.btnStart)

        tvTitle.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_in))
        tvSubtitle.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_in))
        cardName.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_up))

        btnStart.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Please enter your name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (cbRemember.isChecked) {
                sp.edit().putString("name", name).putBoolean("remember", true).commit()
            } else {
                sp.edit().remove("name").putBoolean("remember", false).commit()
            }
            openMain(name)
        }
    }

    private fun openMain(name: String) {
        val intent = Intent(this, MainActivity::class.java)   // explicit intent
        intent.putExtra("name", name)
        startActivity(intent)
        finish()
    }
}
