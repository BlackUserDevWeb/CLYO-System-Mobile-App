package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.UserEntity
import com.example.data.preferences.RestaurantPreferencesRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.RestaurantRepository
import com.example.domain.model.RestaurantSettings
import com.example.domain.security.RolePermissions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SessionUiState(
  val isLoading: Boolean = true,
  val currentUser: UserEntity? = null,
  val userCount: Int = 0,
  val demoUserCount: Int = 0,
  val settings: RestaurantSettings = RestaurantSettings(),
  val authError: String? = null,
  val busy: Boolean = false,
  val feedbackMessage: String? = null,
)

class SessionViewModel(
  private val authRepository: AuthRepository,
  private val restaurantRepository: RestaurantRepository,
  private val preferencesRepository: RestaurantPreferencesRepository,
) : ViewModel() {

  private val _authError = MutableStateFlow<String?>(null)
  private val _busy = MutableStateFlow(false)
  private val _feedback = MutableStateFlow<String?>(null)

  val uiState: StateFlow<SessionUiState> = combine(
    authRepository.currentUser,
    authRepository.userCount,
    authRepository.demoUserCount,
    preferencesRepository.settingsFlow,
    _authError,
  ) { user, userCount, demoCount, settings, error ->
    SessionUiState(
      isLoading = false,
      currentUser = user,
      userCount = userCount,
      demoUserCount = demoCount,
      settings = settings,
      authError = error,
    )
  }.combine(_busy) { state, busy ->
    state.copy(busy = busy)
  }.combine(_feedback) { state, msg ->
    state.copy(feedbackMessage = msg)
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = SessionUiState(isLoading = true),
  )

  fun clearAuthError() {
    _authError.value = null
  }

  fun clearFeedback() {
    _feedback.value = null
  }

  fun setupInitialAdmin(username: String, fullName: String, password: String) {
    viewModelScope.launch {
      _busy.value = true
      _authError.value = null
      val result = authRepository.setupInitialAdmin(username, fullName, password)
      result.onFailure { _authError.value = it.message ?: "Erreur lors de l'initialisation." }
      _busy.value = false
    }
  }

  fun login(username: String, password: String) {
    viewModelScope.launch {
      _busy.value = true
      _authError.value = null
      val result = authRepository.login(username, password)
      result.onFailure { _authError.value = it.message ?: "Connexion impossible." }
      _busy.value = false
    }
  }

  fun logout() {
    viewModelScope.launch {
      authRepository.logout()
      _authError.value = null
    }
  }

  fun loadDemoDataset(autoSignIn: Boolean) {
    viewModelScope.launch {
      _busy.value = true
      _authError.value = null
      val result = restaurantRepository.loadDemoDataset(autoSignInAdmin = autoSignIn)
      result
        .onSuccess { _feedback.value = "Jeu de données de démonstration chargé." }
        .onFailure { _authError.value = it.message ?: "Impossible de charger les données de démonstration." }
      _busy.value = false
    }
  }

  fun clearDemoDataset(actor: UserEntity) {
    viewModelScope.launch {
      _busy.value = true
      val result = restaurantRepository.clearDemoDataset(actor)
      result
        .onSuccess { _feedback.value = "Données de démonstration supprimées." }
        .onFailure { _feedback.value = it.message ?: "Suppression impossible." }
      _busy.value = false
    }
  }

  fun saveSettings(actor: UserEntity, newSettings: RestaurantSettings) {
    if (!RolePermissions.canEditRestaurantSettings(actor.role)) {
      _feedback.value = "Action réservée à l'administrateur."
      return
    }
    viewModelScope.launch {
      _busy.value = true
      preferencesRepository.saveSettings(newSettings)
      _feedback.value = "Paramètres du restaurant enregistrés."
      _busy.value = false
    }
  }
}
