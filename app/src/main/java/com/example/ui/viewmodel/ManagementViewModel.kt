package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductWithOptions
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.preferences.RestaurantPreferencesRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.ProductOptionDraft
import com.example.data.repository.RestaurantRepository
import com.example.domain.model.RestaurantSettings
import com.example.domain.model.StockMovementType
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManagementUiState(
  val users: List<UserEntity> = emptyList(),
  val zones: List<ZoneEntity> = emptyList(),
  val tables: List<RestaurantTableEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val products: List<ProductWithOptions> = emptyList(),
  val stockMovements: List<StockMovementEntity> = emptyList(),
  val settings: RestaurantSettings = RestaurantSettings(),
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class ManagementViewModel(
  private val authRepository: AuthRepository,
  private val restaurantRepository: RestaurantRepository,
  private val preferencesRepository: RestaurantPreferencesRepository,
) : ViewModel() {

  private val _feedback = MutableStateFlow<String?>(null)
  private val _error = MutableStateFlow<String?>(null)

  val uiState: StateFlow<ManagementUiState> = combine(
    combine(
      authRepository.allUsers,
      restaurantRepository.zones,
      restaurantRepository.tables,
      restaurantRepository.categories,
    ) { users, zones, tables, categories ->
      listOf(users, zones, tables, categories)
    },
    combine(
      restaurantRepository.productsWithOptions,
      restaurantRepository.stockMovements,
      preferencesRepository.settingsFlow,
      _feedback,
      _error,
    ) { products, movements, settings, feedback, error ->
      listOf(products, movements, settings, feedback, error)
    },
  ) { p1, p2 ->
    @Suppress("UNCHECKED_CAST")
    ManagementUiState(
      users = p1[0] as List<UserEntity>,
      zones = p1[1] as List<ZoneEntity>,
      tables = p1[2] as List<RestaurantTableEntity>,
      categories = p1[3] as List<CategoryEntity>,
      products = p2[0] as List<ProductWithOptions>,
      stockMovements = p2[1] as List<StockMovementEntity>,
      settings = p2[2] as RestaurantSettings,
      feedbackMessage = p2[3] as String?,
      errorMessage = p2[4] as String?,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = ManagementUiState(),
  )

  fun clearMessages() {
    _feedback.value = null
    _error.value = null
  }

  fun createUser(actor: UserEntity, username: String, fullName: String, role: UserRole, password: String) {
    viewModelScope.launch {
      authRepository.createUser(actor, username, fullName, role, password)
        .onSuccess { _feedback.value = "Compte ${it.username} créé." }
        .onFailure { _error.value = it.message ?: "Erreur lors de la création." }
    }
  }

  fun updateUser(
    actor: UserEntity,
    userId: Long,
    fullName: String,
    role: UserRole,
    isActive: Boolean,
    newPassword: String?,
  ) {
    viewModelScope.launch {
      authRepository.updateUser(actor, userId, fullName, role, isActive, newPassword)
        .onSuccess { _feedback.value = "Compte mis à jour." }
        .onFailure { _error.value = it.message ?: "Erreur lors de la mise à jour." }
    }
  }

  fun deleteUser(actor: UserEntity, userId: Long) {
    viewModelScope.launch {
      authRepository.deleteUser(actor, userId)
        .onSuccess { _feedback.value = "Compte supprimé." }
        .onFailure { _error.value = it.message ?: "Suppression impossible." }
    }
  }

  fun saveZone(actor: UserEntity, zoneId: Long?, name: String, sortOrder: Int) {
    viewModelScope.launch {
      restaurantRepository.saveZone(actor, zoneId, name, sortOrder)
        .onSuccess { _feedback.value = "Zone enregistrée." }
        .onFailure { _error.value = it.message ?: "Erreur zone." }
    }
  }

  fun deleteZone(actor: UserEntity, zone: ZoneEntity) {
    viewModelScope.launch {
      restaurantRepository.deleteZone(actor, zone)
        .onSuccess { _feedback.value = "Zone supprimée." }
        .onFailure { _error.value = it.message ?: "Suppression impossible." }
    }
  }

  fun saveTable(actor: UserEntity, tableId: Long?, zoneId: Long, name: String, capacity: Int) {
    viewModelScope.launch {
      restaurantRepository.saveTable(actor, tableId, zoneId, name, capacity)
        .onSuccess { _feedback.value = "Table enregistrée." }
        .onFailure { _error.value = it.message ?: "Erreur table." }
    }
  }

  fun deleteTable(actor: UserEntity, table: RestaurantTableEntity) {
    viewModelScope.launch {
      restaurantRepository.deleteTable(actor, table)
        .onSuccess { _feedback.value = "Table supprimée." }
        .onFailure { _error.value = it.message ?: "Suppression impossible." }
    }
  }

  fun saveCategory(actor: UserEntity, categoryId: Long?, name: String, description: String, sortOrder: Int) {
    viewModelScope.launch {
      restaurantRepository.saveCategory(actor, categoryId, name, description, sortOrder)
        .onSuccess { _feedback.value = "Catégorie enregistrée." }
        .onFailure { _error.value = it.message ?: "Erreur catégorie." }
    }
  }

  fun deleteCategory(actor: UserEntity, categoryId: Long) {
    viewModelScope.launch {
      restaurantRepository.deleteCategory(actor, categoryId)
        .onSuccess { _feedback.value = "Catégorie supprimée." }
        .onFailure { _error.value = it.message ?: "Suppression impossible." }
    }
  }

  fun saveProduct(
    actor: UserEntity,
    productId: Long?,
    categoryId: Long,
    name: String,
    description: String,
    priceMinor: Long,
    imageUri: String?,
    isAvailable: Boolean,
    trackStock: Boolean,
    initialStock: Int,
    lowStockThreshold: Int,
    options: List<ProductOptionDraft>,
  ) {
    viewModelScope.launch {
      restaurantRepository.saveProduct(
        actor = actor,
        productId = productId,
        categoryId = categoryId,
        name = name,
        description = description,
        priceMinor = priceMinor,
        imageUri = imageUri,
        isAvailable = isAvailable,
        trackStock = trackStock,
        initialStock = initialStock,
        lowStockThreshold = lowStockThreshold,
        options = options,
      )
        .onSuccess { _feedback.value = "Produit enregistré." }
        .onFailure { _error.value = it.message ?: "Erreur produit." }
    }
  }

  fun toggleProductAvailability(actor: UserEntity, product: ProductEntity) {
    viewModelScope.launch {
      restaurantRepository.toggleProductAvailability(actor, product)
        .onSuccess {
          val state = if (!product.isAvailable) "activé" else "désactivé"
          _feedback.value = "${product.name} $state."
        }
        .onFailure { _error.value = it.message ?: "Action impossible." }
    }
  }

  fun deleteProduct(actor: UserEntity, productId: Long) {
    viewModelScope.launch {
      restaurantRepository.deleteProduct(actor, productId)
        .onSuccess { _feedback.value = "Produit supprimé." }
        .onFailure { _error.value = it.message ?: "Suppression impossible." }
    }
  }

  fun adjustStock(
    actor: UserEntity,
    productId: Long,
    movementType: StockMovementType,
    deltaOrAbsolute: Int,
    isAbsoluteSet: Boolean,
    reason: String,
  ) {
    viewModelScope.launch {
      restaurantRepository.adjustStock(
        actor = actor,
        productId = productId,
        movementType = movementType,
        deltaOrAbsolute = deltaOrAbsolute,
        isAbsoluteSet = isAbsoluteSet,
        reason = reason,
      )
        .onSuccess { _feedback.value = "Stock mis à jour." }
        .onFailure { _error.value = it.message ?: "Erreur lors de la mise à jour du stock." }
    }
  }
}
