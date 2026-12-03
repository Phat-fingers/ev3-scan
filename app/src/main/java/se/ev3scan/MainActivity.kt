package se.ev3scan

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlinx.coroutines.launch

private val Green = Color(0xFF2BD47D)
private val Orange = Color(0xFFFFA726)
private val Red = Color(0xFFEF5350)
private val Blue = Color(0xFF4FC3F7)
private val Muted = Color(0xFF9AA4AE)
private val Bg = Color(0xFF101418)
private val TextMain = Color(0xFFE8EDF2)

class MainActivity : ComponentActivity() {
    private val vm: ScannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            Ev3Theme { App(vm, ::hasPermissions) }
        }
    }

    private fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun hasPermissions(): Array<String> = requiredPermissions().filter {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }.toTypedArray()
}

@Composable
fun Ev3Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Green,
            secondary = Blue,
            background = Bg,
            surface = Bg,
            onBackground = TextMain,
            onSurface = TextMain,
        )
    ) {
        // contentColor gör att all text utan egen färg blir ljus i stället för svart
        Surface(modifier = Modifier.fillMaxSize(), color = Bg, contentColor = TextMain) {
            content()
        }
    }
}

private fun f(v: Double?, dec: Int = 1, unit: String = ""): String =
    if (v == null) "–" else String.format(Locale.US, "%.${dec}f", v) + if (unit.isNotEmpty()) " $unit" else ""

private fun i(v: Int?, unit: String = ""): String =
    if (v == null) "–" else "$v" + if (unit.isNotEmpty()) " $unit" else ""

@Composable
fun App(vm: ScannerViewModel, missingPermissions: () -> Array<String>) {
    val s by vm.state.collectAsStateWithLifecycle()
    var permsOk by remember { mutableStateOf(missingPermissions().isEmpty()) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permsOk = missingPermissions().isEmpty() }

    val enableBt = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Header(s, onDisconnect = vm::disconnect)
        if (s.conn == ConnState.CONNECTED || s.conn == ConnState.INITIALIZING) {
            ConnectedScreen(vm, s)
        } else {
            ConnectScreen(
                s = s,
                permsOk = permsOk,
                requestPerms = { permLauncher.launch(missingPermissions()) },
                onScan = {
                    if (!vm.isBluetoothOn()) {
                        try { enableBt.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } catch (_: SecurityException) { }
                    } else vm.startScan()
                },
                onConnect = vm::connect,
                onConnectLast = vm::connectLast,
                vm = vm,
            )
        }
    }
}

@Composable
fun Header(s: UiState, onDisconnect: () -> Unit) {
    val dot = when (s.conn) {
        ConnState.CONNECTED -> if (s.errorStreak >= 3) Orange else Green
        ConnState.IDLE -> Muted
        else -> Blue
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(10.dp).height(10.dp).background(dot, RoundedCornerShape(5.dp)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("EV3 Scan", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(s.status, color = Muted, fontSize = 13.sp, maxLines = 2)
        }
        if (s.conn == ConnState.CONNECTED || s.conn == ConnState.INITIALIZING || s.conn == ConnState.CONNECTING) {
            TextButton(onClick = onDisconnect) { Text(stringResource(R.string.disconnect)) }
        }
    }
}

// ---------------- Anslutningsskärm ----------------

@Composable
fun ConnectScreen(
    s: UiState,
    permsOk: Boolean,
    requestPerms: () -> Unit,
    onScan: () -> Unit,
    onConnect: (String) -> Unit,
    onConnectLast: () -> Unit,
    vm: ScannerViewModel,
) {
    var showLog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            stringResource(R.string.connect_instructions),
            color = Muted, fontSize = 14.sp,
        )
        Spacer(Modifier.height(16.dp))

        if (!permsOk) {
            Button(onClick = requestPerms, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.grant_bt)) }
            return@Column
        }

        if (s.conn == ConnState.CONNECTING) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.width(24.dp).height(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.connecting))
            }
            Spacer(Modifier.height(12.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.lastAddress != null) {
                Button(onClick = onConnectLast, enabled = s.conn == ConnState.IDLE) { Text(stringResource(R.string.connect_last)) }
            }
            OutlinedButton(onClick = onScan, enabled = s.conn != ConnState.CONNECTING) {
                Text(if (s.conn == ConnState.SCANNING) stringResource(R.string.searching) else stringResource(R.string.scan_adapter))
            }
            TextButton(onClick = { showLog = !showLog }) { Text(if (showLog) stringResource(R.string.hide_log) else stringResource(R.string.log)) }
        }
        Spacer(Modifier.height(12.dp))

        if (showLog) {
            LogView(vm, s, Modifier.weight(1f))
        } else {
            if (s.conn == ConnState.IDLE && s.devices.isNotEmpty() && s.devices.none { it.looksLikeObd }) {
                Text(
                    stringResource(R.string.adapter_hint),
                    color = Orange, fontSize = 13.sp,
                )
                Spacer(Modifier.height(8.dp))
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(s.devices, key = { it.address }) { d ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onConnect(d.address) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (d.looksLikeObd) Color(0xFF1E3A2B) else Color(0xFF1A2027)
                        ),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(d.name ?: stringResource(R.string.unknown_name), fontWeight = FontWeight.SemiBold)
                                Text(d.address, color = Muted, fontSize = 12.sp)
                            }
                            Text("${d.rssi} dBm", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Ansluten ----------------

@Composable
fun ConnectedScreen(vm: ScannerViewModel, s: UiState, initialTab: Int = 0) {
    var tab by remember { mutableIntStateOf(initialTab) }
    DisposableEffect(tab) {
        vm.cellsVisible = tab == 1
        onDispose { vm.cellsVisible = false }
    }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab, containerColor = Color(0xFF101418)) {
            listOf(stringResource(R.string.tab_battery), stringResource(R.string.tab_cells), stringResource(R.string.tab_log)).forEachIndexed { idx, title ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(title) })
            }
        }
        when (tab) {
            0 -> BatteryTab(vm, s)
            1 -> CellsTab(s)
            else -> LogView(vm, s, Modifier.weight(1f).padding(12.dp))
        }
    }
}

@Composable
fun BatteryTab(vm: ScannerViewModel, s: UiState) {
    val m = s.main
    val h = s.health
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (m == null) {
            Text(stringResource(R.string.waiting_battery), color = Muted)
            return@Column
        }

        // Stor SoC + effekt
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2027))) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                val soc = h?.socDisplay ?: m.socBms
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(f(soc, 1), fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Green)
                    Text(" %", fontSize = 24.sp, color = Green, modifier = Modifier.padding(bottom = 10.dp))
                    Spacer(Modifier.weight(1f))
                    val p = m.powerKw
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            f(p?.let { -it }, 1, "kW"),
                            fontSize = 30.sp, fontWeight = FontWeight.Bold,
                            color = when {
                                p == null -> Muted
                                p < -0.3 -> Green
                                p > 0.3 -> Orange
                                else -> Muted
                            },
                        )
                        Text(
                            when {
                                p == null -> ""
                                p < -0.3 -> if (s.isCharging == true) stringResource(R.string.state_charging) else stringResource(R.string.state_regen)
                                p > 0.3 -> stringResource(R.string.state_using)
                                else -> stringResource(R.string.state_idle)
                            },
                            color = Muted, fontSize = 13.sp,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { ((soc ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = Green,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.soc_line, f(h?.socDisplay), f(m.socBms)),
                    color = Muted, fontSize = 12.sp,
                )
            }
        }

        if (s.isCharging == true || s.isPlugged == true) ChargingSection(s, m)

        Section(stringResource(R.string.sec_health)) {
            Row2(stringResource(R.string.soh), f(h?.sohPct, 1, "%"))
            Row2(stringResource(R.string.remaining_energy), f(h?.remainingKwh, 1, "kWh"))
        }

        Section(stringResource(R.string.sec_power)) {
            Row2(stringResource(R.string.voltage), f(m.voltageV, 1, "V"))
            Row2(stringResource(R.string.current), f(m.currentA, 1, "A"))
            if (s.peakChargeKw >= 0.1) Row2(stringResource(R.string.peak_charge), f(s.peakChargeKw, 1, "kW"))
            if (s.peakDischargeKw >= 0.1) Row2(stringResource(R.string.peak_use), f(s.peakDischargeKw, 1, "kW"))
            Row2(stringResource(R.string.aux_battery), f(m.auxV, 1, "V"))
            TextButton(onClick = vm::resetPeaks) { Text(stringResource(R.string.reset_peaks)) }
        }

        Section(stringResource(R.string.sec_temps)) {
            Row2(stringResource(R.string.temp_battery_range), tempRange(m.tempMin, m.tempMax))
            Row2(stringResource(R.string.temp_inlet), i(m.inletTemp, "°C"))
            Row2(stringResource(R.string.temp_modules), if (m.moduleTemps.isEmpty()) "–" else m.moduleTemps.joinToString(" · ") + " °C")
        }

        Section(stringResource(R.string.sec_cells)) {
            Row2(stringResource(R.string.cell_highest), "${f(m.cellMaxV, 2, "V")}  (#${i(m.cellMaxNo)})")
            Row2(stringResource(R.string.cell_lowest), "${f(m.cellMinV, 2, "V")}  (#${i(m.cellMinNo)})")
            val delta = m.cellDeltaMv
            Row2(
                stringResource(R.string.cell_delta), f(delta, 0, "mV"),
                valueColor = when {
                    delta == null -> Color.White
                    delta <= 40 -> Green
                    delta <= 100 -> Orange
                    else -> Red
                },
            )
        }

        if (!(s.isCharging == true || s.isPlugged == true)) ChargingSection(s, m)

        Section(stringResource(R.string.sec_status)) {
            Row2(stringResource(R.string.charging), yn(s.isCharging))
            Row2(stringResource(R.string.plugged), yn(s.isPlugged))
            Row2(stringResource(R.string.main_relay), yn(s.charger.mainRelay ?: m.mainRelay))
            Row2(stringResource(R.string.motor_rpm), i(m.motorRpm, "rpm"))
            Row2(stringResource(R.string.isolation), i(m.isolationKohm, "kΩ"))
        }

        Section(stringResource(R.string.sec_lifetime)) {
            Row2(stringResource(R.string.total_charged), f(m.cumChargeKwh, 1, "kWh"))
            Row2(stringResource(R.string.total_used), f(m.cumDischargeKwh, 1, "kWh"))
            Row2(stringResource(R.string.ah_line), "${f(m.cumChargeAh, 0)} / ${f(m.cumDischargeAh, 0)}")
            Row2(stringResource(R.string.operating_time), f(m.operatingHours, 0, "h"))
        }

        Text(stringResource(R.string.adapter_label, s.elmVersion ?: "–"), color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun ChargingSection(s: UiState, m: BatteryMain) {
    val c = s.charger
    Section(stringResource(R.string.sec_charging)) {
        if (!s.vcmsOk) {
            Text(stringResource(R.string.vcms_no_answer), color = Muted, fontSize = 12.sp)
        }
        val type = when {
            c.dcCharging == true -> stringResource(R.string.charge_dc)
            c.acCharging == true -> stringResource(R.string.charge_ac)
            s.isCharging == true -> stringResource(R.string.yes)
            else -> stringResource(R.string.no)
        }
        Row2(stringResource(R.string.charging), type, valueColor = if (s.isCharging == true) Green else Color.White)
        Row2(stringResource(R.string.power_in), f(m.powerKw?.let { maxOf(0.0, -it) }, 1, "kW"))
        Row2(stringResource(R.string.current_in), f(m.currentA?.let { maxOf(0.0, -it) }, 1, "A"))
        Row2(stringResource(R.string.target), "${f(m.targetVoltageV, 1, "V")} · ${f(m.targetCurrentA, 1, "A")}")
        if (c.dcCharging == true || c.evseMaxCurrent?.let { it > 0 } == true) {
            Row2(stringResource(R.string.evse_max), "${f(c.evseMaxVoltage, 0, "V")} · ${f(c.evseMaxCurrent, 0, "A")}")
            Row2(stringResource(R.string.evse_now), "${f(c.evseVoltage, 1, "V")} · ${f(c.evseCurrent, 1, "A")}")
        }
        // Ombordladdaren används bara vid AC-laddning; vid DC går strömmen förbi den
        if (c.dcCharging != true) {
            Row2(stringResource(R.string.obc_in), "${f(c.obcAcCurrent, 1, "A")} · ${i(c.obcAcVoltage, "V")}")
            Row2(stringResource(R.string.obc_out), f(c.obcDcCurrent, 1, "A"))
        }
        Row2(stringResource(R.string.plugged), yn(s.isPlugged))
        Row2(stringResource(R.string.cp_signal), "${f(c.cpVoltage, 1, "V")} · ${f(c.cpDuty, 1, "%")}")
        val mins = listOfNotNull(c.acMinutesSincePlug, c.dcMinutesSincePlug).maxOrNull()
        Row2(stringResource(R.string.since_plug), i(mins, "min"))
        Row2(stringResource(R.string.inlet_temps), "${i(c.acInletT)} / ${i(c.dcInletT1)} °C")
        Row2(stringResource(R.string.battery_temp), tempRange(m.tempMin, m.tempMax))
    }
}

/** "8–13 °C", eller "8 °C" om min och max är lika. */
private fun tempRange(lo: Int?, hi: Int?): String = when {
    lo == null && hi == null -> "–"
    lo == null || hi == null || lo == hi -> "${hi ?: lo} °C"
    else -> "$lo–$hi °C"
}

@Composable
private fun yn(b: Boolean?) = when (b) { true -> stringResource(R.string.yes); false -> stringResource(R.string.no); null -> "–" }

@Composable
fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2027))) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Blue, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
fun Row2(label: String, value: String, valueColor: Color = Color.White) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = Muted, modifier = Modifier.weight(1f), fontSize = 14.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun CellsTab(s: UiState) {
    val cells = s.cells
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        if (cells.isEmpty()) {
            Text(stringResource(R.string.reading_cells), color = Muted)
            return@Column
        }
        val valid = cells.filter { it > 0.5 }
        val max = valid.maxOrNull() ?: 0.0
        val min = valid.minOrNull() ?: 0.0
        Text(
            stringResource(R.string.cells_summary, valid.size, f(max, 2), f(min, 2), f((max - min) * 1000, 0)),
            color = Muted, fontSize = 13.sp,
        )
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(68.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(cells) { idx, v ->
                val bg = when {
                    v < 0.5 -> Color(0xFF15191E)
                    v == max -> Color(0xFF1E3A2B)
                    v == min -> Color(0xFF3A1E1E)
                    else -> Color(0xFF1A2027)
                }
                Column(
                    Modifier.background(bg, RoundedCornerShape(6.dp)).padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("#${idx + 1}", color = Muted, fontSize = 10.sp)
                    Text(f(v, 2), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun LogView(vm: ScannerViewModel, s: UiState, modifier: Modifier = Modifier) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(s.log.size) {
        if (s.log.isNotEmpty()) listState.scrollToItem(s.log.size - 1)
    }
    Column(modifier) {
        if (s.conn == ConnState.CONNECTED) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.cmd_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { vm.sendManual(input) }),
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { vm.sendManual(input) }) { Text(stringResource(R.string.send)) }
            }
        }
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        var dumping by remember { mutableStateOf(false) }
        val rawSubject = stringResource(R.string.raw_subject)
        val shareTitle = stringResource(R.string.share_raw)
        Row {
            TextButton(onClick = vm::clearLog) { Text(stringResource(R.string.clear)) }
            if (s.conn == ConnState.CONNECTED) {
                TextButton(enabled = !dumping, onClick = {
                    dumping = true
                    scope.launch {
                        val text = vm.dumpRaw()
                        dumping = false
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, rawSubject)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        ctx.startActivity(Intent.createChooser(send, shareTitle))
                    }
                }) { Text(if (dumping) stringResource(R.string.reading) else shareTitle) }
            }
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(s.log) { line ->
                Text(line, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFFCFD8DC))
            }
        }
    }
}
