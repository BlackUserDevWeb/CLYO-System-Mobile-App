package com.example.domain.finance

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class BillTotals(
  val subtotalMinor: Long,
  val discountMinor: Long,
  val taxableBaseMinor: Long,
  val taxMinor: Long,
  val totalMinor: Long,
)

object MoneyCalculator {
  private val HUNDRED = BigDecimal(100)

  fun decimalPlacesForCurrency(currencyCode: String): Int {
    return when (currencyCode.uppercase(Locale.ROOT)) {
      "XOF", "XAF", "GNF", "JPY", "KRW" -> 0
      else -> 2
    }
  }

  fun stepMinorUnit(currencyCode: String): Long {
    return if (decimalPlacesForCurrency(currencyCode) == 0) 100L else 1L
  }

  fun calculateBillTotals(
    subtotalMinor: Long,
    discountMinor: Long,
    taxRatePercent: Double,
    currencyCode: String,
  ): BillTotals {
    val safeSubtotal = subtotalMinor.coerceAtLeast(0L)
    val safeDiscount = discountMinor.coerceIn(0L, safeSubtotal)
    val taxableMinor = safeSubtotal - safeDiscount
    val step = stepMinorUnit(currencyCode)

    val taxMinor = if (taxRatePercent <= 0.0 || taxableMinor == 0L) {
      0L
    } else {
      val taxableMajor = BigDecimal(taxableMinor).divide(HUNDRED, 6, RoundingMode.HALF_UP)
      val rate = BigDecimal.valueOf(taxRatePercent).divide(HUNDRED, 6, RoundingMode.HALF_UP)
      val rawTaxMajor = taxableMajor.multiply(rate)
      val decimals = decimalPlacesForCurrency(currencyCode)
      val roundedTaxMajor = rawTaxMajor.setScale(decimals, RoundingMode.HALF_UP)
      val computed = roundedTaxMajor.multiply(HUNDRED).longValueExact()
      (computed / step) * step
    }

    val totalMinor = taxableMinor + taxMinor
    return BillTotals(
      subtotalMinor = safeSubtotal,
      discountMinor = safeDiscount,
      taxableBaseMinor = taxableMinor,
      taxMinor = taxMinor,
      totalMinor = totalMinor,
    )
  }

  fun calculatePercentDiscountMinor(
    subtotalMinor: Long,
    discountPercent: Int,
    currencyCode: String,
  ): Long {
    if (discountPercent <= 0 || subtotalMinor <= 0L) return 0L
    val clamped = discountPercent.coerceIn(0, 100)
    val decimals = decimalPlacesForCurrency(currencyCode)
    val major = BigDecimal(subtotalMinor).divide(HUNDRED, 6, RoundingMode.HALF_UP)
    val pct = BigDecimal(clamped).divide(HUNDRED, 6, RoundingMode.HALF_UP)
    val discountMajor = major.multiply(pct).setScale(decimals, RoundingMode.HALF_UP)
    return discountMajor.multiply(HUNDRED).longValueExact().coerceIn(0L, subtotalMinor)
  }

  /**
   * Divides [remainingMinor] into [splitCount] parts with zero rounding loss.
   * The sum of the returned list is guaranteed to equal [remainingMinor].
   */
  fun calculateSplitShares(
    remainingMinor: Long,
    splitCount: Int,
    currencyCode: String,
  ): List<Long> {
    if (remainingMinor <= 0L) return emptyList()
    val count = splitCount.coerceAtLeast(1)
    if (count == 1) return listOf(remainingMinor)

    val step = stepMinorUnit(currencyCode)
    val totalUnits = remainingMinor / step
    val baseUnits = totalUnits / count
    val remainderUnits = (totalUnits % count).toInt()
    val leftoverSubMinor = remainingMinor % step

    return List(count) { index ->
      val extraUnit = if (index < remainderUnits) 1L else 0L
      val tail = if (index == 0) leftoverSubMinor else 0L
      (baseUnits + extraUnit) * step + tail
    }
  }

  fun parseMajorToMinor(input: String, currencyCode: String): Long? {
    val normalized = input.trim().replace(" ", "").replace(",", ".")
    if (normalized.isEmpty()) return null
    return try {
      val bd = BigDecimal(normalized)
      if (bd < BigDecimal.ZERO) return null
      val decimals = decimalPlacesForCurrency(currencyCode)
      val scaled = bd.setScale(decimals, RoundingMode.HALF_UP)
      scaled.multiply(HUNDRED).longValueExact()
    } catch (_: Exception) {
      null
    }
  }

  fun minorToEditableString(amountMinor: Long, currencyCode: String): String {
    val decimals = decimalPlacesForCurrency(currencyCode)
    val bd = BigDecimal(amountMinor).divide(HUNDRED, decimals, RoundingMode.HALF_UP)
    return bd.toPlainString()
  }

  fun format(amountMinor: Long, currencyCode: String, currencySymbol: String): String {
    val decimals = decimalPlacesForCurrency(currencyCode)
    val bd = BigDecimal(amountMinor).divide(HUNDRED, decimals, RoundingMode.HALF_UP)
    val symbols = DecimalFormatSymbols(Locale.FRANCE).apply {
      groupingSeparator = ' '
      decimalSeparator = ','
    }
    val pattern = if (decimals == 0) "#,##0" else "#,##0.00"
    val df = DecimalFormat(pattern, symbols)
    val symbol = currencySymbol.ifBlank { currencyCode }
    return "${df.format(bd)} $symbol"
  }
}
