package com.example.a1gworkapp.ui.login

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.a1gworkapp.data.UserCredentials
import com.example.a1gworkapp.data.UserPreferencesRepository
import com.example.a1gworkapp.network.ApiService
import com.example.a1gworkapp.network.RetrofitClient
import com.example.a1gworkapp.network.UserDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LoginState {
    IDLE,
    LOADING_AUTO,
    SUCCESS,
    FAILURE
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val apiService: ApiService
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState(loginState = LoginState.LOADING_AUTO))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var allUsers: List<UserDto> = emptyList()

    init {
        tryAutoLogin()
        loadUsers()
    }

    private fun loadUsers() {
        viewModelScope.launch {
            try {
                allUsers = apiService.getUsers()
                Log.d("LoginViewModel", "Loaded ${allUsers.size} users")

                val cities = allUsers.map { it.city }.distinct().filter { it.isNotBlank() }

                _uiState.update {
                    it.copy(
                        cities = cities,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                Log.e("LoginViewModel", "Error loading users", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "Ошибка сети") }
            }
        }
    }

    private fun tryAutoLogin() {
        viewModelScope.launch {
            val credentials = userPreferencesRepository.fetchInitialCredentials()

            if (credentials != null) {
                _uiState.update {
                    it.copy(
                        selectedCity = credentials.city,
                        selectedShop = credentials.shop,
                        selectedEmployee = credentials.employeeName,
                        password = credentials.password
                    )
                }

                val cachedUser = UserDto(
                    city = credentials.city,
                    shop = credentials.shop,
                    employeeName = credentials.employeeName,
                    password = credentials.password,
                    salarySheetId = credentials.salarySheetId,
                    scheduleSheetId = credentials.scheduleSheetId
                )

                _uiState.update {
                    it.copy(
                        loginState = LoginState.SUCCESS,
                        loggedInUser = cachedUser
                    )
                }
            } else {
                _uiState.update { it.copy(loginState = LoginState.IDLE) }
            }
        }
    }

     fun login() {
        val currentState = _uiState.value

        val targetUser = allUsers.find {
            it.city == currentState.selectedCity &&
            it.shop == currentState.selectedShop &&
            it.employeeName == currentState.selectedEmployee
        }

        if (targetUser != null && targetUser.password == currentState.password){
            viewModelScope.launch {
                userPreferencesRepository.saveCredentials(
                    UserCredentials(
                        targetUser.city,
                        targetUser.shop,
                        targetUser.employeeName,
                        targetUser.password,
                        targetUser.salarySheetId,
                        targetUser.scheduleSheetId
                    )
                )
                _uiState.update {
                    it.copy(
                        loginState = LoginState.SUCCESS,
                        loggedInUser = targetUser
                    )
                }
            }
        } else {
            _uiState.update { it.copy(loginState = LoginState.FAILURE) }
        }
    }

     fun logout() {
        viewModelScope.launch {
            userPreferencesRepository.clearCredentials()
            _uiState.update { LoginUiState(cities = it.cities) }
        }
    }

    fun onCitySelected(city: String){
        val shops = allUsers.filter { it.city == city }
            .map { it.shop }.distinct().filter { it.isNotBlank() }

        _uiState.update {
            it.copy(
                selectedCity = city,
                selectedShop = "",
                selectedEmployee = "",
                shops = shops,
                employees = emptyList(),
                isCityMenuExpanded = false,
                loginState = LoginState.IDLE
            )
        }
    }

    fun onShopSelected(shop: String) {
        val currentCity = _uiState.value.selectedCity
        val employees = allUsers.filter { it.city == currentCity && it.shop == shop }
            .map { it.employeeName }.distinct().filter { it.isNotBlank() }

        _uiState.update {
            it.copy(
                selectedShop = shop,
                selectedEmployee = "", // Сброс
                employees = employees,
                isShopMenuExpanded = false,
                loginState = LoginState.IDLE
            )
        }
    }

    fun onEmployeeSelected(employee: String) {
        _uiState.update {
            it.copy(
                selectedEmployee = employee,
                isEmployeeMenuExpanded = false,
                loginState = LoginState.IDLE
            )
        }
    }

    fun onPasswordSelected(newPassword: String){
        _uiState.update { it.copy(password = newPassword, loginState = LoginState.IDLE) }
    }

    fun onCityMenuExpandedChange(isExpanded: Boolean) {
        _uiState.update { it.copy(isCityMenuExpanded = isExpanded) }
    }

    fun onShopMenuExpandedChange(isExpanded: Boolean) {
        _uiState.update { it.copy(isShopMenuExpanded = isExpanded) }
    }

    fun onEmployeeMenuExpandedChange(isExpanded: Boolean) {
        _uiState.update { it.copy(isEmployeeMenuExpanded = isExpanded) }
    }
}