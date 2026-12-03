package vn.quan.trothongminh.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.quan.trothongminh.RentalViewModel
import vn.quan.trothongminh.domain.*
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentalApp(vm: RentalViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var editRoom by remember { mutableStateOf<Room?>(null) }
    var editTenant by remember { mutableStateOf<Tenant?>(null) }
    var closing by remember { mutableStateOf<Contract?>(null) }
    var paying by remember { mutableStateOf<Invoice?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    val labels = listOf("Tổng quan", "Phòng", "Người thuê", "Điện nước", "Hóa đơn")
    val icons = listOf(Icons.Outlined.Dashboard, Icons.Outlined.MeetingRoom, Icons.Outlined.People,
        Icons.Outlined.Speed, Icons.Outlined.ReceiptLong)
    Scaffold(
        topBar = { TopAppBar(title = { Column {
            Text("Trọ thông minh", fontWeight = FontWeight.Bold)
            Text(labels[tab], style = MaterialTheme.typography.labelMedium)
        } }) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { NavigationBar {
            labels.forEachIndexed { index, label -> NavigationBarItem(selected = tab == index,
                onClick = { tab = index }, icon = { Icon(icons[index], contentDescription = null) },
                label = { Text(label, maxLines = 1) }) }
        } },
        floatingActionButton = {
            if(tab in 1..3) ExtendedFloatingActionButton(onClick = {
                editRoom = null; editTenant = null
                dialog = when(tab) { 1 -> "room"; 2 -> "tenant"; else -> "reading" }
            }, icon = { Icon(Icons.Outlined.Add, null) }, text = { Text(when(tab) {
                1 -> "Thêm phòng"; 2 -> "Thêm người thuê"; else -> "Ghi chỉ số / OCR"
            }) })
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when(tab) {
                0 -> Dashboard(state, { tab = 3 }, { dialog = "contract" })
                1 -> RoomsScreen(state, { editRoom = it; dialog = "room" }, { dialog = "contract" })
                2 -> TenantsScreen(state, { editTenant = it; dialog = "tenant" },
                    { dialog = "contract" }, { closing = it })
                3 -> ReadingsScreen(state)
                4 -> InvoicesScreen(state, busy, { roomId, month ->
                    vm.action("Đã lập hóa đơn") { createInvoice(roomId, month) }
                }, { paying = it })
            }
        }
    }
    CompositionLocalProvider(LocalFormError provides error) {
    when(dialog) {
        "room" -> RoomForm(editRoom, busy, { dialog = null }) { room ->
            vm.action("Đã lưu phòng", { dialog = null }) { saveRoom(room) }
        }
        "tenant" -> TenantForm(editTenant, busy, { dialog = null }) { tenant ->
            vm.action("Đã lưu người thuê", { dialog = null }) { saveTenant(tenant) }
        }
        "contract" -> ContractForm(state, busy, { dialog = null }) { contract ->
            vm.action("Đã tạo hợp đồng", { dialog = null }) { addContract(contract) }
        }
        "reading" -> ReadingForm(state, busy, { dialog = null }) { reading ->
            vm.action("Đã lưu chỉ số điện nước", { dialog = null }) { saveReading(reading) }
        }
    }
    closing?.let { contract -> CloseContractForm(contract, busy, { closing = null }) { date ->
        vm.action("Đã kết thúc hợp đồng", { closing = null }) { closeContract(contract.id, date) }
    } }
    }
    paying?.let { invoice -> AlertDialog(onDismissRequest = { if(!busy) paying = null },
        title = { Text("Xác nhận đã thu tiền") },
        text = { Text("Đã nhận đủ ${money(invoice.total)} cho hóa đơn tháng ${invoice.month}? Thao tác này ghi nhận toàn bộ hóa đơn đã thanh toán.") },
        confirmButton = { Button(enabled = !busy, onClick = {
            vm.action("Đã ghi nhận thanh toán", { paying = null }) { markPaid(invoice.id) }
        }) { Text("Đã nhận đủ") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { paying = null }) { Text("Hủy") } }) }
}

@Composable
private fun Dashboard(state: RentalState, scan: () -> Unit, addContract: () -> Unit) {
    val month = YearMonth.now().toString()
    val occupied = state.contracts.filter { it.active }.map { it.roomId }.distinct().size
    val unpaid = state.invoices.filter { !it.paid }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Quản lý gọn gàng,\nthu chi rõ ràng.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item { Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Đã thu · $month", style = MaterialTheme.typography.labelLarge)
                Text(money(state.invoices.filter { it.paid && it.month == month }.sumOf { it.total }),
                    style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("${state.rooms.size} phòng · $occupied phòng có hợp đồng mở")
            }
        } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.weight(1f)) { Column(Modifier.padding(16.dp)) {
                Text("Phòng trống"); Text("${state.rooms.size - occupied}", style = MaterialTheme.typography.headlineMedium)
            } }
            Card(Modifier.weight(1f)) { Column(Modifier.padding(16.dp)) {
                Text("Chưa thu"); Text("${unpaid.size} hóa đơn", style = MaterialTheme.typography.titleLarge)
                Text(money(unpaid.sumOf { it.total }))
            } }
        } }
        item { Button(onClick = scan, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.DocumentScanner, null); Spacer(Modifier.width(8.dp)); Text("Ghi điện nước bằng OCR")
        } }
        item { OutlinedButton(onClick = addContract, modifier = Modifier.fillMaxWidth()) { Text("Tạo hợp đồng thuê phòng") } }
        item { Text("Cần chú ý", style = MaterialTheme.typography.titleLarge) }
        if(state.rooms.isEmpty()) item { InfoCard("Bắt đầu với phòng đầu tiên", "Thêm phòng → thêm người thuê → tạo hợp đồng → ghi chỉ số → lập hóa đơn.") }
        val expired = state.contracts.filter { it.active && Billing.date(it.end).isBefore(java.time.LocalDate.now()) }
        items(expired, key = { "contract-${it.id}" }) { c -> InfoCard("Hợp đồng hết hạn",
            "${state.rooms.find { it.id == c.roomId }?.name} · ${c.end}. Vào Người thuê để kết thúc hợp đồng.") }
        items(unpaid.take(5), key = { "invoice-${it.id}" }) { i -> InfoCard(
            "${state.rooms.find { it.id == i.roomId }?.name} · ${i.month}", "Chưa thanh toán · ${money(i.total)}") }
        if(state.rooms.isNotEmpty() && unpaid.isEmpty() && expired.isEmpty()) item { InfoCard("Không có công nợ", "Các hóa đơn đã lập đều được thanh toán.") }
        item { Text("Dữ liệu lưu trên thiết bị. Không đồng bộ giữa các máy.", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun RoomsScreen(state: RentalState, edit: (Room) -> Unit, addContract: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if(state.rooms.isEmpty()) item { EmptyState("Nhấn Thêm phòng để nhập giá thuê, đơn giá và chỉ số công tơ ban đầu.") }
        items(state.rooms, key = { it.id }) { room ->
            val contract = state.contracts.find { it.roomId == room.id && it.active }
            InfoCard(room.name, if(contract == null) "Phòng trống" else "Có hợp đồng · ${state.tenants.find { it.id == contract.tenantId }?.name}") {
                Text(money(room.rent) + " / tháng", style = MaterialTheme.typography.titleLarge)
                Text("Điện ${money(room.electricityRate)}/kWh · Nước ${money(room.waterRate)}/m³")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { edit(room) }) { Text("Chỉnh sửa") }
                    if(contract == null) TextButton(onClick = addContract) { Text("Tạo hợp đồng") }
                }
            }
        }
    }
}

@Composable
private fun TenantsScreen(state: RentalState, edit: (Tenant) -> Unit, addContract: () -> Unit, close: (Contract) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedButton(onClick = addContract, modifier = Modifier.fillMaxWidth()) { Text("Tạo hợp đồng") } }
        if(state.tenants.isEmpty()) item { EmptyState("Thêm người thuê rồi liên kết với phòng bằng hợp đồng.") }
        items(state.tenants, key = { it.id }) { tenant -> InfoCard(tenant.name, tenant.phone.ifBlank { "Chưa có số điện thoại" }) {
            TextButton(onClick = { edit(tenant) }) { Text("Chỉnh sửa thông tin") }
            state.contracts.filter { it.tenantId == tenant.id }.forEach { contract ->
                HorizontalDivider()
                Text("${state.rooms.find { it.id == contract.roomId }?.name} · ${if(contract.active) "Đang mở" else "Đã kết thúc"}", fontWeight = FontWeight.Medium)
                Text("${contract.start} → ${contract.end}")
                Text("Tiền cọc: ${money(contract.deposit)}")
                if(contract.active) TextButton(onClick = { close(contract) }) { Text("Kết thúc hợp đồng") }
            }
        } }
    }
}

@Composable
private fun ReadingsScreen(state: RentalState) {
    LazyColumn(contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { InfoCard("Ghi chỉ số cuối tháng", "OCR hỗ trợ đọc số từ ảnh. Luôn kiểm tra lại số trên công tơ trước khi lưu. Chỉ hỗ trợ chỉ số nguyên; phần thập phân cần đối soát thủ công.") }
        if(state.readings.isEmpty()) item { EmptyState("Nhấn Ghi chỉ số / OCR để bắt đầu. Có thể nhập tay nếu ảnh không rõ.") }
        items(state.readings.sortedByDescending { it.month }, key = { it.id }) { reading -> InfoCard(
            "${state.rooms.find { it.id == reading.roomId }?.name} · ${reading.month}",
            "Điện: ${reading.electricity} kWh · Nước: ${reading.water} m³") {
            Text(if(state.invoices.any { it.roomId == reading.roomId && it.month == reading.month }) "Đã lập hóa đơn · chỉ số đã khóa"
                else "Chưa lập hóa đơn · có thể nhập lại tháng mới nhất", style = MaterialTheme.typography.bodySmall)
        } }
    }
}

@Composable
private fun InvoicesScreen(state: RentalState, busy: Boolean, generate: (Long, String) -> Unit, pay: (Invoice) -> Unit) {
    var roomId by rememberSaveable { mutableLongStateOf(0) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var confirmation by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { InfoCard("Lập hóa đơn tháng") {
            Choice("phòng", state.rooms.map { it.id to it.name }, roomId, { roomId = it })
            Field("Tháng (YYYY-MM)", month, { month = it })
            Text("Tiền phòng tính trọn tháng. Chưa hỗ trợ chia ngày, phụ phí, trả một phần hoặc tháng đổi người thuê.", style = MaterialTheme.typography.bodySmall)
            Button(enabled = !busy && roomId != 0L, onClick = { confirmation = true }) { Text("Lập hóa đơn") }
        } }
        if(state.invoices.isEmpty()) item { EmptyState("Tạo hợp đồng và ghi điện nước trước khi lập hóa đơn.") }
        items(state.invoices.sortedByDescending { it.month }, key = { it.id }) { i ->
            val contract = state.contracts.find { it.id == i.contractId }
            InfoCard("${state.rooms.find { it.id == i.roomId }?.name} · ${i.month}",
                state.tenants.find { it.id == contract?.tenantId }?.name) {
                Text("Tiền phòng: ${money(i.rent)}")
                Text("Điện: ${i.electricityUsed} kWh × ${money(i.electricityRate)}")
                Text("Nước: ${i.waterUsed} m³ × ${money(i.waterRate)}")
                HorizontalDivider()
                Text(money(i.total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if(i.paid) Text("Đã thanh toán", color = MaterialTheme.colorScheme.primary)
                else OutlinedButton(enabled = !busy, onClick = { pay(i) }) { Text("Ghi nhận đã thu tiền") }
            }
        }
    }
    if(confirmation) AlertDialog(onDismissRequest = { confirmation = false }, title = { Text("Lập hóa đơn?") },
        text = { Text("${state.rooms.find { it.id == roomId }?.name} · $month. Chỉ số và đơn giá được chốt khi lập; hãy kiểm tra trước khi tiếp tục.") },
        confirmButton = { Button(onClick = { confirmation = false; generate(roomId, month) }) { Text("Xác nhận") } },
        dismissButton = { TextButton(onClick = { confirmation = false }) { Text("Hủy") } })
}
