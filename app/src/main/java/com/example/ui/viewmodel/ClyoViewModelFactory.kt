package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.di.AppContainer

class ClyoViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(SessionViewModel::class.java) ->
        SessionViewModel(
          authRepository = container.authRepository,
          restaurantRepository = container.restaurantRepository,
          preferencesRepository = container.preferencesRepository,
        ) as T

      modelClass.isAssignableFrom(OperationsViewModel::class.java) ->
        OperationsViewModel(
          restaurantRepository = container.restaurantRepository,
          posRepository = container.posRepository,
          preferencesRepository = container.preferencesRepository,
        ) as T

      modelClass.isAssignableFrom(ManagementViewModel::class.java) ->
        ManagementViewModel(
          authRepository = container.authRepository,
          restaurantRepository = container.restaurantRepository,
          preferencesRepository = container.preferencesRepository,
        ) as T

      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
