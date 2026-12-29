package com.example.expensetrackerandroidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View

class GroupDashboardActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_group_dashboard)
        findViewById<View>(R.id.rbPersonal)?.setOnClickListener {
            startActivity(Intent(this, PersonalDashboardActivity::class.java))
        }
        findViewById<View>(R.id.btnAddGroupExpense)?.setOnClickListener {
            startActivity(Intent(this, SplitExpenseActivity::class.java))
        }
        findViewById<View>(R.id.btnViewGroups)?.setOnClickListener {
            startActivity(Intent(this, GroupsActivity::class.java))
        }
        findViewById<View>(R.id.navTransactions)?.setOnClickListener {
            startActivity(Intent(this, TransactionsActivity::class.java))
        }
        findViewById<View>(R.id.navGroups)?.setOnClickListener {
            startActivity(Intent(this, GroupsActivity::class.java))
        }
        findViewById<View>(R.id.navReports)?.setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }
        findViewById<View>(R.id.navProfile)?.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        // TODO: Add form validation, data loading, calculations and backend calls.
    }
}
