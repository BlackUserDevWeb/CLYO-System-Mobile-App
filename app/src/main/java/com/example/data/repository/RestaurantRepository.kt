package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ClyoDatabase
import com.example.data.local.dao.CatalogueDao
import com.example.data.local.dao.OrderBillDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.ZoneTableDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductOptionEntity
import com.example.data.local.entity.ProductWithOptions
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.preferences.RestaurantPreferencesRepository
import com.example.domain.model.StockMovementType
import com.example.domain.model.TableStatus
import com.example.domain.model.UserRole
import com.example.domain.security.RolePermissions
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow

data class ProductOptionDraft(
  val name: String,
  val extraPriceMinor: Long,
)

class RestaurantRepository(
  private val database: ClyoDatabase,
  private val userDao: UserDao,
  private val zoneTableDao: ZoneTableDao,
  private val catalogueDao: CatalogueDao,
  private val orderBillDao: OrderBillDao,
  private val preferencesRepository: RestaurantPreferencesRepository,
) {
  val zones: Flow<List<ZoneEntity>> = zoneTableDao.observeZones()
  val tables: Flow<List<RestaurantTableEntity>> = zoneTableDao.observeTables()
  val categories: Flow<List<CategoryEntity>> = catalogueDao.observeCategories()
  val productsWithOptions: Flow<List<ProductWithOptions>> = catalogueDao.observeProductsWithOptions()
  val stockMovements: Flow<List<StockMovementEntity>> = catalogueDao.observeStockMovements()

  suspend fun saveZone(actor: UserEntity, zoneId: Long?, name: String, sortOrder: Int): Result<Long> {
    if (!RolePermissions.canManageZonesAndTables(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("Le nom de la zone est requis."))
    }
    val now = System.currentTimeMillis()
    val id = if (zoneId == null || zoneId == 0L) {
      zoneTableDao.insertZone(ZoneEntity(name = cleanName, sortOrder = sortOrder, updatedAt = now))
    } else {
      val existing = zoneTableDao.getZoneById(zoneId)
        ?: return Result.failure(IllegalArgumentException("Zone introuvable."))
      zoneTableDao.updateZone(existing.copy(name = cleanName, sortOrder = sortOrder, updatedAt = now))
      zoneId
    }
    return Result.success(id)
  }

  suspend fun deleteZone(actor: UserEntity, zone: ZoneEntity): Result<Unit> {
    if (!RolePermissions.canManageZonesAndTables(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    if (zoneTableDao.countTablesInZone(zone.id) > 0) {
      return Result.failure(IllegalStateException("Supprimez ou déplacez d'abord les tables de cette zone."))
    }
    zoneTableDao.deleteZone(zone)
    return Result.success(Unit)
  }

  suspend fun saveTable(
    actor: UserEntity,
    tableId: Long?,
    zoneId: Long,
    name: String,
    capacity: Int,
  ): Result<Long> {
    if (!RolePermissions.canManageZonesAndTables(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("Le nom ou numéro de table est requis."))
    }
    if (capacity < 1 || capacity > 40) {
      return Result.failure(IllegalArgumentException("La capacité doit être comprise entre 1 et 40 couverts."))
    }
    val now = System.currentTimeMillis()
    val id = if (tableId == null || tableId == 0L) {
      zoneTableDao.insertTable(
        RestaurantTableEntity(
          zoneId = zoneId,
          name = cleanName,
          capacity = capacity,
          status = TableStatus.AVAILABLE,
          updatedAt = now,
        )
      )
    } else {
      val existing = zoneTableDao.getTableById(tableId)
        ?: return Result.failure(IllegalArgumentException("Table introuvable."))
      zoneTableDao.updateTable(
        existing.copy(
          zoneId = zoneId,
          name = cleanName,
          capacity = capacity,
          updatedAt = now,
        )
      )
      tableId
    }
    return Result.success(id)
  }

  suspend fun deleteTable(actor: UserEntity, table: RestaurantTableEntity): Result<Unit> {
    if (!RolePermissions.canManageZonesAndTables(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    if (table.status != TableStatus.AVAILABLE) {
      return Result.failure(IllegalStateException("Impossible de supprimer une table occupée ou en attente de paiement."))
    }
    if (orderBillDao.countOrdersForTable(table.id) > 0) {
      return Result.failure(IllegalStateException("Cette table possède un historique de commandes. Désactivez-la ou archivez-la plutôt que de la supprimer."))
    }
    zoneTableDao.deleteTableById(table.id)
    return Result.success(Unit)
  }

  suspend fun saveCategory(
    actor: UserEntity,
    categoryId: Long?,
    name: String,
    description: String,
    sortOrder: Int,
  ): Result<Long> {
    if (!RolePermissions.canManageCatalogue(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("Le nom de la catégorie est requis."))
    }
    val now = System.currentTimeMillis()
    val id = if (categoryId == null || categoryId == 0L) {
      catalogueDao.insertCategory(
        CategoryEntity(
          name = cleanName,
          description = description.trim(),
          sortOrder = sortOrder,
          updatedAt = now,
        )
      )
    } else {
      val existing = catalogueDao.getCategoryById(categoryId)
        ?: return Result.failure(IllegalArgumentException("Catégorie introuvable."))
      catalogueDao.updateCategory(
        existing.copy(
          name = cleanName,
          description = description.trim(),
          sortOrder = sortOrder,
          updatedAt = now,
        )
      )
      categoryId
    }
    return Result.success(id)
  }

  suspend fun deleteCategory(actor: UserEntity, categoryId: Long): Result<Unit> {
    if (!RolePermissions.canManageCatalogue(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    if (catalogueDao.countProductsInCategory(categoryId) > 0) {
      return Result.failure(IllegalStateException("Cette catégorie contient encore des produits."))
    }
    catalogueDao.deleteCategoryById(categoryId)
    return Result.success(Unit)
  }

  suspend fun saveProduct(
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
  ): Result<Long> {
    if (!RolePermissions.canManageCatalogue(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("Le nom du produit est requis."))
    }
    if (priceMinor < 0L) {
      return Result.failure(IllegalArgumentException("Le prix ne peut pas être négatif."))
    }
    val safeInitialStock = initialStock.coerceAtLeast(0)
    val safeThreshold = lowStockThreshold.coerceAtLeast(0)
    val now = System.currentTimeMillis()

    val savedId = database.withTransaction {
      val id = if (productId == null || productId == 0L) {
        val insertedId = catalogueDao.insertProduct(
          ProductEntity(
            categoryId = categoryId,
            name = cleanName,
            description = description.trim(),
            priceMinor = priceMinor,
            imageUri = imageUri?.takeIf { it.isNotBlank() },
            isAvailable = isAvailable,
            trackStock = trackStock,
            initialStock = safeInitialStock,
            stockQuantity = safeInitialStock,
            lowStockThreshold = safeThreshold,
            updatedAt = now,
          )
        )
        if (trackStock && safeInitialStock > 0) {
          catalogueDao.insertStockMovement(
            StockMovementEntity(
              productId = insertedId,
              productName = cleanName,
              movementType = StockMovementType.INITIAL,
              quantityDelta = safeInitialStock,
              previousStock = 0,
              newStock = safeInitialStock,
              reason = "Création du produit",
              userId = actor.id,
              userName = actor.fullName,
              createdAt = now,
            )
          )
        }
        insertedId
      } else {
        val existing = catalogueDao.getProductById(productId)
          ?: throw IllegalArgumentException("Produit introuvable.")
        catalogueDao.updateProduct(
          existing.copy(
            categoryId = categoryId,
            name = cleanName,
            description = description.trim(),
            priceMinor = priceMinor,
            imageUri = imageUri?.takeIf { it.isNotBlank() },
            isAvailable = isAvailable,
            trackStock = trackStock,
            initialStock = safeInitialStock,
            lowStockThreshold = safeThreshold,
            updatedAt = now,
          )
        )
        catalogueDao.deleteOptionsForProduct(productId)
        productId
      }

      val cleanOptions = options
        .filter { it.name.trim().isNotEmpty() }
        .map {
          ProductOptionEntity(
            productId = id,
            name = it.name.trim(),
            extraPriceMinor = it.extraPriceMinor.coerceAtLeast(0L),
            isActive = true,
          )
        }
      if (cleanOptions.isNotEmpty()) {
        catalogueDao.insertOptions(cleanOptions)
      }
      id
    }
    return Result.success(savedId)
  }

  suspend fun toggleProductAvailability(actor: UserEntity, product: ProductEntity): Result<Unit> {
    if (!RolePermissions.canManageCatalogue(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    catalogueDao.updateProduct(
      product.copy(isAvailable = !product.isAvailable, updatedAt = System.currentTimeMillis())
    )
    return Result.success(Unit)
  }

  suspend fun deleteProduct(actor: UserEntity, productId: Long): Result<Unit> {
    if (!RolePermissions.canManageCatalogue(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    if (orderBillDao.countOrderItemsForProduct(productId) > 0) {
      return Result.failure(IllegalStateException("Ce produit est lié à des commandes existantes. Désactivez sa disponibilité plutôt que de le supprimer."))
    }
    catalogueDao.deleteProductById(productId)
    return Result.success(Unit)
  }

  suspend fun adjustStock(
    actor: UserEntity,
    productId: Long,
    movementType: StockMovementType,
    deltaOrAbsolute: Int,
    isAbsoluteSet: Boolean,
    reason: String,
  ): Result<Unit> {
    if (!RolePermissions.canManageStocks(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val cleanReason = reason.trim().ifEmpty { movementType.label }
    return database.withTransaction {
      val product = catalogueDao.getProductById(productId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Produit introuvable."))
      val previous = product.stockQuantity
      val newStock = if (isAbsoluteSet) {
        deltaOrAbsolute.coerceAtLeast(0)
      } else {
        (previous + deltaOrAbsolute).coerceAtLeast(0)
      }
      val actualDelta = newStock - previous
      val now = System.currentTimeMillis()
      catalogueDao.updateProductStock(productId, newStock, now)
      if (movementType == StockMovementType.INITIAL) {
        catalogueDao.updateProduct(product.copy(initialStock = newStock, stockQuantity = newStock, updatedAt = now))
      }
      catalogueDao.insertStockMovement(
        StockMovementEntity(
          productId = productId,
          productName = product.name,
          movementType = movementType,
          quantityDelta = actualDelta,
          previousStock = previous,
          newStock = newStock,
          reason = cleanReason,
          userId = actor.id,
          userName = actor.fullName,
          createdAt = now,
        )
      )
      Result.success(Unit)
    }
  }

  suspend fun loadDemoDataset(autoSignInAdmin: Boolean): Result<Unit> {
    return try {
      database.withTransaction {
        val now = System.currentTimeMillis()
        if (userDao.getUserCount() == 0) {
          val adminHash = PasswordHasher.hashPassword("clyo2026")
          val waiterHash = PasswordHasher.hashPassword("clyo2026")
          val cashierHash = PasswordHasher.hashPassword("clyo2026")

          val adminId = userDao.insert(
            UserEntity(
              username = "admin",
              fullName = "Administrateur Démo",
              role = UserRole.ADMIN,
              passwordHash = adminHash.hashBase64,
              passwordSalt = adminHash.saltBase64,
              isActive = true,
              isDemo = true,
              createdAt = now,
              updatedAt = now,
            )
          )
          userDao.insert(
            UserEntity(
              username = "serveur",
              fullName = "Moussa Koné (Serveur)",
              role = UserRole.WAITER,
              passwordHash = waiterHash.hashBase64,
              passwordSalt = waiterHash.saltBase64,
              isActive = true,
              isDemo = true,
              createdAt = now,
              updatedAt = now,
            )
          )
          userDao.insert(
            UserEntity(
              username = "caissier",
              fullName = "Awa Diallo (Caissier)",
              role = UserRole.CASHIER,
              passwordHash = cashierHash.hashBase64,
              passwordSalt = cashierHash.saltBase64,
              isActive = true,
              isDemo = true,
              createdAt = now,
              updatedAt = now,
            )
          )
          if (autoSignInAdmin) {
            preferencesRepository.setCurrentUserId(adminId)
          }
        }

        val zoneMain = zoneTableDao.insertZone(ZoneEntity(name = "Salle principale", sortOrder = 1, isDemo = true, updatedAt = now))
        val zoneTerrace = zoneTableDao.insertZone(ZoneEntity(name = "Terrasse", sortOrder = 2, isDemo = true, updatedAt = now))
        val zoneFloor = zoneTableDao.insertZone(ZoneEntity(name = "Étage VIP", sortOrder = 3, isDemo = true, updatedAt = now))

        listOf(
          RestaurantTableEntity(zoneId = zoneMain, name = "T1", capacity = 2, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneMain, name = "T2", capacity = 4, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneMain, name = "T3", capacity = 4, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneMain, name = "T4", capacity = 6, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneTerrace, name = "Ter-1", capacity = 4, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneTerrace, name = "Ter-2", capacity = 4, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneTerrace, name = "Ter-3", capacity = 2, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneFloor, name = "VIP-1", capacity = 8, isDemo = true, updatedAt = now),
          RestaurantTableEntity(zoneId = zoneFloor, name = "VIP-2", capacity = 6, isDemo = true, updatedAt = now),
        ).forEach { zoneTableDao.insertTable(it) }

        val catEntrees = catalogueDao.insertCategory(CategoryEntity(name = "Entrées", description = "Salades et mises en bouche", sortOrder = 1, isDemo = true, updatedAt = now))
        val catPlats = catalogueDao.insertCategory(CategoryEntity(name = "Plats chauds", description = "Grillades, poissons et spécialités", sortOrder = 2, isDemo = true, updatedAt = now))
        val catBoissons = catalogueDao.insertCategory(CategoryEntity(name = "Boissons", description = "Jus frais, sodas et eaux", sortOrder = 3, isDemo = true, updatedAt = now))
        val catDesserts = catalogueDao.insertCategory(CategoryEntity(name = "Desserts", description = "Pâtisseries et fruits", sortOrder = 4, isDemo = true, updatedAt = now))

        suspend fun addDemoProduct(
          categoryId: Long,
          name: String,
          desc: String,
          priceXof: Long,
          stock: Int,
          options: List<Pair<String, Long>> = emptyList(),
        ) {
          val pid = catalogueDao.insertProduct(
            ProductEntity(
              categoryId = categoryId,
              name = name,
              description = desc,
              priceMinor = priceXof * 100L,
              isAvailable = true,
              trackStock = true,
              initialStock = stock,
              stockQuantity = stock,
              lowStockThreshold = 5,
              isDemo = true,
              updatedAt = now,
            )
          )
          if (options.isNotEmpty()) {
            catalogueDao.insertOptions(
              options.map { (optName, extraXof) ->
                ProductOptionEntity(productId = pid, name = optName, extraPriceMinor = extraXof * 100L)
              }
            )
          }
        }

        addDemoProduct(catEntrees, "Salade César", "Poulet grillé, croûtons et parmesan", 3500, 24, listOf("Supplément poulet" to 1000L, "Sans croûtons" to 0L))
        addDemoProduct(catEntrees, "Pastels au thon (4 pcs)", "Servis avec sauce tomate pimentée", 2000, 35, listOf("Sauce piment extra" to 300L))
        addDemoProduct(catPlats, "Poulet braisé & Alloco", "Demi-poulet mariné au feu de bois", 5500, 20, listOf("Supplément alloco" to 1000L, "Riz jollof" to 1000L, "Peu épicé" to 0L))
        addDemoProduct(catPlats, "Capitaine grillé", "Poisson frais grillé, citron et légumes", 7500, 14, listOf("Attiéké" to 1000L, "Frites maison" to 1000L))
        addDemoProduct(catPlats, "Burger Clyo Signature", "Steak haché, cheddar affiné, frites", 5000, 18, listOf("Double fromage" to 500L, "Oeuf au plat" to 500L, "Sans oignon" to 0L))
        addDemoProduct(catPlats, "Brochettes de boeuf", "Tendre filet mariné et pommes sautées", 6000, 16, listOf("Sauce poivre" to 500L))
        addDemoProduct(catBoissons, "Jus de Bissap maison", "Frais et légèrement mentholé", 1500, 45, listOf("Sans glaçons" to 0L))
        addDemoProduct(catBoissons, "Jus de Gingembre", "Pressé frais au citron vert", 1500, 40, listOf("Doux" to 0L))
        addDemoProduct(catBoissons, "Eau minérale 1L", "Bouteille fraîche", 1000, 60)
        addDemoProduct(catBoissons, "Café Espresso", "Torréfaction arabica", 1200, 50, listOf("Double espresso" to 800L))
        addDemoProduct(catDesserts, "Fondant au chocolat", "Coeur coulant et boule vanille", 3000, 15, listOf("Boule vanille extra" to 800L))
        addDemoProduct(catDesserts, "Salade de fruits tropicaux", "Mangue, ananas et papaye", 2500, 20)
      }
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun clearDemoDataset(actor: UserEntity): Result<Unit> {
    if (!RolePermissions.canManageUsers(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    return try {
      database.withTransaction {
        catalogueDao.deleteDemoProducts()
        catalogueDao.deleteDemoCategories()
        zoneTableDao.deleteDemoTables()
        zoneTableDao.deleteDemoZones()
        if (!actor.isDemo) {
          userDao.deleteDemoUsers()
        }
      }
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(IllegalStateException("Certaines données de démonstration sont liées à des commandes existantes et n'ont pas pu être supprimées."))
    }
  }
}
