package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.RestaurantSettings
import com.example.domain.model.UserRole
import com.example.domain.security.RolePermissions
import com.example.ui.common.ConfirmActionDialog
import com.example.ui.common.StatusPill
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.viewmodel.ManagementUiState

@Composable
fun MoreHubScreen(
  currentUser: UserEntity,
  onOpenCatalogue: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenStocks: () -> Unit,
  onOpenStatistics: () -> Unit,
  onOpenManageTables: () -> Unit,
  onOpenUsers: () -> Unit,
  onOpenSettings: () -> Unit,
  onLogout: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(currentUser.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              "${currentUser.username} • ${currentUser.role.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.testTag("logout_btn"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Quitter")
          }
        }
      }
    }

    item {
      HubActionCard(
        icon = Icons.Outlined.RestaurantMenu,
        title = "Catalogue des produits",
        subtitle = if (RolePermissions.canManageCatalogue(currentUser.role)) {
          "Gérer les catégories, plats, options et disponibilités"
        } else {
          "Consulter la carte et les disponibilités"
        },
        onClick = onOpenCatalogue,
      )
    }

    if (RolePermissions.canViewTransactionHistory(currentUser.role)) {
      item {
        HubActionCard(
          icon = Icons.Outlined.History,
          title = "Historique & Transactions",
          subtitle = "Commandes terminées, annulées et journal des paiements",
          onClick = onOpenHistory,
        )
      }
    }

    if (RolePermissions.canManageStocks(currentUser.role)) {
      item {
        HubActionCard(
          icon = Icons.Outlined.Inventory2,
          title = "Gestion des stocks",
          subtitle = "Stocks initiaux, ajustements et mouvements",
          onClick = onOpenStocks,
        )
      }
    }

    if (RolePermissions.canViewStatistics(currentUser.role)) {
      item {
        HubActionCard(
          icon = Icons.Outlined.BarChart,
          title = "Statistiques",
          subtitle = "Chiffre d'affaires, meilleures ventes et modes de paiement",
          onClick = onOpenStatistics,
        )
      }
    }

    if (RolePermissions.canManageZonesAndTables(currentUser.role)) {
      item {
        HubActionCard(
          icon = Icons.Outlined.TableRestaurant,
          title = "Zones et tables",
          subtitle = "Créer les salles, terrasses et numéros de table",
          onClick = onOpenManageTables,
        )
      }
    }

    if (RolePermissions.canManageUsers(currentUser.role)) {
      item {
        HubActionCard(
          icon = Icons.Outlined.Group,
          title = "Utilisateurs & Rôles",
          subtitle = "Gérer les comptes Administrateur, Serveur et Caissier",
          onClick = onOpenUsers,
        )
      }
    }

    if (RolePermissions.canEditRestaurantSettings(currentUser.role)) {
      item {
        HubActionCard(
          icon = Icons.Outlined.Settings,
          title = "Paramètres du restaurant",
          subtitle = "Établissement, devise (XOF), taxes, additions et démo",
          onClick = onOpenSettings,
        )
      }
    }
  }
}

@Composable
private fun HubActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(
  currentUser: UserEntity,
  uiState: ManagementUiState,
  onCreateUser: (username: String, fullName: String, role: UserRole, password: String) -> Unit,
  onUpdateUser: (userId: Long, fullName: String, role: UserRole, isActive: Boolean, newPassword: String?) -> Unit,
  onDeleteUser: (Long) -> Unit,
  onBack: () -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var editingUser by remember { mutableStateOf<UserEntity?>(null) }
  var deletingUser by remember { mutableStateOf<UserEntity?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Utilisateurs & Permissions") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
        actions = {
          IconButton(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("add_user_btn")) {
            Icon(Icons.Outlined.Add, contentDescription = "Ajouter un utilisateur")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(uiState.users, key = { it.id }) { user ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(user.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text("${user.username} • ${user.role.label}", style = MaterialTheme.typography.bodySmall)
              StatusPill(
                text = if (user.isActive) "Actif" else "Désactivé",
                foreground = if (user.isActive) StatusGreen else StatusRed,
                background = if (user.isActive) StatusGreenBg else StatusRedBg,
              )
            }
            Row {
              IconButton(onClick = { editingUser = user }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Modifier")
              }
              if (user.id != currentUser.id) {
                IconButton(onClick = { deletingUser = user }) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    UserFormDialog(
      existing = null,
      onSave = { username, fullName, role, _, password ->
        onCreateUser(username, fullName, role, password.orEmpty())
        showCreateDialog = false
      },
      onDismiss = { showCreateDialog = false },
    )
  }

  editingUser?.let { u ->
    UserFormDialog(
      existing = u,
      onSave = { _, fullName, role, isActive, newPassword ->
        onUpdateUser(u.id, fullName, role, isActive, newPassword)
        editingUser = null
      },
      onDismiss = { editingUser = null },
    )
  }

  deletingUser?.let { u ->
    ConfirmActionDialog(
      title = "Supprimer l'utilisateur",
      message = "Voulez-vous supprimer le compte \"${u.fullName}\" ?",
      confirmLabel = "Supprimer",
      onConfirm = {
        onDeleteUser(u.id)
        deletingUser = null
      },
      onDismiss = { deletingUser = null },
    )
  }
}

@Composable
private fun UserFormDialog(
  existing: UserEntity?,
  onSave: (username: String, fullName: String, role: UserRole, isActive: Boolean, password: String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var username by remember { mutableStateOf(existing?.username ?: "") }
  var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
  var role by remember { mutableStateOf(existing?.role ?: UserRole.WAITER) }
  var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
  var password by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Nouveau compte" else "Modifier ${existing.username}") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (existing == null) {
          OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Identifiant (min. 3 car.)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Nom complet") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Rôle", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          UserRole.entries.forEach { r ->
            FilterChip(
              selected = role == r,
              onClick = { role = r },
              label = { Text(r.label) },
            )
          }
        }
        if (existing != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Compte actif")
            Switch(checked = isActive, onCheckedChange = { isActive = it })
          }
        }
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(if (existing == null) "Mot de passe (min. 6 car.)" else "Nouveau mot de passe (optionnel)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      val valid = fullName.trim().length >= 2 &&
        (existing != null || (username.trim().length >= 3 && password.length >= 6)) &&
        (existing == null || password.isEmpty() || password.length >= 6)
      Button(
        onClick = { onSave(username, fullName, role, isActive, password.ifEmpty { null }) },
        enabled = valid,
      ) {
        Text("Enregistrer")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageZonesTablesScreen(
  uiState: ManagementUiState,
  onSaveZone: (Long?, String, Int) -> Unit,
  onDeleteZone: (ZoneEntity) -> Unit,
  onSaveTable: (Long?, Long, String, Int) -> Unit,
  onDeleteTable: (RestaurantTableEntity) -> Unit,
  onBack: () -> Unit,
) {
  var editingZone by remember { mutableStateOf<ZoneEntity?>(null) }
  var creatingZone by remember { mutableStateOf(false) }
  var editingTable by remember { mutableStateOf<RestaurantTableEntity?>(null) }
  var creatingTable by remember { mutableStateOf(false) }
  var deletingZone by remember { mutableStateOf<ZoneEntity?>(null) }
  var deletingTable by remember { mutableStateOf<RestaurantTableEntity?>(null) }

  val zoneMap = remember(uiState.zones) { uiState.zones.associateBy { it.id } }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Zones & Tables") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = { creatingZone = true },
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Zone")
          }
          Button(
            onClick = { creatingTable = true },
            enabled = uiState.zones.isNotEmpty(),
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Table")
          }
        }
      }

      item {
        Text("Zones (${uiState.zones.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }

      items(uiState.zones, key = { "z_${it.id}" }) { zone ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(zone.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Row {
              IconButton(onClick = { editingZone = zone }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Modifier zone")
              }
              IconButton(onClick = { deletingZone = zone }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer zone", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }

      item {
        Text("Tables (${uiState.tables.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }

      items(uiState.tables, key = { "t_${it.id}" }) { table ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${table.name} (${table.capacity} places)", fontWeight = FontWeight.SemiBold)
              Text(
                "${zoneMap[table.zoneId]?.name ?: "Zone"} • ${table.status.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row {
              IconButton(onClick = { editingTable = table }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Modifier table")
              }
              IconButton(onClick = { deletingTable = table }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer table", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }

  if (creatingZone || editingZone != null) {
    var zName by remember(editingZone) { mutableStateOf(editingZone?.name ?: "") }
    AlertDialog(
      onDismissRequest = {
        creatingZone = false
        editingZone = null
      },
      title = { Text(if (editingZone == null) "Nouvelle zone" else "Modifier la zone") },
      text = {
        OutlinedTextField(
          value = zName,
          onValueChange = { zName = it },
          label = { Text("Nom de la zone (ex: Salle, Terrasse)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveZone(editingZone?.id, zName, editingZone?.sortOrder ?: (uiState.zones.size + 1))
            creatingZone = false
            editingZone = null
          },
          enabled = zName.isNotBlank(),
        ) { Text("Enregistrer") }
      },
      dismissButton = {
        TextButton(onClick = {
          creatingZone = false
          editingZone = null
        }) { Text("Annuler") }
      },
    )
  }

  if (creatingTable || editingTable != null) {
    var tName by remember(editingTable) { mutableStateOf(editingTable?.name ?: "") }
    var tCapacity by remember(editingTable) { mutableStateOf((editingTable?.capacity ?: 4).toString()) }
    var tZoneId by remember(editingTable) { mutableStateOf(editingTable?.zoneId ?: uiState.zones.firstOrNull()?.id ?: 0L) }
    var zoneExpanded by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = {
        creatingTable = false
        editingTable = null
      },
      title = { Text(if (editingTable == null) "Nouvelle table" else "Modifier la table") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          ExposedDropdownMenuBox(
            expanded = zoneExpanded,
            onExpandedChange = { zoneExpanded = !zoneExpanded },
          ) {
            OutlinedTextField(
              value = zoneMap[tZoneId]?.name ?: "Zone",
              onValueChange = {},
              readOnly = true,
              label = { Text("Zone") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = zoneExpanded) },
              modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = zoneExpanded, onDismissRequest = { zoneExpanded = false }) {
              uiState.zones.forEach { z ->
                DropdownMenuItem(
                  text = { Text(z.name) },
                  onClick = {
                    tZoneId = z.id
                    zoneExpanded = false
                  },
                )
              }
            }
          }
          OutlinedTextField(
            value = tName,
            onValueChange = { tName = it },
            label = { Text("Nom / Numéro (ex: T1, VIP-2)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = tCapacity,
            onValueChange = { tCapacity = it },
            label = { Text("Capacité (couverts)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        val cap = tCapacity.trim().toIntOrNull()
        Button(
          onClick = {
            if (cap != null) {
              onSaveTable(editingTable?.id, tZoneId, tName, cap)
              creatingTable = false
              editingTable = null
            }
          },
          enabled = tName.isNotBlank() && cap != null && cap > 0 && tZoneId > 0L,
        ) { Text("Enregistrer") }
      },
      dismissButton = {
        TextButton(onClick = {
          creatingTable = false
          editingTable = null
        }) { Text("Annuler") }
      },
    )
  }

  deletingZone?.let { z ->
    ConfirmActionDialog(
      title = "Supprimer la zone",
      message = "Supprimer la zone \"${z.name}\" ?",
      confirmLabel = "Supprimer",
      onConfirm = {
        onDeleteZone(z)
        deletingZone = null
      },
      onDismiss = { deletingZone = null },
    )
  }

  deletingTable?.let { t ->
    ConfirmActionDialog(
      title = "Supprimer la table",
      message = "Supprimer la table \"${t.name}\" ?",
      confirmLabel = "Supprimer",
      onConfirm = {
        onDeleteTable(t)
        deletingTable = null
      },
      onDismiss = { deletingTable = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  settings: RestaurantSettings,
  hasDemoData: Boolean,
  onSaveSettings: (RestaurantSettings) -> Unit,
  onLoadDemo: () -> Unit,
  onClearDemo: () -> Unit,
  onBack: () -> Unit,
) {
  var name by remember(settings) { mutableStateOf(settings.restaurantName) }
  var logoUri by remember(settings) { mutableStateOf(settings.logoUri) }
  var address by remember(settings) { mutableStateOf(settings.address) }
  var phone by remember(settings) { mutableStateOf(settings.phone) }
  var currencyCode by remember(settings) { mutableStateOf(settings.currencyCode) }
  var currencySymbol by remember(settings) { mutableStateOf(settings.currencySymbol) }
  var taxRate by remember(settings) { mutableStateOf(settings.taxRatePercent.toString()) }
  var receiptHeader by remember(settings) { mutableStateOf(settings.receiptHeaderInfo) }
  var receiptFooter by remember(settings) { mutableStateOf(settings.receiptFooterInfo) }
  var otherPayLabel by remember(settings) { mutableStateOf(settings.otherPaymentMethodLabel) }
  var autoDecrement by remember(settings) { mutableStateOf(settings.autoDecrementStock) }
  var showClearDemoConfirm by remember { mutableStateOf(false) }

  val logoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) logoUri = uri.toString()
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Paramètres du restaurant") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Nom du restaurant") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!logoUri.isNullOrBlank()) {
          AsyncImage(
            model = logoUri,
            contentDescription = "Logo établissement",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(48.dp)
              .clip(MaterialTheme.shapes.small),
          )
        }
        OutlinedButton(
          onClick = {
            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
        ) {
          Icon(Icons.Outlined.Image, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(if (logoUri == null) "Choisir un logo" else "Changer le logo")
        }
        if (logoUri != null) {
          TextButton(onClick = { logoUri = null }) { Text("Retirer") }
        }
      }

      OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        label = { Text("Adresse") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("Téléphone") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = currencyCode,
          onValueChange = { currencyCode = it },
          label = { Text("Devise (ISO, ex: XOF)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = currencySymbol,
          onValueChange = { currencySymbol = it },
          label = { Text("Symbole (ex: FCFA)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = currencyCode.equals("XOF", ignoreCase = true),
          onClick = {
            currencyCode = "XOF"
            currencySymbol = "FCFA"
          },
          label = { Text("XOF (FCFA)") },
        )
        FilterChip(
          selected = currencyCode.equals("EUR", ignoreCase = true),
          onClick = {
            currencyCode = "EUR"
            currencySymbol = "€"
          },
          label = { Text("EUR (€)") },
        )
        FilterChip(
          selected = currencyCode.equals("USD", ignoreCase = true),
          onClick = {
            currencyCode = "USD"
            currencySymbol = "$"
          },
          label = { Text("USD ($)") },
        )
      }

      OutlinedTextField(
        value = taxRate,
        onValueChange = { taxRate = it },
        label = { Text("Taux de taxe / TVA (%)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = otherPayLabel,
        onValueChange = { otherPayLabel = it },
        label = { Text("Libellé mode de paiement \"Autre\"") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = receiptHeader,
        onValueChange = { receiptHeader = it },
        label = { Text("En-tête des additions (ex: NIF / RCCM)") },
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = receiptFooter,
        onValueChange = { receiptFooter = it },
        label = { Text("Pied de page des additions") },
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Décrémentation automatique du stock", fontWeight = FontWeight.SemiBold)
          Text(
            "Déduit automatiquement les quantités vendues lors de la validation d'une commande.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = autoDecrement, onCheckedChange = { autoDecrement = it })
      }

      Button(
        onClick = {
          onSaveSettings(
            RestaurantSettings(
              restaurantName = name,
              logoUri = logoUri,
              address = address,
              phone = phone,
              currencyCode = currencyCode,
              currencySymbol = currencySymbol,
              taxRatePercent = taxRate.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 0.0,
              receiptHeaderInfo = receiptHeader,
              receiptFooterInfo = receiptFooter,
              otherPaymentMethodLabel = otherPayLabel,
              autoDecrementStock = autoDecrement,
            )
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("save_settings_btn"),
      ) {
        Text("Enregistrer les paramètres")
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

      Text("Données de démonstration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onLoadDemo, modifier = Modifier.weight(1f)) {
          Text("Charger démo")
        }
        if (hasDemoData) {
          OutlinedButton(
            onClick = { showClearDemoConfirm = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.weight(1f),
          ) {
            Text("Supprimer démo")
          }
        }
      }
    }
  }

  if (showClearDemoConfirm) {
    ConfirmActionDialog(
      title = "Supprimer les données de démonstration",
      message = "Les zones, tables, produits et comptes marqués comme démonstration (sans commandes actives liées) seront supprimés.",
      confirmLabel = "Supprimer",
      onConfirm = {
        onClearDemo()
        showClearDemoConfirm = false
      },
      onDismiss = { showClearDemoConfirm = false },
    )
  }
}
