package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.SessionUiState

@Composable
fun LoginScreen(
  sessionState: SessionUiState,
  onLogin: (username: String, password: String) -> Unit,
  onSetupAdmin: (username: String, fullName: String, password: String) -> Unit,
  onLoadDemo: () -> Unit,
  onClearError: () -> Unit,
) {
  val isFirstRun = sessionState.userCount == 0
  var username by remember { mutableStateOf("") }
  var fullName by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .systemBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Brand Header
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.PointOfSale,
                contentDescription = "Logo Clyosystem Mobile",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(26.dp),
              )
            }
          }
          Column {
            Text(
              text = "Clyosystem Mobile",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = sessionState.settings.restaurantName,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = MaterialTheme.shapes.medium,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (isFirstRun) Icons.Outlined.AdminPanelSettings else Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
              Text(
                text = if (isFirstRun) {
                  "Initialisation du poste administrateur"
                } else {
                  "Connexion personnel"
                },
                style = MaterialTheme.typography.titleLarge,
              )
            }

            Text(
              text = if (isFirstRun) {
                "Créez le compte administrateur principal pour sécuriser l'accès local à votre établissement."
              } else {
                "Saisissez votre identifiant et votre mot de passe pour ouvrir votre session."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
              value = username,
              onValueChange = {
                username = it
                onClearError()
              },
              label = { Text("Identifiant") },
              leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("username_input"),
            )

            if (isFirstRun) {
              OutlinedTextField(
                value = fullName,
                onValueChange = {
                  fullName = it
                  onClearError()
                },
                label = { Text("Nom complet") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("fullname_input"),
              )
            }

            OutlinedTextField(
              value = password,
              onValueChange = {
                password = it
                onClearError()
              },
              label = { Text(if (isFirstRun) "Mot de passe (min. 6 caractères)" else "Mot de passe") },
              leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
              trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                  Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) "Masquer" else "Afficher",
                  )
                }
              },
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(
                onDone = {
                  if (isFirstRun) {
                    onSetupAdmin(username, fullName, password)
                  } else {
                    onLogin(username, password)
                  }
                }
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("password_input"),
            )

            if (!sessionState.authError.isNullOrBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
              ) {
                Text(
                  text = sessionState.authError,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                )
              }
            }

            Button(
              onClick = {
                if (isFirstRun) {
                  onSetupAdmin(username, fullName, password)
                } else {
                  onLogin(username, password)
                }
              },
              enabled = !sessionState.busy,
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("login_button"),
            ) {
              if (sessionState.busy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
              } else {
                Text(
                  text = if (isFirstRun) "Créer et démarrer" else "Se connecter",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }

            if (isFirstRun) {
              HorizontalDivider()
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = "Mode découverte (données de démonstration supprimables)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                  onClick = onLoadDemo,
                  enabled = !sessionState.busy,
                  colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("load_demo_button"),
                ) {
                  Icon(Icons.Outlined.RestaurantMenu, contentDescription = null)
                  Spacer(Modifier.width(8.dp))
                  Text("Charger le jeu de démonstration")
                }
              }
            } else if (sessionState.demoUserCount > 0) {
              HorizontalDivider()
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = "Comptes de démonstration actifs (mot de passe : clyo2026)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "admin (Administrateur)  •  serveur (Serveur)  •  caissier (Caissier)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
