package com.roadwatch.nativeapp.utils

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

fun formatRelativeTime(isoString: String): String {
    return try {
        val instant = Instant.parse(isoString)
        val now = Instant.now()
        val seconds = ChronoUnit.SECONDS.between(instant, now)
        if (seconds < 60) return "just now"
        
        val minutes = ChronoUnit.MINUTES.between(instant, now)
        if (minutes < 60) return "$minutes minute(s) ago"
        
        val hours = ChronoUnit.HOURS.between(instant, now)
        if (hours < 24) return "$hours hour(s) ago"
        
        val days = ChronoUnit.DAYS.between(instant, now)
        if (days < 30) return "$days day(s) ago"
        
        val zdt = instant.atZone(ZoneId.systemDefault())
        val nowZdt = now.atZone(ZoneId.systemDefault())
        val months = ChronoUnit.MONTHS.between(zdt, nowZdt)
        if (months < 12) return "$months month(s) ago"
        
        val years = ChronoUnit.YEARS.between(zdt, nowZdt)
        "$years year(s) ago"
    } catch (e: Exception) {
        isoString
    }
}

fun formatDate(isoString: String): String {
    return try {
        val instant = Instant.parse(isoString)
        val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("en", "IN"))
        formatter.format(instant.atZone(ZoneId.systemDefault()))
    } catch (e: Exception) {
        isoString
    }
}

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return format.format(amount)
}

fun formatNumber(n: Int): String {
    val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return format.format(n)
}

fun getInitials(name: String): String {
    if (name.isBlank()) return ""
    val parts = name.trim().split("\\s+".toRegex())
    if (parts.size == 1) {
        return parts[0].take(1).uppercase()
    }
    return (parts[0].take(1) + parts.last().take(1)).uppercase()
}
