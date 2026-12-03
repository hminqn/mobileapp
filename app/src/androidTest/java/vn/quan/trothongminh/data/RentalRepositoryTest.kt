package vn.quan.trothongminh.data

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import vn.quan.trothongminh.domain.*

@RunWith(AndroidJUnit4::class)
class RentalRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "rental-instrumentation-test.db"
    private lateinit var repo: RentalRepository
    private var roomId = 0L
    private var tenantId = 0L
    @Before fun setup() {
        context.deleteDatabase(databaseName)
        repo = RentalRepository(context, databaseName)
        repo.saveRoom(Room(name = "P101", rent = 2_500_000, electricityRate = 3500,
            waterRate = 15000, initialElectricity = 1000, initialWater = 100))
        repo.saveTenant(Tenant(name = "Người thuê thử nghiệm", phone = ""))
        roomId = repo.load().rooms.single().id
        tenantId = repo.load().tenants.single().id
        repo.addContract(Contract(roomId = roomId, tenantId = tenantId, start = "2020-01-01",
            end = "2030-12-31", deposit = 2_500_000))
    }
    @After fun cleanup() { repo.close(); context.deleteDatabase(databaseName) }
    private fun rejects(action: () -> Unit) {
        try { action(); fail("Expected validation failure") } catch (_: IllegalArgumentException) { }
    }
    @Test fun invoiceUsesDifferenceAndLocksReading() {
        repo.saveReading(Reading(roomId = roomId, month = "2020-01", electricity = 1100, water = 105))
        repo.createInvoice(roomId, "2020-01")
        assertEquals(2_925_000L, repo.load().invoices.single().total)
        rejects { repo.saveReading(Reading(roomId = roomId, month = "2020-01", electricity = 1200, water = 105)) }
        rejects { repo.createInvoice(roomId, "2020-01") }
        assertEquals(1, repo.load().invoices.size)
    }
    @Test fun changingRatesDoesNotChangeExistingInvoice() {
        repo.saveReading(Reading(roomId = roomId, month = "2020-01", electricity = 1100, water = 105))
        repo.createInvoice(roomId, "2020-01")
        repo.saveRoom(repo.load().rooms.single().copy(rent = 9_000_000, electricityRate = 5000))
        assertEquals(2_925_000L, repo.load().invoices.single().total)
    }
    @Test fun duplicateActiveContractIsRejected() {
        rejects { repo.addContract(Contract(roomId = roomId, tenantId = tenantId,
            start = "2020-02-01", end = "2021-01-01", deposit = 0)) }
        assertEquals(1, repo.load().contracts.size)
    }
    @Test fun invalidReadingDoesNotOverwriteData() {
        repo.saveReading(Reading(roomId = roomId, month = "2020-01", electricity = 1100, water = 105))
        rejects { repo.saveReading(Reading(roomId = roomId, month = "2020-02", electricity = 1090, water = 106)) }
        assertEquals(1, repo.load().readings.size)
    }
    @Test fun cannotSkipReadingMonths() {
        repo.saveReading(Reading(roomId = roomId, month = "2020-01", electricity = 1100, water = 105))
        rejects { repo.saveReading(Reading(roomId = roomId, month = "2020-03", electricity = 1200, water = 110)) }
    }
    @Test fun paymentPersistsAfterReopeningDatabase() {
        repo.saveReading(Reading(roomId = roomId, month = "2020-01", electricity = 1100, water = 105))
        repo.createInvoice(roomId, "2020-01")
        repo.markPaid(repo.load().invoices.single().id)
        repo.close()
        repo = RentalRepository(context, databaseName)
        assertTrue(repo.load().invoices.single().paid)
    }
}
