package com.example.expensetrackerandroidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View

class GroupDetailsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_group_details)
        findViewById<View>(R.id.btnGroupExpenses)?.setOnClickListener {
            startActivity(Intent(this, TransactionsActivity::class.java))
        }
        // TODO: Add form validation, data loading, calculations and backend calls.
    }
}
