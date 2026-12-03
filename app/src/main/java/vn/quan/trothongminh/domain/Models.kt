package vn.quan.trothongminh.domain

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.text.NumberFormat

data class Room(val id: Long = 0, val name: String, val rent: Long,
    val electricityRate: Long, val waterRate: Long, val initialElectricity: Long,
    val initialWater: Long)
data class Tenant(val id: Long = 0, val name: String, val phone: String)
data class Contract(val id: Long = 0, val roomId: Long, val tenantId: Long,
    val start: String, val end: String, val deposit: Long, val active: Boolean = true)
data class Reading(val id: Long = 0, val roomId: Long, val month: String,
    val electricity: Long, val water: Long)
data class Invoice(val id: Long = 0, val roomId: Long, val contractId: Long, val month: String,
    val rent: Long, val electricityUsed: Long, val waterUsed: Long,
    val electricityRate: Long, val waterRate: Long, val paid: Boolean = false) {
    val total: Long get() = Billing.total(rent, electricityUsed, waterUsed, electricityRate, waterRate)
}
data class RentalState(val rooms: List<Room> = emptyList(), val tenants: List<Tenant> = emptyList(),
    val contracts: List<Contract> = emptyList(), val readings: List<Reading> = emptyList(),
    val invoices: List<Invoice> = emptyList())

object Billing {
    fun total(rent: Long, electricity: Long, water: Long, electricRate: Long, waterRate: Long): Long {
        require(listOf(rent, electricity, water, electricRate, waterRate).all { it >= 0 }) {
            "Số tiền và lượng tiêu thụ phải không âm."
        }
        return Math.addExact(rent, Math.addExact(Math.multiplyExact(electricity, electricRate),
            Math.multiplyExact(water, waterRate)))
    }
    fun usage(previous: Long, current: Long): Long {
        require(previous >= 0 && current >= previous) { "Chỉ số mới phải lớn hơn hoặc bằng chỉ số trước." }
        return current - previous
    }
    fun month(value: String): YearMonth = try {
        require(Regex("\\d{4}-\\d{2}").matches(value))
        YearMonth.parse(value)
    } catch (_: Exception) { throw IllegalArgumentException("Tháng phải có dạng YYYY-MM, ví dụ 2026-12.") }
    fun date(value: String): LocalDate = try {
        require(Regex("\\d{4}-\\d{2}-\\d{2}").matches(value))
        LocalDate.parse(value)
    }
        catch (_: Exception) { throw IllegalArgumentException("Ngày phải có dạng YYYY-MM-DD và tồn tại.") }
}

/** Return separate numeric candidates, never concatenate unrelated numbers in an image. */
object MeterCandidates {
    fun parse(text: String): List<Long> = Regex("(?<![\\p{L}\\d.,])\\d{1,9}(?![\\d.,])")
        .findAll(text).mapNotNull { it.value.toLongOrNull() }.distinct().toList()
}

fun money(value: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN")).format(value)
