package vn.quan.trothongminh.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import vn.quan.trothongminh.domain.*
import vn.quan.trothongminh.ocr.MeterOcr
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

@Composable
private fun ErrorText(error: String?) { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }

@Composable
fun RoomForm(existing: Room?, busy: Boolean, dismiss: () -> Unit, save: (Room) -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var rent by rememberSaveable { mutableStateOf(existing?.rent?.toString() ?: "") }
    var electricity by rememberSaveable { mutableStateOf(existing?.electricityRate?.toString() ?: "") }
    var water by rememberSaveable { mutableStateOf(existing?.waterRate?.toString() ?: "") }
    var initialE by rememberSaveable { mutableStateOf(existing?.initialElectricity?.toString() ?: "0") }
    var initialW by rememberSaveable { mutableStateOf(existing?.initialWater?.toString() ?: "0") }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(if(existing == null) "Thêm phòng" else "Chỉnh sửa phòng", busy, dismiss, {
        runCatching { save(Room(existing?.id ?: 0, name, amount(rent), amount(electricity), amount(water), amount(initialE), amount(initialW))) }
            .onFailure { error = it.message }
    }) {
        Field("Tên phòng", name, { name = it })
        Field("Giá thuê / tháng (đ)", rent, { rent = it }, true)
        Field("Đơn giá điện / kWh (đ)", electricity, { electricity = it }, true)
        Field("Đơn giá nước / m³ (đ)", water, { water = it }, true)
        Text("Chỉ số ban đầu dùng để tính mức tiêu thụ tháng đầu. Nhập đúng theo công tơ.")
        Field("Chỉ số điện ban đầu", initialE, { initialE = it }, true)
        Field("Chỉ số nước ban đầu", initialW, { initialW = it }, true)
        ErrorText(error)
    }
}

@Composable
fun TenantForm(existing: Tenant?, busy: Boolean, dismiss: () -> Unit, save: (Tenant) -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var phone by rememberSaveable { mutableStateOf(existing?.phone ?: "") }
    FormDialog(if(existing == null) "Thêm người thuê" else "Chỉnh sửa người thuê", busy, dismiss,
        { save(Tenant(existing?.id ?: 0, name, phone.trim())) }) {
        Field("Họ tên", name, { name = it })
        Field("Số điện thoại (không bắt buộc)", phone, { phone = it })
    }
}

@Composable
fun ContractForm(state: RentalState, busy: Boolean, dismiss: () -> Unit, save: (Contract) -> Unit) {
    var room by rememberSaveable { mutableLongStateOf(0) }
    var tenant by rememberSaveable { mutableLongStateOf(0) }
    var start by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var end by rememberSaveable { mutableStateOf(LocalDate.now().plusYears(1).toString()) }
    var deposit by rememberSaveable { mutableStateOf("0") }
    var error by remember { mutableStateOf<String?>(null) }
    val active = state.contracts.filter { it.active }
    FormDialog("Tạo hợp đồng", busy, dismiss, {
        runCatching { save(Contract(roomId = room, tenantId = tenant, start = start, end = end, deposit = amount(deposit))) }
            .onFailure { error = it.message }
    }) {
        Choice("phòng trống", state.rooms.filter { r -> active.none { it.roomId == r.id } }.map { it.id to it.name }, room, { room = it })
        Choice("người thuê", state.tenants.filter { t -> active.none { it.tenantId == t.id } }.map { it.id to it.name }, tenant, { tenant = it })
        Field("Ngày bắt đầu (YYYY-MM-DD)", start, { start = it })
        Field("Ngày kết thúc (YYYY-MM-DD)", end, { end = it })
        Field("Tiền đặt cọc (đ)", deposit, { deposit = it }, true)
        Text("Đây là bản ghi quản lý hợp đồng, chưa tạo văn bản ký. Tiền cọc được theo dõi riêng, không cộng vào hóa đơn.", style = MaterialTheme.typography.bodySmall)
        ErrorText(error)
    }
}

@Composable
fun CloseContractForm(contract: Contract, busy: Boolean, dismiss: () -> Unit, save: (String) -> Unit) {
    var date by rememberSaveable { mutableStateOf(minOf(LocalDate.now(), Billing.date(contract.end)).toString()) }
    FormDialog("Kết thúc hợp đồng", busy, dismiss, { save(date) }) {
        Text("Phòng sẽ được chuyển về trạng thái trống. Hóa đơn và lịch sử được giữ lại. Việc hoàn cọc cần đối soát riêng.")
        Field("Ngày trả phòng (YYYY-MM-DD)", date, { date = it })
    }
}

@Composable
fun ReadingForm(state: RentalState, busy: Boolean, dismiss: () -> Unit, save: (Reading) -> Unit) {
    var room by rememberSaveable { mutableLongStateOf(0) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var electricity by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("electricity") }
    var candidates by remember { mutableStateOf<List<Long>>(emptyList()) }
    var rawText by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    var photoName by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val ocr = remember { MeterOcr() }
    var alive by remember { mutableStateOf(true) }
    DisposableEffect(ocr) { onDispose { alive = false; ocr.close() } }
    fun scan(uri: Uri) {
        scanning = true; error = null; candidates = emptyList(); rawText = ""
        ocr.read(context, uri, { text, values ->
            if(alive) {
                scanning = false; rawText = text; candidates = values
                if(values.isEmpty()) error = "Không tìm được chỉ số nguyên. Hãy chụp gần hơn hoặc nhập tay."
            }
        }, { message -> if(alive) { scanning = false; error = message } })
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { photoName = "Ảnh đã chọn"; scan(it) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if(success) cameraUri?.let { photoName = "Ảnh vừa chụp"; scan(Uri.parse(it)) }
    }
    FormDialog("Ghi điện nước / OCR", busy || scanning, dismiss, {
        runCatching { save(Reading(roomId = room, month = month, electricity = amount(electricity), water = amount(water))) }
            .onFailure { error = it.message }
    }) {
        Choice("phòng", state.rooms.map { it.id to it.name }, room, { room = it; electricity = ""; water = ""; candidates = emptyList(); rawText = "" })
        Field("Tháng (YYYY-MM)", month, { month = it })
        val selectedRoom = state.rooms.find { it.id == room }
        val previous = state.readings.filter { it.roomId == room && it.month < month }.maxByOrNull { it.month }
        if(selectedRoom != null) Text("Chỉ số trước: điện ${previous?.electricity ?: selectedRoom.initialElectricity} · nước ${previous?.water ?: selectedRoom.initialWater}")
        Field("Chỉ số điện mới (kWh)", electricity, { electricity = it }, true)
        Field("Chỉ số nước mới (m³)", water, { water = it }, true)
        HorizontalDivider()
        Text("Đọc ảnh vào ô nào?")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = target == "electricity", enabled = !scanning,
                onClick = { target = "electricity" }, label = { Text("Điện") })
            FilterChip(selected = target == "water", enabled = !scanning,
                onClick = { target = "water" }, label = { Text("Nước") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !scanning, onClick = {
                runCatching { picker.launch("image/*") }.onFailure { error = "Không mở được trình chọn ảnh." }
            }) { Text("Chọn ảnh") }
            OutlinedButton(enabled = !scanning, onClick = {
                runCatching {
                    val directory = File(context.cacheDir, "meter_photos").apply { mkdirs() }
                    // Keep cache bounded; the current image is never stored in the database.
                    directory.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000 }?.forEach { it.delete() }
                    val file = File.createTempFile("meter_", ".jpg", directory)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                    cameraUri = uri.toString()
                    camera.launch(uri)
                }.onFailure { error = "Không mở được camera. Hãy chọn ảnh hoặc nhập tay." }
            }) { Text("Chụp ảnh") }
        }
        if(scanning) { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Đang nhận dạng…") }
        photoName?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        if(candidates.isNotEmpty()) {
            Text("Chạm đúng chỉ số để điền vào ô ${if(target == "water") "nước" else "điện"}:")
            candidates.forEach { value -> OutlinedButton(enabled = !scanning, modifier = Modifier.fillMaxWidth(), onClick = {
                if(target == "water") water = value.toString() else electricity = value.toString()
            }) { Text(value.toString()) } }
        }
        if(rawText.isNotBlank()) Text("Văn bản nhận dạng:\n$rawText", style = MaterialTheme.typography.bodySmall)
        Text("OCR có thể nhầm chỉ số với số seri. Kiểm tra cả hai ô trước khi Lưu. Công tơ có số lẻ cần nhập phần nguyên sau khi đối soát.", style = MaterialTheme.typography.bodySmall)
        ErrorText(error)
    }
}
