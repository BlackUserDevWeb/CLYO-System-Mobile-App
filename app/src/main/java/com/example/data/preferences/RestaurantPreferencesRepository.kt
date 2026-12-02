package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.RestaurantSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.clyoDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "clyosystem_preferences"
)

class RestaurantPreferencesRepository(private val context: Context) {

  private object Keys {
    val RESTAURANT_NAME = stringPreferencesKey("restaurant_name")
    val LOGO_URI = stringPreferencesKey("logo_uri")
    val ADDRESS = stringPreferencesKey("address")
    val PHONE = stringPreferencesKey("phone")
    val CURRENCY_CODE = stringPreferencesKey("currency_code")
    val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    val TAX_RATE_PERCENT = doublePreferencesKey("tax_rate_percent")
    val RECEIPT_HEADER = stringPreferencesKey("receipt_header")
    val RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
    val OTHER_PAYMENT_LABEL = stringPreferencesKey("other_payment_label")
    val AUTO_DECREMENT_STOCK = booleanPreferencesKey("auto_decrement_stock")
    val CURRENT_USER_ID = longPreferencesKey("current_user_id")
  }

  val settingsFlow: Flow<RestaurantSettings> = context.clyoDataStore.data.map { prefs ->
    RestaurantSettings(
      restaurantName = prefs[Keys.RESTAURANT_NAME] ?: "Clyosystem Restaurant",
      logoUri = prefs[Keys.LOGO_URI]?.takeIf { it.isNotBlank() },
      address = prefs[Keys.ADDRESS] ?: "",
      phone = prefs[Keys.PHONE] ?: "",
      currencyCode = prefs[Keys.CURRENCY_CODE] ?: "XOF",
      currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "FCFA",
      taxRatePercent = prefs[Keys.TAX_RATE_PERCENT] ?: 0.0,
      receiptHeaderInfo = prefs[Keys.RECEIPT_HEADER] ?: "",
      receiptFooterInfo = prefs[Keys.RECEIPT_FOOTER] ?: "Merci de votre visite.",
      otherPaymentMethodLabel = prefs[Keys.OTHER_PAYMENT_LABEL] ?: "Bon / Chèque",
      autoDecrementStock = prefs[Keys.AUTO_DECREMENT_STOCK] ?: true,
    )
  }

  val currentUserIdFlow: Flow<Long?> = context.clyoDataStore.data.map { prefs ->
    prefs[Keys.CURRENT_USER_ID]?.takeIf { it > 0L }
  }

  suspend fun saveSettings(settings: RestaurantSettings) {
    context.clyoDataStore.edit { prefs ->
      prefs[Keys.RESTAURANT_NAME] = settings.restaurantName.trim().ifEmpty { "Clyosystem Restaurant" }
      if (settings.logoUri.isNullOrBlank()) {
        prefs.remove(Keys.LOGO_URI)
      } else {
        prefs[Keys.LOGO_URI] = settings.logoUri
      }
      prefs[Keys.ADDRESS] = settings.address.trim()
      prefs[Keys.PHONE] = settings.phone.trim()
      prefs[Keys.CURRENCY_CODE] = settings.currencyCode.trim().uppercase().ifEmpty { "XOF" }
      prefs[Keys.CURRENCY_SYMBOL] = settings.currencySymbol.trim().ifEmpty { "FCFA" }
      prefs[Keys.TAX_RATE_PERCENT] = settings.taxRatePercent.coerceIn(0.0, 50.0)
      prefs[Keys.RECEIPT_HEADER] = settings.receiptHeaderInfo.trim()
      prefs[Keys.RECEIPT_FOOTER] = settings.receiptFooterInfo.trim()
      prefs[Keys.OTHER_PAYMENT_LABEL] =
        settings.otherPaymentMethodLabel.trim().ifEmpty { "Bon / Chèque" }
      prefs[Keys.AUTO_DECREMENT_STOCK] = settings.autoDecrementStock
    }
  }

  suspend fun setCurrentUserId(userId: Long?) {
    context.clyoDataStore.edit { prefs ->
      if (userId == null || userId <= 0L) {
        prefs.remove(Keys.CURRENT_USER_ID)
      } else {
        prefs[Keys.CURRENT_USER_ID] = userId
      }
    }
  }
}
