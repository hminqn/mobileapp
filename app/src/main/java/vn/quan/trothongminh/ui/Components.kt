package vn.quan.trothongminh.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

val LocalFormError = compositionLocalOf<String?> { null }

@Composable
fun Field(label: String, value: String, change: (String) -> Unit, numeric: Boolean = false,
    enabled: Boolean = true) {
    OutlinedTextField(value, change, label = { Text(label) }, singleLine = true,
        enabled = enabled, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = if(numeric) KeyboardType.Number else KeyboardType.Text))
}

@Composable
fun Choice(label: String, options: List<Pair<Long, String>>, selected: Long, choose: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = options.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text(options.find { it.first == selected }?.second ?: "Chọn $label")
            }
            DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 300.dp)) {
                options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { choose(id); expanded = false }) }
            }
        }
        if(options.isEmpty()) Text("Chưa có $label phù hợp.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun FormDialog(title: String, busy: Boolean, dismiss: () -> Unit, save: () -> Unit,
    content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(onDismissRequest = { if(!busy) dismiss() }, title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LocalFormError.current?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                content()
            }
        },
        confirmButton = { Button(onClick = save, enabled = !busy) { Text(if(busy) "Đang lưu…" else "Lưu") } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Hủy") } })
}

@Composable
fun InfoCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit = {}) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            content()
        }
    }
}

@Composable
fun EmptyState(text: String) {
    InfoCard("Chưa có dữ liệu", text)
}

fun amount(text: String): Long = text.toLongOrNull()?.takeIf { it in 0..999_999_999L }
    ?: throw IllegalArgumentException("Hãy nhập số nguyên từ 0 đến 999.999.999, không kèm dấu phân cách.")
