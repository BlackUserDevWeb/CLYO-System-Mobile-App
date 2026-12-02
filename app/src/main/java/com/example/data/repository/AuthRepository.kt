package com.example.data.repository

import com.example.data.local.dao.UserDao
import com.example.data.local.entity.UserEntity
import com.example.data.preferences.RestaurantPreferencesRepository
import com.example.domain.model.UserRole
import com.example.domain.security.RolePermissions
import com.example.security.PasswordHasher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class AuthRepository(
  private val userDao: UserDao,
  private val preferencesRepository: RestaurantPreferencesRepository,
) {
  val allUsers: Flow<List<UserEntity>> = userDao.observeAllUsers()
  val userCount: Flow<Int> = userDao.observeUserCount()
  val demoUserCount: Flow<Int> = userDao.observeDemoUserCount()

  @OptIn(ExperimentalCoroutinesApi::class)
  val currentUser: Flow<UserEntity?> = preferencesRepository.currentUserIdFlow.flatMapLatest { id ->
    if (id == null) flowOf(null) else userDao.observeById(id)
  }

  suspend fun setupInitialAdmin(
    username: String,
    fullName: String,
    password: String,
  ): Result<UserEntity> {
    val cleanUser = username.trim()
    val cleanName = fullName.trim()
    if (cleanUser.length < 3) {
      return Result.failure(IllegalArgumentException("L'identifiant doit contenir au moins 3 caractères."))
    }
    if (cleanName.length < 2) {
      return Result.failure(IllegalArgumentException("Veuillez saisir le nom complet."))
    }
    if (password.length < 6) {
      return Result.failure(IllegalArgumentException("Le mot de passe doit contenir au moins 6 caractères."))
    }
    if (userDao.getUserCount() > 0) {
      return Result.failure(IllegalStateException("Un compte administrateur existe déjà."))
    }

    val hashed = PasswordHasher.hashPassword(password)
    val entity = UserEntity(
      username = cleanUser,
      fullName = cleanName,
      role = UserRole.ADMIN,
      passwordHash = hashed.hashBase64,
      passwordSalt = hashed.saltBase64,
      isActive = true,
      isDemo = false,
    )
    val id = userDao.insert(entity)
    val saved = entity.copy(id = id)
    preferencesRepository.setCurrentUserId(id)
    return Result.success(saved)
  }

  suspend fun login(username: String, password: String): Result<UserEntity> {
    val cleanUser = username.trim()
    if (cleanUser.isEmpty() || password.isEmpty()) {
      return Result.failure(IllegalArgumentException("Identifiant et mot de passe requis."))
    }
    val user = userDao.getByUsername(cleanUser)
      ?: return Result.failure(IllegalArgumentException("Identifiant ou mot de passe incorrect."))
    if (!user.isActive) {
      return Result.failure(IllegalStateException("Ce compte est désactivé. Contactez un administrateur."))
    }
    if (!PasswordHasher.verifyPassword(password, user.passwordHash, user.passwordSalt)) {
      return Result.failure(IllegalArgumentException("Identifiant ou mot de passe incorrect."))
    }
    preferencesRepository.setCurrentUserId(user.id)
    return Result.success(user)
  }

  suspend fun logout() {
    preferencesRepository.setCurrentUserId(null)
  }

  suspend fun createUser(
    actor: UserEntity,
    username: String,
    fullName: String,
    role: UserRole,
    password: String,
  ): Result<UserEntity> {
    if (!RolePermissions.canManageUsers(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val cleanUser = username.trim()
    val cleanName = fullName.trim()
    if (cleanUser.length < 3) {
      return Result.failure(IllegalArgumentException("L'identifiant doit contenir au moins 3 caractères."))
    }
    if (cleanName.length < 2) {
      return Result.failure(IllegalArgumentException("Le nom complet est requis."))
    }
    if (password.length < 6) {
      return Result.failure(IllegalArgumentException("Le mot de passe doit contenir au moins 6 caractères."))
    }
    if (userDao.getByUsername(cleanUser) != null) {
      return Result.failure(IllegalArgumentException("Cet identifiant est déjà utilisé."))
    }

    val hashed = PasswordHasher.hashPassword(password)
    val user = UserEntity(
      username = cleanUser,
      fullName = cleanName,
      role = role,
      passwordHash = hashed.hashBase64,
      passwordSalt = hashed.saltBase64,
      isActive = true,
      isDemo = false,
    )
    val id = userDao.insert(user)
    return Result.success(user.copy(id = id))
  }

  suspend fun updateUser(
    actor: UserEntity,
    userId: Long,
    fullName: String,
    role: UserRole,
    isActive: Boolean,
    newPassword: String?,
  ): Result<Unit> {
    if (!RolePermissions.canManageUsers(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    val existing = userDao.getById(userId)
      ?: return Result.failure(IllegalArgumentException("Utilisateur introuvable."))
    val cleanName = fullName.trim()
    if (cleanName.length < 2) {
      return Result.failure(IllegalArgumentException("Le nom complet est requis."))
    }
    if (existing.role == UserRole.ADMIN && (!isActive || role != UserRole.ADMIN)) {
      val adminCount = userDao.countActiveByRole(UserRole.ADMIN)
      if (adminCount <= 1) {
        return Result.failure(IllegalStateException("Impossible de désactiver ou rétrograder le dernier administrateur actif."))
      }
    }
    if (existing.id == actor.id && !isActive) {
      return Result.failure(IllegalStateException("Vous ne pouvez pas désactiver votre propre session."))
    }

    val hashed = if (!newPassword.isNullOrBlank()) {
      if (newPassword.length < 6) {
        return Result.failure(IllegalArgumentException("Le nouveau mot de passe doit contenir au moins 6 caractères."))
      }
      PasswordHasher.hashPassword(newPassword)
    } else null

    userDao.update(
      existing.copy(
        fullName = cleanName,
        role = role,
        isActive = isActive,
        passwordHash = hashed?.hashBase64 ?: existing.passwordHash,
        passwordSalt = hashed?.saltBase64 ?: existing.passwordSalt,
        updatedAt = System.currentTimeMillis(),
      )
    )
    return Result.success(Unit)
  }

  suspend fun deleteUser(actor: UserEntity, userId: Long): Result<Unit> {
    if (!RolePermissions.canManageUsers(actor.role)) {
      return Result.failure(SecurityException("Action réservée à l'administrateur."))
    }
    if (actor.id == userId) {
      return Result.failure(IllegalStateException("Vous ne pouvez pas supprimer votre propre compte."))
    }
    val existing = userDao.getById(userId)
      ?: return Result.failure(IllegalArgumentException("Utilisateur introuvable."))
    if (existing.role == UserRole.ADMIN && existing.isActive) {
      val adminCount = userDao.countActiveByRole(UserRole.ADMIN)
      if (adminCount <= 1) {
        return Result.failure(IllegalStateException("Impossible de supprimer le dernier administrateur actif."))
      }
    }
    userDao.deleteById(userId)
    return Result.success(Unit)
  }
}
