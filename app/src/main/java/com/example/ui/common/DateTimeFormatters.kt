package com.example.ui.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateTimeFormatters {
  private val zone = ZoneId.systemDefault()
  private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
  private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
  private val dateTimeFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

  fun formatTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(zone).format(timeFmt)

  fun formatDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(zone).format(dateFmt)

  fun formatDateTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(zone).format(dateTimeFmt)

  fun toLocalDate(epochMillis: Long): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
}
