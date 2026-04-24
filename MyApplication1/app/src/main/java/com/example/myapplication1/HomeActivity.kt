package com.example.myapplication1

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class HomeActivity : AppCompatActivity() {

    private lateinit var tvWelcome: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        tvWelcome = findViewById(R.id.tv_welcome)

        // ✅ Affiche nom utilisateur connecté
        val firstName = TokenManager.getFirstName(this) ?: "Utilisateur"
        val lastName  = TokenManager.getLastName(this)  ?: ""
        tvWelcome.text = "Bonjour, $firstName $lastName 👋"

        findViewById<ImageButton>(R.id.btn_logout)?.setOnClickListener {
            TokenManager.logout(this)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
        // Bouton déconnexion


// In your MainActivity or DashboardActivity
        // Bouton carte
        findViewById<CardView>(R.id.btn_map)?.setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
        }
    }
}