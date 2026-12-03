package vn.quan.trothongminh.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import vn.quan.trothongminh.domain.*
import java.time.YearMonth

class RentalRepository(context: Context, databaseName: String = "rental.db") : SQLiteOpenHelper(context, databaseName, null, 1) {
    override fun onConfigure(db: SQLiteDatabase) { db.setForeignKeyConstraintsEnabled(true) }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE rooms(id INTEGER PRIMARY KEY, name TEXT NOT NULL COLLATE NOCASE UNIQUE,
            rent INTEGER NOT NULL, electricityRate INTEGER NOT NULL, waterRate INTEGER NOT NULL,
            initialElectricity INTEGER NOT NULL, initialWater INTEGER NOT NULL)""")
        db.execSQL("CREATE TABLE tenants(id INTEGER PRIMARY KEY, name TEXT NOT NULL, phone TEXT NOT NULL)")
        db.execSQL("""CREATE TABLE contracts(id INTEGER PRIMARY KEY, roomId INTEGER NOT NULL REFERENCES rooms(id),
            tenantId INTEGER NOT NULL REFERENCES tenants(id), start TEXT NOT NULL, end TEXT NOT NULL,
            deposit INTEGER NOT NULL, active INTEGER NOT NULL)""")
        db.execSQL("CREATE UNIQUE INDEX active_room ON contracts(roomId) WHERE active = 1")
        db.execSQL("CREATE UNIQUE INDEX active_tenant ON contracts(tenantId) WHERE active = 1")
        db.execSQL("""CREATE TABLE readings(id INTEGER PRIMARY KEY, roomId INTEGER NOT NULL REFERENCES rooms(id),
            month TEXT NOT NULL, electricity INTEGER NOT NULL, water INTEGER NOT NULL, UNIQUE(roomId, month))""")
        db.execSQL("""CREATE TABLE invoices(id INTEGER PRIMARY KEY, roomId INTEGER NOT NULL REFERENCES rooms(id),
            contractId INTEGER NOT NULL REFERENCES contracts(id), month TEXT NOT NULL, rent INTEGER NOT NULL,
            electricityUsed INTEGER NOT NULL, waterUsed INTEGER NOT NULL, electricityRate INTEGER NOT NULL,
            waterRate INTEGER NOT NULL, paid INTEGER NOT NULL DEFAULT 0, UNIQUE(roomId, month))""")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Chưa có migration từ phiên bản $oldVersion sang $newVersion.")
    }
    private fun values(vararg fields: Pair<String, Any>) = ContentValues().apply {
        fields.forEach { (key, value) -> when(value) {
            is String -> put(key, value)
            is Long -> put(key, value)
            is Int -> put(key, value)
            else -> error("Kiểu dữ liệu không hỗ trợ")
        } }
    }
    private fun <T> rows(table: String, map: (Cursor) -> T): List<T> =
        readableDatabase.query(table, null, null, null, null, null, "id DESC").use { c ->
            buildList { while(c.moveToNext()) add(map(c)) }
        }
    private fun Cursor.l(key: String) = getLong(getColumnIndexOrThrow(key))
    private fun Cursor.s(key: String) = getString(getColumnIndexOrThrow(key))
    fun load(): RentalState = RentalState(
        rows("rooms") { Room(it.l("id"), it.s("name"), it.l("rent"), it.l("electricityRate"),
            it.l("waterRate"), it.l("initialElectricity"), it.l("initialWater")) },
        rows("tenants") { Tenant(it.l("id"), it.s("name"), it.s("phone")) },
        rows("contracts") { Contract(it.l("id"), it.l("roomId"), it.l("tenantId"), it.s("start"),
            it.s("end"), it.l("deposit"), it.l("active") == 1L) },
        rows("readings") { Reading(it.l("id"), it.l("roomId"), it.s("month"), it.l("electricity"), it.l("water")) },
        rows("invoices") { Invoice(it.l("id"), it.l("roomId"), it.l("contractId"), it.s("month"),
            it.l("rent"), it.l("electricityUsed"), it.l("waterUsed"), it.l("electricityRate"),
            it.l("waterRate"), it.l("paid") == 1L) })

    private fun number(vararg numbers: Long) {
        require(numbers.all { it in 0..999_999_999L }) { "Giá trị phải từ 0 đến 999.999.999." }
    }
    private fun transaction(action: () -> Unit) {
        val db = writableDatabase
        db.beginTransaction()
        try { action(); db.setTransactionSuccessful() } finally { db.endTransaction() }
    }
    fun saveRoom(room: Room) = transaction {
        require(room.name.trim().length in 1..40) { "Tên phòng cần từ 1 đến 40 ký tự." }
        number(room.rent, room.electricityRate, room.waterRate, room.initialElectricity, room.initialWater)
        val state = load()
        require(state.rooms.none { it.id != room.id && it.name.equals(room.name.trim(), true) }) { "Tên phòng đã tồn tại." }
        val old = state.rooms.find { it.id == room.id }
        if(state.readings.any { it.roomId == room.id }) {
            require(old != null && old.initialElectricity == room.initialElectricity && old.initialWater == room.initialWater) {
                "Không thể đổi chỉ số ban đầu khi đã ghi điện nước."
            }
        }
        val v = values("name" to room.name.trim(), "rent" to room.rent,
            "electricityRate" to room.electricityRate, "waterRate" to room.waterRate,
            "initialElectricity" to room.initialElectricity, "initialWater" to room.initialWater)
        if(room.id == 0L) writableDatabase.insertOrThrow("rooms", null, v)
        else require(writableDatabase.update("rooms", v, "id=?", arrayOf(room.id.toString())) == 1)
    }
    fun saveTenant(tenant: Tenant) {
        require(tenant.name.trim().length in 1..80) { "Tên người thuê cần từ 1 đến 80 ký tự." }
        require(tenant.phone.isBlank() || Regex("\\+?[0-9]{9,15}").matches(tenant.phone)) {
            "Số điện thoại cần 9–15 chữ số, có thể bắt đầu bằng +."
        }
        val v = values("name" to tenant.name.trim(), "phone" to tenant.phone)
        if(tenant.id == 0L) writableDatabase.insertOrThrow("tenants", null, v)
        else require(writableDatabase.update("tenants", v, "id=?", arrayOf(tenant.id.toString())) == 1)
    }
    fun addContract(contract: Contract) = transaction {
        val start = Billing.date(contract.start)
        val end = Billing.date(contract.end)
        require(!end.isBefore(start)) { "Ngày kết thúc phải từ ngày bắt đầu trở đi." }
        number(contract.deposit)
        val state = load()
        require(state.rooms.any { it.id == contract.roomId } && state.tenants.any { it.id == contract.tenantId }) {
            "Hãy chọn phòng và người thuê."
        }
        require(state.contracts.none { it.active && (it.roomId == contract.roomId || it.tenantId == contract.tenantId) }) {
            "Phòng hoặc người thuê đã có hợp đồng đang mở."
        }
        require(state.contracts.none { it.roomId == contract.roomId &&
            !start.isAfter(Billing.date(it.end)) && !end.isBefore(Billing.date(it.start)) }) {
            "Thời gian hợp đồng trùng với hợp đồng cũ của phòng."
        }
        writableDatabase.insertOrThrow("contracts", null, values("roomId" to contract.roomId,
            "tenantId" to contract.tenantId, "start" to contract.start, "end" to contract.end,
            "deposit" to contract.deposit, "active" to 1))
    }
    fun closeContract(id: Long, end: String) = transaction {
        val state = load()
        val contract = state.contracts.first { it.id == id && it.active }
        val date = Billing.date(end)
        require(!date.isBefore(Billing.date(contract.start)) && !date.isAfter(Billing.date(contract.end))) {
            "Ngày trả phòng phải nằm trong thời hạn hợp đồng."
        }
        require(state.invoices.none { it.contractId == id && Billing.month(it.month) > YearMonth.from(date) }) {
            "Đã có hóa đơn sau tháng trả phòng."
        }
        writableDatabase.update("contracts", values("active" to 0, "end" to end), "id=?", arrayOf(id.toString()))
    }
    fun saveReading(reading: Reading) = transaction {
        val month = Billing.month(reading.month)
        require(month <= YearMonth.now()) { "Không ghi chỉ số cho tháng tương lai." }
        number(reading.electricity, reading.water)
        val state = load()
        val room = state.rooms.firstOrNull { it.id == reading.roomId } ?: error("Hãy chọn phòng.")
        require(state.invoices.none { it.roomId == reading.roomId && it.month == reading.month }) {
            "Tháng này đã lập hóa đơn; không thể sửa chỉ số."
        }
        val readings = state.readings.filter { it.roomId == room.id }
        require(readings.none { it.month > reading.month }) { "Chỉ được sửa hoặc ghi tháng mới nhất của phòng." }
        val previous = readings.filter { it.month < reading.month }.maxByOrNull { it.month }
        if(previous != null) require(Billing.month(previous.month).plusMonths(1) == month) {
            "Hãy ghi liên tục từng tháng, không bỏ qua tháng chưa có chỉ số."
        }
        else require(state.contracts.any { it.roomId == room.id && YearMonth.from(Billing.date(it.start)) == month }) {
            "Chỉ số đầu tiên phải thuộc tháng bắt đầu hợp đồng. Hãy tạo hợp đồng trước."
        }
        Billing.usage(previous?.electricity ?: room.initialElectricity, reading.electricity)
        Billing.usage(previous?.water ?: room.initialWater, reading.water)
        val existing = readings.find { it.month == reading.month }
        val v = values("roomId" to room.id, "month" to reading.month, "electricity" to reading.electricity,
            "water" to reading.water)
        if(existing == null) writableDatabase.insertOrThrow("readings", null, v)
        else writableDatabase.update("readings", v, "id=?", arrayOf(existing.id.toString()))
    }
    fun createInvoice(roomId: Long, month: String) = transaction {
        val period = Billing.month(month)
        val state = load()
        require(state.invoices.none { it.roomId == roomId && it.month == month }) { "Phòng đã có hóa đơn tháng này." }
        val room = state.rooms.firstOrNull { it.id == roomId } ?: error("Hãy chọn phòng.")
        val matching = state.contracts.filter { it.roomId == roomId &&
            YearMonth.from(Billing.date(it.start)) <= period && YearMonth.from(Billing.date(it.end)) >= period }
        require(matching.size == 1) { "Cần đúng một hợp đồng trong tháng. Tháng đổi người thuê cần đối soát riêng." }
        val contract = matching.single()
        val current = state.readings.find { it.roomId == roomId && it.month == month }
            ?: error("Hãy ghi chỉ số điện nước tháng này trước.")
        val previous = state.readings.filter { it.roomId == roomId && it.month < month }.maxByOrNull { it.month }
        require(previous == null || Billing.month(previous.month).plusMonths(1) == period) {
            "Thiếu chỉ số tháng trước. Hãy ghi liên tục theo từng tháng."
        }
        if(previous == null) require(period == YearMonth.from(Billing.date(contract.start))) {
            "Chỉ số đầu tiên phải thuộc tháng bắt đầu hợp đồng."
        }
        val electric = Billing.usage(previous?.electricity ?: room.initialElectricity, current.electricity)
        val water = Billing.usage(previous?.water ?: room.initialWater, current.water)
        Billing.total(room.rent, electric, water, room.electricityRate, room.waterRate)
        writableDatabase.insertOrThrow("invoices", null, values("roomId" to roomId, "contractId" to contract.id,
            "month" to month, "rent" to room.rent, "electricityUsed" to electric, "waterUsed" to water,
            "electricityRate" to room.electricityRate, "waterRate" to room.waterRate, "paid" to 0))
    }
    fun markPaid(id: Long) {
        require(writableDatabase.update("invoices", values("paid" to 1), "id=? AND paid=0", arrayOf(id.toString())) == 1) {
            "Hóa đơn không tồn tại hoặc đã thanh toán."
        }
    }
}
