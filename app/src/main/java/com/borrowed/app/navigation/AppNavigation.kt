package com.borrowed.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.borrowed.app.ui.auth.AuthenticationScreen
import com.borrowed.app.ui.auth.SessionLoadingScreen
import com.borrowed.app.ui.home.HomeScreen
import com.borrowed.app.ui.item.AddEditItemScreen
import com.borrowed.app.ui.viewmodel.AddEditViewModel
import com.borrowed.app.ui.viewmodel.AuthViewModel
import com.borrowed.app.ui.viewmodel.HomeViewModel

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
                onMarkReturned = homeViewModel::markAsReturned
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
            LaunchedEffect(itemState.isSaved, itemState.isDeleted) {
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
            SettingsPlaceholder(onBack = { navController.popBackStack() })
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

@Composable
private fun SettingsPlaceholder(
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Settings will be available in a later sprint.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onBack) {
            Text("Back")
        }
    }
}
