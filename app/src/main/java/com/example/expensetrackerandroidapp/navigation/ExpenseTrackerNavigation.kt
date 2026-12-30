package com.example.expensetrackerandroidapp.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.ui.screens.notifications.NotificationsScreen
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.expensetrackerandroidapp.ui.screens.auth.LoginScreen
import com.example.expensetrackerandroidapp.ui.screens.auth.RegisterScreen
import com.example.expensetrackerandroidapp.ui.screens.splash.SplashScreen
import com.example.expensetrackerandroidapp.ui.screens.dashboard.DashboardScreen
import com.example.expensetrackerandroidapp.ui.screens.transactions.AddTransactionScreen
import com.example.expensetrackerandroidapp.ui.screens.transactions.TransactionsScreen
import com.example.expensetrackerandroidapp.data.TransactionType
import com.example.expensetrackerandroidapp.ui.screens.groups.GroupsScreen
import com.example.expensetrackerandroidapp.ui.screens.groups.GroupDetailsScreen
import com.example.expensetrackerandroidapp.ui.screens.groups.GroupExpensesScreen
import com.example.expensetrackerandroidapp.ui.screens.reports.ReportsScreen
import com.example.expensetrackerandroidapp.ui.screens.profile.ProfileScreen
import com.example.expensetrackerandroidapp.ui.screens.categories.CategoriesScreen
import com.example.expensetrackerandroidapp.data.ProfileRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.remote.TokenManager
import com.example.expensetrackerandroidapp.ui.screens.auth.ForgotPasswordScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import com.example.expensetrackerandroidapp.data.NotificationRepository
import androidx.navigation.NavType
import androidx.navigation.navArgument

@Composable
fun ExpenseTrackerNavigation(
    navController: NavHostController = rememberNavController(),
    notificationType: String?,
    notificationReferenceId: String?,
    onNotificationHandled: () -> Unit
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()

    LaunchedEffect(
        notificationType,
        notificationReferenceId,
        currentRoute
    ) {
        val type = notificationType?.uppercase().orEmpty()
        val referenceId = notificationReferenceId.orEmpty()

        if (type.isBlank() || referenceId.isBlank()) {
            return@LaunchedEffect
        }

        // Wait until Splash/Login navigation has completed.
        if (
            currentRoute.isBlank() ||
            currentRoute == AppRoutes.SPLASH ||
            currentRoute == AppRoutes.LOGIN ||
            currentRoute == AppRoutes.REGISTER ||
            currentRoute == AppRoutes.FORGOT_PASSWORD
        ) {
            return@LaunchedEffect
        }

        when {
            type.contains("INVITATION") -> {
                navController.navigate(
                    "${AppRoutes.GROUPS}?initialSelectedTab=1"
                ) {
                    launchSingleTop = true
                }
            }

            type.contains("SETTLEMENT") -> {
                val groupId = referenceId.toLongOrNull()

                if (groupId != null) {
                    navController.navigate(
                        "${AppRoutes.GROUP_EXPENSES}/$groupId?openSettlementDetails=true"
                    ) {
                        launchSingleTop = true
                    }
                }
            }

            type.contains("GROUP_EXPENSE") -> {
                val groupId = referenceId.toLongOrNull()

                if (groupId != null) {
                    navController.navigate(
                        "${AppRoutes.GROUP_EXPENSES}/$groupId"
                    ) {
                        launchSingleTop = true
                    }
                }
            }
        }

        onNotificationHandled()
    }

    val showBottomBar = currentRoute !in setOf(
        AppRoutes.SPLASH,
        AppRoutes.LOGIN,
        AppRoutes.REGISTER,
        AppRoutes.FORGOT_PASSWORD
    )
    val context = LocalContext.current

    androidx.compose.material3.Scaffold(
        bottomBar = {
            if (showBottomBar) {
                AppBottomNavigation(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            launchSingleTop = true
                            restoreState = true
                            popUpTo(AppRoutes.DASHBOARD) { saveState = true }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH,
        modifier = Modifier.padding(innerPadding)
    ) {
        composable(AppRoutes.SPLASH) {
            SplashScreen(
                onNavigate = { isLoggedIn ->
                    val destination = if (isLoggedIn) {
                        AppRoutes.DASHBOARD
                    } else {
                        AppRoutes.LOGIN
                    }

                    navController.navigate(destination) {
                        popUpTo(AppRoutes.SPLASH) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(AppRoutes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(AppRoutes.DASHBOARD) {
                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onRegisterClick = { navController.navigate(AppRoutes.REGISTER) },
                onForgotPasswordClick = { navController.navigate(AppRoutes.FORGOT_PASSWORD)}

            )
        }
        composable(AppRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBackToLogin = {
                    navController.popBackStack()
                }
            )
        }
        composable(AppRoutes.REGISTER) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.REGISTER) { inclusive = true }
                    }
                },
                onLoginClick = { navController.popBackStack() }
            )
        }
        composable(AppRoutes.DASHBOARD) {

            LaunchedEffect(Unit) {
                NotificationRepository.initialize(context)
                NotificationRepository.refresh()
            }
            DashboardScreen(
                onTransactions = { navController.navigate(AppRoutes.TRANSACTIONS) },
                onAddExpense = { navController.navigate(AppRoutes.ADD_EXPENSE) },
                onAddIncome = { navController.navigate(AppRoutes.ADD_INCOME) },
                onGroups = { navController.navigate(AppRoutes.GROUPS) },
                onReports = { navController.navigate(AppRoutes.REPORTS) },
                onProfile = { navController.navigate(AppRoutes.PROFILE) },
                onNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onOpenGroup = { groupId -> navController.navigate("${AppRoutes.GROUP_DETAILS}/$groupId") }
            )
        }
        composable(AppRoutes.TRANSACTIONS) { TransactionsScreen(onBack = { navController.popBackStack() }, onAddExpense = { navController.navigate(AppRoutes.ADD_EXPENSE) }, onAddIncome = { navController.navigate(AppRoutes.ADD_INCOME) }) }
        composable(AppRoutes.ADD_EXPENSE) { AddTransactionScreen(type = TransactionType.EXPENSE, onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() }) }
        composable(AppRoutes.ADD_INCOME) { AddTransactionScreen(type = TransactionType.INCOME, onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() }) }
        composable(
            route = "${AppRoutes.GROUPS}?initialSelectedTab={initialSelectedTab}",
            arguments = listOf(
                navArgument("initialSelectedTab") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) { entry ->

            GroupsScreen(
                onBack = { navController.popBackStack() },
                onOpenGroup = { groupId ->
                    navController.navigate("${AppRoutes.GROUP_DETAILS}/$groupId")
                },
                initialSelectedTab =
                    entry.arguments?.getInt("initialSelectedTab") ?: 0
            )
        }
        composable("${AppRoutes.GROUP_DETAILS}/{groupId}") { entry ->
            val groupId = entry.arguments?.getString("groupId").orEmpty()
            GroupDetailsScreen(groupId = groupId, onBack = { navController.popBackStack() }, onOpenExpenses = { navController.navigate("${AppRoutes.GROUP_EXPENSES}/$groupId") })
        }
        composable(
            route = "${AppRoutes.GROUP_EXPENSES}/{groupId}?openSettlementDetails={openSettlementDetails}",
            arguments = listOf(
                navArgument("openSettlementDetails") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { entry ->

            GroupExpensesScreen(
                groupId = entry.arguments?.getString("groupId").orEmpty(),
                onBack = { navController.popBackStack() },
                openSettlementDetails =
                    entry.arguments?.getBoolean("openSettlementDetails") ?: false,
            )
        }
        composable(AppRoutes.SPLIT_EXPENSE) { DestinationPlaceholder("Split Expense") }
        composable(AppRoutes.REPORTS) { ReportsScreen(onBack = { navController.popBackStack() }) }
        composable(AppRoutes.PROFILE) {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onCategories = { navController.navigate(AppRoutes.CATEGORIES) },
                onLogout = {
                    NotificationRepository.clear()
                    ProfileRepository.clearUserId()
                    TransactionRepository.activateUser(null)
                    TokenManager.clearToken(context)

                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.DASHBOARD) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(AppRoutes.NOTIFICATIONS) {
            NotificationsScreen(
                onBack = {
                    navController.popBackStack()
                },
                onOpenGroup = { groupId ->
                    navController.navigate(
                        "${AppRoutes.GROUP_DETAILS}/$groupId"
                    )
                }
            )
        }
        composable(AppRoutes.CATEGORIES) { CategoriesScreen(onBack = { navController.popBackStack() }) }
    }
    }
}

@Composable
private fun AppBottomNavigation(currentRoute: String, onNavigate: (String) -> Unit) {
    val selectedRoute = when {
        currentRoute == AppRoutes.DASHBOARD -> AppRoutes.DASHBOARD
        currentRoute == AppRoutes.TRANSACTIONS || currentRoute == AppRoutes.ADD_EXPENSE || currentRoute == AppRoutes.ADD_INCOME -> AppRoutes.TRANSACTIONS
        currentRoute.startsWith(AppRoutes.GROUPS) || currentRoute.startsWith(AppRoutes.GROUP_DETAILS) || currentRoute.startsWith(AppRoutes.GROUP_EXPENSES) -> AppRoutes.GROUPS
        currentRoute == AppRoutes.REPORTS -> AppRoutes.REPORTS
        currentRoute == AppRoutes.PROFILE || currentRoute == AppRoutes.CATEGORIES -> AppRoutes.PROFILE
        else -> AppRoutes.DASHBOARD
    }
    val itemColors = androidx.compose.material3.NavigationBarItemDefaults.colors(
        selectedIconColor = Color.White,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor =  Color(0xFF054BFD),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        NavigationBarItem(
            selected = selectedRoute == AppRoutes.DASHBOARD,
            onClick = { onNavigate(AppRoutes.DASHBOARD) },
            icon = { Text("⌂", fontSize = 23.sp) },
            label = { Nav3DLabel("Home", selectedRoute == AppRoutes.DASHBOARD) },
            colors = itemColors
        )

        NavigationBarItem(
            selected = selectedRoute == AppRoutes.TRANSACTIONS,
            onClick = { onNavigate(AppRoutes.TRANSACTIONS) },
            icon = { Text("⇄", fontSize = 22.sp) },
            label = { Nav3DLabel("Activity", selectedRoute == AppRoutes.TRANSACTIONS) },
            colors = itemColors
        )

        NavigationBarItem(
            selected = selectedRoute == AppRoutes.GROUPS,
            onClick = { onNavigate(AppRoutes.GROUPS) },
            icon = { Text("♧", fontSize = 22.sp) },
            label = { Nav3DLabel("Groups", selectedRoute == AppRoutes.GROUPS) },
            colors = itemColors
        )

        NavigationBarItem(
            selected = selectedRoute == AppRoutes.REPORTS,
            onClick = { onNavigate(AppRoutes.REPORTS) },
            icon = { Text("▥", fontSize = 22.sp) },
            label = { Nav3DLabel("Reports", selectedRoute == AppRoutes.REPORTS) },
            colors = itemColors
        )

        NavigationBarItem(
            selected = selectedRoute == AppRoutes.PROFILE,
            onClick = { onNavigate(AppRoutes.PROFILE) },
            icon = { Text("👤", fontSize = 22.sp) },
            label = { Nav3DLabel("Profile", selectedRoute == AppRoutes.PROFILE) },
            colors = itemColors
        )
    }
}

@Composable
private fun DestinationPlaceholder(title: String, message: String = "This Compose screen will be implemented in the next frontend step.") {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Nav3DLabel(text: String, isSelected: Boolean) {
    Text(
        text = text,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        fontSize = 12.sp
    )
}

