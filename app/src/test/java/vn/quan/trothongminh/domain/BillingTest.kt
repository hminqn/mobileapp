package vn.quan.trothongminh.domain

import org.junit.Assert.*
import org.junit.Test

class BillingTest {
    @Test fun billIncludesRentAndBothUtilities() {
        assertEquals(2_925_000L, Billing.total(2_500_000, 100, 5, 3_500, 15_000))
    }
    @Test fun unchangedMetersOnlyChargeRent() {
        assertEquals(2_500_000L, Billing.total(2_500_000, 0, 0, 3_500, 15_000))
    }
    @Test fun usageSubtractsPreviousReading() { assertEquals(125L, Billing.usage(1000, 1125)) }
    @Test(expected = IllegalArgumentException::class)
    fun decreasingMeterIsRejected() { Billing.usage(1000, 999) }
    @Test(expected = IllegalArgumentException::class)
    fun negativeRateIsRejected() { Billing.total(1, 1, 1, -1, 1) }
    @Test(expected = ArithmeticException::class)
    fun overflowIsRejected() { Billing.total(Long.MAX_VALUE, 1, 0, 1, 1) }
    @Test(expected = IllegalArgumentException::class)
    fun invalidMonthIsRejected() { Billing.month("2026-13") }
    @Test(expected = IllegalArgumentException::class)
    fun unpaddedMonthIsRejected() { Billing.month("2026-1") }
    @Test(expected = IllegalArgumentException::class)
    fun impossibleDateIsRejected() { Billing.date("2026-02-30") }
    @Test fun ocrKeepsCandidatesSeparate() {
        assertEquals(listOf(12345L, 678L), MeterCandidates.parse("kWh 0012345\nSN: 678\n0012345"))
    }
    @Test fun ocrDoesNotConvertDecimalPartsToWholeReadings() {
        assertEquals(listOf(42L), MeterCandidates.parse("123.45 67,89 42"))
    }
    @Test fun ocrDoesNotExtractDigitsFromModelNames() {
        assertEquals(emptyList<Long>(), MeterCandidates.parse("AB1234 1234567890"))
    }
}
