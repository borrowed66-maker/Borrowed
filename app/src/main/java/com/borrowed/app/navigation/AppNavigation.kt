package com.borrowed.app.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.borrowed.app.ui.auth.AuthenticationScreen
import com.borrowed.app.ui.auth.SessionLoadingScreen
import com.borrowed.app.ui.home.HomeScreen
import com.borrowed.app.ui.item.AddEditItemScreen
import com.borrowed.app.ui.settings.SettingsScreen
import com.borrowed.app.ui.viewmodel.AddEditViewModel
import com.borrowed.app.ui.viewmodel.AuthViewModel
import com.borrowed.app.ui.viewmodel.HomeViewModel
import com.borrowed.app.util.NotificationHelper
import com.borrowed.app.util.NotificationPreferences
import com.borrowed.app.util.ReminderScheduler

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = viewModel()
) {
    val authState = authViewModel.uiState.collectAsStateWithLifecycle().value

    if (authState.isCheckingSession) {
        SessionLoadingScreen()
        return
    }

    val startDestination = if (authState.isAuthenticated) {
        AppRoutes.HOME
    } else {
        AppRoutes.AUTHENTICATION
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(AppRoutes.AUTHENTICATION) {
            AuthenticationScreen(
                state = authState,
                onEmailChange = authViewModel::onEmailChange,
                onPasswordChange = authViewModel::onPasswordChange,
                onConfirmPasswordChange = authViewModel::onConfirmPasswordChange,
                onPasswordVisibilityChange = authViewModel::onPasswordVisibilityChange,
                onConfirmPasswordVisibilityChange = authViewModel::onConfirmPasswordVisibilityChange,
                onModeChange = authViewModel::onModeChange,
                onSubmit = {
                    if (authState.isSignUp) authViewModel.signUp() else authViewModel.signIn()
                }
            )
        }

        composable(AppRoutes.HOME) {
            val homeViewModel: HomeViewModel = viewModel()
            val homeState = homeViewModel.uiState.collectAsStateWithLifecycle().value
            val lifecycleOwner = LocalLifecycleOwner.current
            val context = LocalContext.current
            var notificationPermissionGranted by remember {
                mutableStateOf(NotificationHelper.hasNotificationPermission(context))
            }
            val remindersEnabled by NotificationPreferences
                .getNotificationsEnabled(context)
                .collectAsState(initial = true)
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { granted -> notificationPermissionGranted = granted }
            )

            // Create the notification channel and keep reminders in step with saved records.
            LaunchedEffect(Unit) {
                NotificationHelper.createNotificationChannel(context)
            }
            LaunchedEffect(homeState.items, homeState.hasLoaded, remindersEnabled) {
                if (homeState.hasLoaded) {
                    homeState.items.forEach { item ->
                        val itemId = item.id ?: return@forEach
                        if (item.isReturned || !remindersEnabled) {
                            ReminderScheduler.cancelReminder(context, itemId)
                        } else {
                            ReminderScheduler.scheduleReminder(context, item)
                        }
                    }
                }
            }

            // Refresh records whenever the user returns to the Home screen.
            DisposableEffect(lifecycleOwner, homeViewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        homeViewModel.loadItems()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            HomeScreen(
                state = homeState,
                onAddItem = {
                    navController.navigate(AppRoutes.addEditItem())
                },
                onItemClick = { item ->
                    item.id?.let { itemId ->
                        navController.navigate(AppRoutes.addEditItem(itemId))
                    }
                },
                onSettings = {
                    navController.navigate(AppRoutes.SETTINGS)
                },
                onSignOut = authViewModel::signOut,
                onRetry = homeViewModel::loadItems,
                onFilterChange = homeViewModel::selectFilter,
                onMarkReturned = homeViewModel::markAsReturned,
                notificationsEnabled = !remindersEnabled || notificationPermissionGranted,
                onEnableReminders = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        composable(
            route = AppRoutes.ADD_EDIT_ITEM,
            arguments = listOf(
                navArgument("itemId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId")
            val itemViewModel: AddEditViewModel = viewModel()
            val itemState = itemViewModel.uiState.collectAsStateWithLifecycle().value

            LaunchedEffect(itemId) {
                itemViewModel.loadItem(itemId)
            }
            val context = LocalContext.current
            LaunchedEffect(itemState.isSaved, itemState.isDeleted) {
                if (itemState.isDeleted) {
                    itemState.item?.id?.let { itemId ->
                        ReminderScheduler.cancelReminder(context, itemId)
                    }
                }
                if (itemState.isSaved || itemState.isDeleted) {
                    navController.popBackStack()
                }
            }

            AddEditItemScreen(
                onSave = itemViewModel::save,
                onCancel = { navController.popBackStack() },
                initialItemName = itemState.item?.itemName.orEmpty(),
                initialBorrowerName = itemState.item?.borrowerName.orEmpty(),
                initialContactNumber = itemState.item?.contactNumber.orEmpty(),
                initialLentDate = itemState.item?.lentDate
                    ?: java.time.LocalDate.now().toString(),
                initialReturnDate = itemState.item?.returnDate
                    ?: java.time.LocalDate.now().toString(),
                initialNotes = itemState.item?.notes.orEmpty(),
                isLoading = itemState.isLoading,
                isSaving = itemState.isSaving,
                isDeleting = itemState.isDeleting,
                errorMessage = itemState.errorMessage,
                isEditing = itemId != null,
                onDelete = itemViewModel::deleteItem,
                onDismissError = itemViewModel::clearError
            )
        }

        composable(AppRoutes.SETTINGS) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val remindersEnabled by NotificationPreferences
                .getNotificationsEnabled(context)
                .collectAsState(initial = true)
            val homeEntry = remember(navController) {
                navController.getBackStackEntry(AppRoutes.HOME)
            }
            val homeViewModel: HomeViewModel = viewModel(viewModelStoreOwner = homeEntry)
            val homeState = homeViewModel.uiState.collectAsStateWithLifecycle().value

            SettingsScreen(
                notificationsEnabled = remindersEnabled,
                onNotificationsChange = { enabled ->
                    scope.launch {
                        NotificationPreferences.setNotificationsEnabled(context, enabled)
                    }
                },
                isClearingRecords = homeState.isClearingRecords,
                clearRecordsError = homeState.errorMessage,
                isSigningOut = authState.isLoading,
                signOutError = authState.errorMessage,
                onClearRecords = {
                    val itemIds = homeState.items.mapNotNull { it.id }
                    homeViewModel.clearAllItems {
                        itemIds.forEach { itemId ->
                            ReminderScheduler.cancelReminder(context, itemId)
                        }
                    }
                },
                onSignOut = authViewModel::signOut,
                onBack = { navController.popBackStack() }
            )
        }
    }

    // Keep the navigation stack in step with the current Supabase session.
    LaunchedEffect(authState.isAuthenticated) {
        val destination = if (authState.isAuthenticated) {
            AppRoutes.HOME
        } else {
            AppRoutes.AUTHENTICATION
        }

        if (navController.currentDestination?.route != destination) {
            navController.navigate(destination) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }
}
