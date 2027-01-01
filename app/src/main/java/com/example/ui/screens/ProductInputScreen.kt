package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.ProductEntity
import com.example.data.model.IndicatorTypes
import com.example.data.model.PackagingTypes
import com.example.data.model.ProductCategories
import com.example.ui.ProductDraft
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.components.hexToComposeColor
import java.util.Calendar
import java.util.Locale

private val PresetIndicatorColors = listOf(
    "#39A80F", "#2E9E1F", "#4C6EF5", "#7AC142", "#9C27B0", "#E59800", "#D95F2B", "#6D4C41"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductInputScreen(
    draft: ProductDraft,
    savedProducts: List<ProductEntity>,
    onUpdateDraft: ((ProductDraft) -> ProductDraft) -> Unit,
    onLoadProduct: (ProductEntity) -> Unit,
    onSaveProduct: () -> Unit,
    onContinueScan: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    fun openDatePicker(current: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val parts = current.split("-")
        if (parts.size == 3) {
            parts[0].toIntOrNull()?.let { cal.set(Calendar.YEAR, it) }
            parts[1].toIntOrNull()?.let { cal.set(Calendar.MONTH, it - 1) }
            parts[2].toIntOrNull()?.let { cal.set(Calendar.DAY_OF_MONTH, it) }
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Input Data Produk",
                subtitle = "Lengkapi identitas sebelum pemindaian",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onReset, modifier = Modifier.testTag("btn_reset_product")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (savedProducts.isNotEmpty()) {
                item {
                    SectionCard(title = "Pilih Produk Tersimpan", icon = Icons.Rounded.Inventory2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            savedProducts.take(10).forEach { prod ->
                                Surface(
                                    modifier = Modifier.clickable { onLoadProduct(prod) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(hexToComposeColor(prod.initialColorHex))
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(prod.productName, style = MaterialTheme.typography.labelMedium)
                                        if (prod.isDemo) {
                                            Spacer(Modifier.width(6.dp))
                                            DemoDataBadge()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Identitas Produk
            item {
                SectionCard(title = "Identitas Produk Pangan", icon = Icons.Rounded.Inventory2) {
                    OutlinedTextField(
                        value = draft.productName,
                        onValueChange = { v -> onUpdateDraft { it.copy(productName = v) } },
                        label = { Text("Nama Produk *") },
                        placeholder = { Text("Contoh: Ikan Kembung Segar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_product_name")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.productCode,
                        onValueChange = { v -> onUpdateDraft { it.copy(productCode = v) } },
                        label = { Text("Kode Produk") },
                        placeholder = { Text("Otomatis bila kosong, mis. IKN-001") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_product_code")
                    )
                    Spacer(Modifier.height(10.dp))
                    SmartDropdownField(
                        label = "Jenis Produk Pangan",
                        selected = draft.productCategory,
                        options = ProductCategories.ALL,
                        onSelect = { v -> onUpdateDraft { it.copy(productCategory = v) } }
                    )
                    Spacer(Modifier.height(10.dp))
                    SmartDropdownField(
                        label = "Jenis Kemasan",
                        selected = draft.packagingType,
                        options = PackagingTypes.ALL,
                        onSelect = { v -> onUpdateDraft { it.copy(packagingType = v) } }
                    )
                    Spacer(Modifier.height(10.dp))
                    SmartDropdownField(
                        label = "Jenis Indikator Kemasan",
                        selected = draft.indicatorType,
                        options = IndicatorTypes.ALL,
                        onSelect = { v -> onUpdateDraft { it.copy(indicatorType = v) } }
                    )
                }
            }

            // 2. Tanggal & Kondisi Penyimpanan
            item {
                SectionCard(title = "Tanggal & Kondisi Penyimpanan", icon = Icons.Rounded.Thermostat) {
                    DateFieldRow(
                        label = "Tanggal Produksi",
                        value = draft.productionDate,
                        onClick = { openDatePicker(draft.productionDate) { v -> onUpdateDraft { it.copy(productionDate = v) } } }
                    )
                    Spacer(Modifier.height(8.dp))
                    DateFieldRow(
                        label = "Tanggal Mulai Penyimpanan",
                        value = draft.storageStartDate,
                        onClick = { openDatePicker(draft.storageStartDate) { v -> onUpdateDraft { it.copy(storageStartDate = v) } } }
                    )
                    Spacer(Modifier.height(8.dp))
                    DateFieldRow(
                        label = "Tanggal Pengujian",
                        value = draft.testingDate,
                        onClick = { openDatePicker(draft.testingDate) { v -> onUpdateDraft { it.copy(testingDate = v) } } }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draft.storageTempC,
                            onValueChange = { v -> onUpdateDraft { it.copy(storageTempC = v) } },
                            label = { Text("Suhu (°C)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.relativeHumidity,
                            onValueChange = { v -> onUpdateDraft { it.copy(relativeHumidity = v) } },
                            label = { Text("RH (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.storageDuration,
                            onValueChange = { v -> onUpdateDraft { it.copy(storageDuration = v) } },
                            label = { Text("Lama Penyimpanan") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = draft.durationUnit == "Jam",
                            onClick = { onUpdateDraft { it.copy(durationUnit = "Jam") } },
                            label = { Text("Jam") }
                        )
                        FilterChip(
                            selected = draft.durationUnit == "Hari",
                            onClick = { onUpdateDraft { it.copy(durationUnit = "Hari") } },
                            label = { Text("Hari") }
                        )
                    }
                }
            }

            // 3. Referensi Warna & Kalibrasi
            item {
                SectionCard(title = "Warna Referensi & Kalibrasi", icon = Icons.Rounded.Colorize) {
                    Text("Warna Awal Indikator (HEX)", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetIndicatorColors.forEach { hex ->
                            val selected = draft.initialColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateDraft { it.copy(initialColorHex = hex, referenceColorHex = hex) }
                                    }
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(hexToComposeColor(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draft.initialColorHex,
                            onValueChange = { v -> onUpdateDraft { it.copy(initialColorHex = v) } },
                            label = { Text("Warna Awal HEX") },
                            singleLine = true,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(hexToComposeColor(draft.initialColorHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.referenceColorHex,
                            onValueChange = { v -> onUpdateDraft { it.copy(referenceColorHex = v) } },
                            label = { Text("Warna Referensi HEX") },
                            singleLine = true,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(hexToComposeColor(draft.referenceColorHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.referenceShelfLife,
                        onValueChange = { v -> onUpdateDraft { it.copy(referenceShelfLife = v) } },
                        label = { Text("Umur Simpan Referensi (${draft.durationUnit})") },
                        placeholder = { Text("Kosongkan bila belum diketahui") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.calibrationNotes,
                        onValueChange = { v -> onUpdateDraft { it.copy(calibrationNotes = v) } },
                        label = { Text("Data / Catatan Kalibrasi Indikator") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.testingNotes,
                        onValueChange = { v -> onUpdateDraft { it.copy(testingNotes = v) } },
                        label = { Text("Catatan Pengujian") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Action Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onContinueScan,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_continue_scan")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Lanjutkan Scan Indikator")
                    }
                    OutlinedButton(
                        onClick = onSaveProduct,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_save_product")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Data Produk")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartDropdownField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DateFieldRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        trailingIcon = {
            IconButton(onClick = onClick) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = "Pilih $label")
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    )
}
