package com.example.a1gworkapp

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a1gworkapp.ui.login.LoginScreen
import com.example.a1gworkapp.ui.login.LoginViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.a1gworkapp.data.AppDatabase
import com.example.a1gworkapp.data.DataRepository
import com.example.a1gworkapp.ui.home.HomeScreen
import com.example.a1gworkapp.ui.home.HomeViewModel
import com.example.a1gworkapp.ui.login.LoginState
import com.example.a1gworkapp.data.UserPreferencesRepository
import com.example.a1gworkapp.navigation.HomeRoute
import com.example.a1gworkapp.navigation.LoginRoute
import com.example.a1gworkapp.network.RetrofitClient
import com.example.a1gworkapp.ui.theme._1GWorkAppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {

        val splashScreen = installSplashScreen()

        val request = androidx.work.OneTimeWorkRequestBuilder<com.example.a1gworkapp.workers.WidgetUpdateWorker>().build()
        androidx.work.WorkManager.getInstance(applicationContext).enqueue(request)

        super.onCreate(savedInstanceState)
        setContent {
            _1GWorkAppTheme {
                val navController = rememberNavController()
                val loginViewModel: LoginViewModel = hiltViewModel()
                val homeViewModel: HomeViewModel = hiltViewModel()
                val loginUiState by loginViewModel.uiState.collectAsState()
                val isReady = loginUiState.loginState != LoginState.LOADING_AUTO
                val isSplashVisible = loginUiState.loginState == LoginState.LOADING_AUTO ||
                        loginUiState.loginState == LoginState.IDLE && loginUiState.loginState == null

                splashScreen.setKeepOnScreenCondition { !isReady }

                val startDest =
                    if (loginUiState.loginState == LoginState.SUCCESS) HomeRoute else LoginRoute

                LaunchedEffect(loginUiState.loggedInUser) {
                    loginUiState.loggedInUser?.let { user ->
                        if (user.salarySheetId.isNotBlank() && user.scheduleSheetId.isNotBlank()) {
                            homeViewModel.start(
                                salarySheetId = user.salarySheetId,
                                scheduleSheetId = user.scheduleSheetId,
                                employeeName = user.employeeName,
                            )
                        }
                    }
                }
                if (isReady) {
                    NavHost(
                        navController = navController,
                        startDestination = startDest
                    ) {

                        composable<LoginRoute> {

                            LoginScreen(
                                state = loginUiState,
                                onLoginClick = loginViewModel::login,
                                onCityMenuExpandedChange = loginViewModel::onCityMenuExpandedChange,
                                onShopMenuExpandedChange = loginViewModel::onShopMenuExpandedChange,
                                onEmployeeMenuExpandedChange = loginViewModel::onEmployeeMenuExpandedChange,
                                onCitySelected = loginViewModel::onCitySelected,
                                onShopSelected = loginViewModel::onShopSelected,
                                onEmployeeSelected = loginViewModel::onEmployeeSelected,
                                onPasswordChange = loginViewModel::onPasswordSelected
                            )
                            LaunchedEffect(loginUiState.loginState) {
                                if (loginUiState.loginState == LoginState.SUCCESS) {
                                    navController.navigate(HomeRoute) {
                                        popUpTo(0)
                                    }
                                }
                            }
                        }
                        composable<HomeRoute> {
                            val homeUiState by homeViewModel.uiState.collectAsState()
                            val context = LocalContext.current

                            HomeScreen(
                                state = homeUiState,
                                onRefresh = homeViewModel::refresh,
                                onLogoutClick = {
                                    loginViewModel.logout()
                                    navController.navigate(LoginRoute) {
                                        popUpTo(0)
                                    }
                                },
                                onToggleBalance = homeViewModel::toggleBalanceVisibility,
                                onOpenSalaryTable = {
                                    val url = "https://docs.google.com/spreadsheets/d/${homeUiState.salarySheetId}"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                },
                                onOpenScheduleTable = {
                                    val url = "https://docs.google.com/spreadsheets/d/${homeUiState.scheduleSheetId}"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                }
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}
