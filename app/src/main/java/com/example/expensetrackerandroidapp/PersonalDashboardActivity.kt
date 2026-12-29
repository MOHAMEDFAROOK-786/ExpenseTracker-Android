package com.example.expensetrackerandroidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View

class PersonalDashboardActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_personal_dashboard)
        findViewById<View>(R.id.rbGroup)?.setOnClickListener {
            startActivity(Intent(this, GroupDashboardActivity::class.java))
        }
        findViewById<View>(R.id.btnAddExpense)?.setOnClickListener {
            startActivity(Intent(this, AddExpenseActivity::class.java))
        }
        findViewById<View>(R.id.btnAddIncome)?.setOnClickListener {
            startActivity(Intent(this, AddIncomeActivity::class.java))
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
