package com.example.expensetrackerandroidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View

class GroupsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_groups)
        findViewById<View>(R.id.tvGroupList)?.setOnClickListener {
            startActivity(Intent(this, GroupDetailsActivity::class.java))
        }
        // TODO: Add form validation, data loading, calculations and backend calls.
    }
}
