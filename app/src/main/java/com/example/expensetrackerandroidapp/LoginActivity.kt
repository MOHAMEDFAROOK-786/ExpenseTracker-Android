package com.example.expensetrackerandroidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View

class LoginActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        findViewById<View>(R.id.tvGoToRegister)?.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        // TODO: Add form validation, data loading, calculations and backend calls.
    }
}
