package com.example.ui.attendance

import android.app.DatePickerDialog
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Attendance
import com.example.data.model.Laborer
import com.example.data.model.Site
import com.example.data.repository.ContractorRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class DateRangePreset {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceModuleScreen(
    repository: ContractorRepository,
    onBack: () -> Unit,
    onSiteSelected: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sites by remember { mutableStateOf<List<Site>>(emptyList()) }
    var laborers by remember { mutableStateOf<List<Laborer>>(emptyList()) }
    var allAttendanceLogs by remember { mutableStateOf<List<Attendance>>(emptyList()) }

    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("हाज़िरी लगाएं (Mark)", "हाज़िरी रिपोर्ट (Report)")

    LaunchedEffect(Unit) {
        repository.getSites().collectLatest { sites = it }
    }
    LaunchedEffect(Unit) {
        repository.getLaborers().collectLatest { laborers = it }
    }
    LaunchedEffect(Unit) {
        repository.getAllAttendance().collectLatest { allAttendanceLogs = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "हाज़िरी प्रबंधन",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "दैनिक हाज़िरी एवं रिपोर्ट",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val totalPresentDihari = allAttendanceLogs.sumOf { it.dayValue }
                        val totalAbsent = allAttendanceLogs.count { it.status == "ABSENT" }
                        val totalWage = allAttendanceLogs.sumOf { it.wageAmount }
                        val summaryText = """
                            *📋 ठेकेदार हाज़िरी सारांश*
                            ----------------------------
                            👥 कुल मजदूर: ${laborers.size}
                            🏗️ कुल साइट्स: ${sites.size}
                            🟢 कुल दिहाड़ी: $totalPresentDihari
                            🔴 कुल एब्सेंट: $totalAbsent
                            💰 कुल मजदूरी: ₹${totalWage.toInt()}
                            ----------------------------
                            _ठेकेदार ऐप द्वारा जनरेट किया गया_
                        """.trimIndent()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, summaryText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "हाज़िरी सारांश शेयर करें"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Summary")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (index == 0) Icons.Default.FactCheck else Icons.Default.Assessment,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    )
                }
            }

            when (selectedTabIndex) {
                0 -> {
                    MarkAttendanceTab(
                        laborers = laborers,
                        sites = sites,
                        allAttendanceLogs = allAttendanceLogs,
                        onSaveAttendance = { attendanceList ->
                            scope.launch {
                                try {
                                    repository.saveAttendanceBatch(attendanceList)
                                    Toast.makeText(
                                        context,
                                        "${attendanceList.size} मजदूरों की हाज़िरी सेव हो गई!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "त्रुटि: ${e.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                }
                1 -> {
                    AttendanceReportTab(
                        laborers = laborers,
                        sites = sites,
                        allAttendanceLogs = allAttendanceLogs
                    )
                }
            }
        }
    }
}

/**
 * टैब 1: हाज़िरी लगाएं (Mark Attendance)
 * - तारीख चयन (Today, Prev, Next, Picker)
 * - साइट / लेबर फ़िल्टर
 * - केवल P और A विकल्प
 * - प्रत्येक लेबर के साथ उसकी साइट का नाम
 * - बल्क 'सबको P' और 'सबको A' विकल्प
 * - 'अटेंडेंस सेव करें' बटन
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkAttendanceTab(
    laborers: List<Laborer>,
    sites: List<Site>,
    allAttendanceLogs: List<Attendance>,
    onSaveAttendance: (List<Attendance>) -> Unit
) {
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }
    var selectedDate by remember { mutableStateOf(calendar.time) }

    val dateKeyFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val displayDateFormat = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale("hi", "IN")) }
    val currentDateKey = remember(selectedDate) { dateKeyFormat.format(selectedDate) }

    // Selected Site Filter: null means ALL
    var selectedSiteFilterId by remember { mutableStateOf<String?>("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    // Map of laborerId -> dayValue (0.0 for A, 0.5, 1.0, 1.5, 2.0 for P)
    val dailyAttendanceMap = remember { mutableStateMapOf<String, Double>() }
    // Track what is already saved in the database
    val savedAttendanceMap = remember { mutableStateMapOf<String, Double>() }

    // When date changes or allAttendanceLogs change, pre-fill map with already saved attendances for this day
    LaunchedEffect(currentDateKey, allAttendanceLogs, laborers) {
        val existingLogsForDate = allAttendanceLogs.filter { log ->
            log.dateString == currentDateKey ||
                    (log.dateString.isBlank() && dateKeyFormat.format(log.date.toDate()) == currentDateKey)
        }

        // Reset maps for new date/data
        dailyAttendanceMap.clear()
        savedAttendanceMap.clear()

        // Map existing
        existingLogsForDate.forEach { log ->
            dailyAttendanceMap[log.laborerId] = log.dayValue
            savedAttendanceMap[log.laborerId] = log.dayValue
        }

        // For any laborer not yet marked for this date, default to 1.0 (Full Day) for speed
        laborers.forEach { laborer ->
            if (!dailyAttendanceMap.containsKey(laborer.id)) {
                dailyAttendanceMap[laborer.id] = 1.0
            }
        }
    }

    val saveAttendance = { laborerList: List<Laborer> ->
        val attendancesToSave = laborerList.map { laborer ->
            val dayValue = dailyAttendanceMap[laborer.id] ?: 1.0
            val wage = laborer.dailyWage * dayValue
            Attendance(
                id = "${laborer.id}_$currentDateKey",
                laborerId = laborer.id,
                laborerName = laborer.name,
                siteId = laborer.currentSiteId ?: "",
                siteName = laborer.currentSiteName ?: "बिना साइट",
                date = Timestamp(selectedDate),
                dateString = currentDateKey,
                status = if (dayValue > 0) "PRESENT" else "ABSENT",
                dayValue = dayValue,
                wageAmount = wage
            )
        }
        if (attendancesToSave.isNotEmpty()) {
            onSaveAttendance(attendancesToSave)
            // Update saved map for the saved items
            attendancesToSave.forEach { 
                savedAttendanceMap[it.laborerId] = it.dayValue
            }
        }
    }

    // Filtered laborers
    val filteredLaborers = remember(laborers, selectedSiteFilterId, searchQuery) {
        laborers.filter { laborer ->
            val matchesSite = when (selectedSiteFilterId) {
                "ALL" -> true
                "UNASSIGNED" -> laborer.currentSiteId == null
                else -> laborer.currentSiteId == selectedSiteFilterId
            }
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase()
                laborer.name.lowercase().contains(q) ||
                        laborer.phone.contains(q) ||
                        laborer.skillType.lowercase().contains(q) ||
                        (laborer.currentSiteName ?: "").lowercase().contains(q)
            }
            matchesSite && matchesSearch
        }
    }

    // Date Picker Dialog
    val openDatePicker = {
        val c = Calendar.getInstance().apply { time = selectedDate }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedDate = newCal.time
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val presentDays = filteredLaborers.sumOf { dailyAttendanceMap[it.id] ?: 0.0 }
                    val totalWorkersMarked = filteredLaborers.count { (dailyAttendanceMap[it.id] ?: 0.0) > 0.0 }

                    Column {
                        Text(
                            text = "हाज़िरी सारांश:",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "🟢 $presentDays दिहाड़ी",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "($totalWorkersMarked मजदूर)",
                                color = Color.Gray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = { saveAttendance(filteredLaborers) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("सबका सेव करें", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. तारीख चयन बार
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val c = Calendar.getInstance().apply {
                            time = selectedDate
                            add(Calendar.DAY_OF_YEAR, -1)
                        }
                        selectedDate = c.time
                    }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Day")
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { openDatePicker() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = displayDateFormat.format(selectedDate),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "तारीख बदलने के लिए टैप करें",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }

                    IconButton(onClick = {
                        val c = Calendar.getInstance().apply {
                            time = selectedDate
                            add(Calendar.DAY_OF_YEAR, 1)
                        }
                        selectedDate = c.time
                    }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Day")
                    }
                }
            }

            // 2. सर्च बार
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("लेबर का नाम या फोन खोजें...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            )

            // 3. साइट वाइज / लेबर वाइज फ़िल्टर चिप्स
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilterChip(
                        selected = selectedSiteFilterId == "ALL",
                        onClick = { selectedSiteFilterId = "ALL" },
                        label = { Text("सभी लेबर्स (${laborers.size})") },
                        leadingIcon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                items(sites, key = { it.id }) { site ->
                    val count = laborers.count { it.currentSiteId == site.id }
                    FilterChip(
                        selected = selectedSiteFilterId == site.id,
                        onClick = { selectedSiteFilterId = site.id },
                        label = { Text("${site.name} ($count)") },
                        leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                item {
                    val unassignedCount = laborers.count { it.currentSiteId == null }
                    FilterChip(
                        selected = selectedSiteFilterId == "UNASSIGNED",
                        onClick = { selectedSiteFilterId = "UNASSIGNED" },
                        label = { Text("बिना साइट ($unassignedCount)") }
                    )
                }
            }

            // 4. बल्क ऑपरेशन्स बार
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredLaborers.size} मजदूर सूची में",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            filteredLaborers.forEach { laborer ->
                                dailyAttendanceMap[laborer.id] = 1.0
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2E7D32))
                    ) {
                        Text("सबको 1.0", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            filteredLaborers.forEach { laborer ->
                                dailyAttendanceMap[laborer.id] = 0.0
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828))
                    ) {
                        Text("सबको A (0.0)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 4.dp))

            // 5. लेबर लिस्ट विथ P और A विकल्प
            if (filteredLaborers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.PersonOff,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("कोई लेबर नहीं मिला।", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredLaborers, key = { it.id }) { laborer ->
                        val currentStatus = dailyAttendanceMap[laborer.id] ?: 1.0
                        val isSaved = savedAttendanceMap[laborer.id] == currentStatus

                        LaborerAttendanceCard(
                            laborer = laborer,
                            dayValue = currentStatus,
                            isSaved = isSaved,
                            onStatusChange = { newValue ->
                                dailyAttendanceMap[laborer.id] = newValue
                            },
                            onSaveIndividual = {
                                saveAttendance(listOf(laborer))
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * लेबर कार्ड जिसमें स्पष्ट रूप से साइट का नाम, तय मजदूरी, और केवल P और A विकल्प दिए गए हैं।
 */
@Composable
fun LaborerAttendanceCard(
    laborer: Laborer,
    dayValue: Double, // 0.0, 0.5, 1.0, 1.5, 2.0
    isSaved: Boolean,
    onStatusChange: (Double) -> Unit,
    onSaveIndividual: () -> Unit
) {
    val options = listOf(
        Triple(0.0, "A", Color(0xFFC62828)),
        Triple(0.5, "0.5P", Color(0xFFFF9800)),
        Triple(1.0, "1P", Color(0xFF2E7D32)),
        Triple(1.5, "1.5P", Color(0xFF1976D2)),
        Triple(2.0, "2P", Color(0xFF673AB7))
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dayValue > 0) {
                Color(0xFFE8F5E9) // Light green tint
            } else {
                Color(0xFFFFEBEE) // Light red tint
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = laborer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = laborer.skillType,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = if (laborer.currentSiteName != null) "🏗️ ${laborer.currentSiteName}" else "⚪ कोई साइट नहीं",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (laborer.currentSiteName != null) MaterialTheme.colorScheme.primary else Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${(laborer.dailyWage * dayValue).toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (dayValue > 0) Color(0xFF2E7D32) else Color.Gray
                    )
                    if (!isSaved) {
                        TextButton(
                            onClick = onSaveIndividual,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("सेव (Save)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "सेव है (Saved)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fractional Attendance Options
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { (value, label, color) ->
                    val isSelected = dayValue == value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) color else Color.Transparent)
                            .clickable { onStatusChange(value) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else color,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * टैब 2: हाज़िरी रिपोर्ट (Attendance Report)
 * - शीर्ष पर डेट रेंज चयन (आज, इस हफ्ते, इस महीने, कस्टम)
 * - कुल प्रेजेंट और एब्सेंट दिनों की गणना
 * - लेबर अनुसार विस्तृत रिपोर्ट (Present Days, Absent Days, Total Wage Earned)
 * - शेयर करने का विकल्प
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceReportTab(
    laborers: List<Laborer>,
    sites: List<Site>,
    allAttendanceLogs: List<Attendance>
) {
    val context = LocalContext.current
    var datePreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }

    val calendar = remember { Calendar.getInstance() }
    val today = remember { calendar.time }

    // Start Date & End Date
    var startDate by remember {
        val c = Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, 1) // Start of this month
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        mutableStateOf(c.time)
    }

    var endDate by remember {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 23)
        c.set(Calendar.MINUTE, 59)
        c.set(Calendar.SECOND, 59)
        mutableStateOf(c.time)
    }

    val displayFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateKeyFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    var selectedSiteId by remember { mutableStateOf<String?>("ALL") }
    var reportSearchQuery by remember { mutableStateOf("") }

    // Date Picker for Custom Start Date
    val openStartDatePicker = {
        val c = Calendar.getInstance().apply { time = startDate }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                startDate = newCal.time
                datePreset = DateRangePreset.CUSTOM
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Date Picker for Custom End Date
    val openEndDatePicker = {
        val c = Calendar.getInstance().apply { time = endDate }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                }
                endDate = newCal.time
                datePreset = DateRangePreset.CUSTOM
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Filter attendance logs within date range
    val filteredLogs = remember(allAttendanceLogs, startDate, endDate, selectedSiteId) {
        val startKey = dateKeyFormat.format(startDate)
        val endKey = dateKeyFormat.format(endDate)

        allAttendanceLogs.filter { log ->
            val logKey = if (log.dateString.isNotBlank()) log.dateString else dateKeyFormat.format(log.date.toDate())
            val inDateRange = logKey in startKey..endKey

            val inSite = when (selectedSiteId) {
                "ALL" -> true
                "UNASSIGNED" -> log.siteId.isBlank()
                else -> log.siteId == selectedSiteId
            }
            inDateRange && inSite
        }
    }

    // Summary stats
    val totalPresentDays = filteredLogs.sumOf { it.dayValue }
    val totalAbsentDays = filteredLogs.count { it.status == "ABSENT" }
    val totalWagesAmount = filteredLogs.sumOf { it.wageAmount }

    val filteredLaborerList = remember(laborers, reportSearchQuery, selectedSiteId) {
        laborers.filter { laborer ->
            val matchesSite = when (selectedSiteId) {
                "ALL" -> true
                "UNASSIGNED" -> laborer.currentSiteId == null
                else -> laborer.currentSiteId == selectedSiteId
            }
            val matchesSearch = if (reportSearchQuery.isBlank()) {
                true
            } else {
                laborer.name.lowercase().contains(reportSearchQuery.trim().lowercase())
            }
            matchesSite && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. डेट रेंज प्रीसेट चिप्स
        item {
            Text(
                text = "रिपोर्ट डेट रेंज चुनें:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilterChip(
                        selected = datePreset == DateRangePreset.TODAY,
                        onClick = {
                            datePreset = DateRangePreset.TODAY
                            val c1 = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                            }
                            val c2 = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
                            }
                            startDate = c1.time
                            endDate = c2.time
                        },
                        label = { Text("आज (Today)") }
                    )
                }

                item {
                    FilterChip(
                        selected = datePreset == DateRangePreset.THIS_WEEK,
                        onClick = {
                            datePreset = DateRangePreset.THIS_WEEK
                            val c1 = Calendar.getInstance().apply {
                                add(Calendar.DAY_OF_YEAR, -6)
                                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                            }
                            val c2 = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
                            }
                            startDate = c1.time
                            endDate = c2.time
                        },
                        label = { Text("पिछले 7 दिन") }
                    )
                }

                item {
                    FilterChip(
                        selected = datePreset == DateRangePreset.THIS_MONTH,
                        onClick = {
                            datePreset = DateRangePreset.THIS_MONTH
                            val c1 = Calendar.getInstance().apply {
                                set(Calendar.DAY_OF_MONTH, 1)
                                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                            }
                            val c2 = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
                            }
                            startDate = c1.time
                            endDate = c2.time
                        },
                        label = { Text("इस महीने (This Month)") }
                    )
                }

                item {
                    FilterChip(
                        selected = datePreset == DateRangePreset.CUSTOM,
                        onClick = {
                            datePreset = DateRangePreset.CUSTOM
                            openStartDatePicker()
                        },
                        label = { Text("कस्टम तारीख 📅") }
                    )
                }
            }
        }

        // 2. चयनित डेट रेंज बॉक्स
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { openStartDatePicker() }
                    ) {
                        Text("शुरू तारीख (From)", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Text(
                            text = displayFormatter.format(startDate),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Icon(
                        Icons.Default.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.padding(horizontal = 8.dp),
                        tint = Color.Gray
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { openEndDatePicker() }
                    ) {
                        Text("अंत तारीख (To)", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Text(
                            text = displayFormatter.format(endDate),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(onClick = {
                        val reportText = """
                            *📊 ठेकेदार हाज़िरी रिपोर्ट*
                            📅 अवधि: ${displayFormatter.format(startDate)} से ${displayFormatter.format(endDate)}
                            ----------------------------
                            🟢 कुल प्रेजेंट: $totalPresentDays दिन
                            🔴 कुल एब्सेंट: $totalAbsentDays दिन
                            💰 कुल मजदूरी: ₹${totalWagesAmount.toInt()}
                            ----------------------------
                            _ठेकेदार ऐप_
                        """.trimIndent()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, reportText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "हाज़िरी रिपोर्ट शेयर करें"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // 3. साइट फ़िल्टर
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    FilterChip(
                        selected = selectedSiteId == "ALL",
                        onClick = { selectedSiteId = "ALL" },
                        label = { Text("सभी साइट्स") }
                    )
                }
                items(sites, key = { it.id }) { site ->
                    FilterChip(
                        selected = selectedSiteId == site.id,
                        onClick = { selectedSiteId = site.id },
                        label = { Text(site.name) }
                    )
                }
            }
        }

        // 4. कुल सारांश कार्ड (Summary Cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🟢 प्रेजेंट (P)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32))
                        Text(
                            text = "$totalPresentDays दिन",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🔴 एब्सेंट (A)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC62828))
                        Text(
                            text = "$totalAbsentDays दिन",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC62828)
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1.2f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("💰 कुल मजदूरी", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "₹${totalWagesAmount.toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 5. सर्च लेबर
        item {
            OutlinedTextField(
                value = reportSearchQuery,
                onValueChange = { reportSearchQuery = it },
                placeholder = { Text("मजदूर के नाम से खोजें...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        item {
            Text(
                text = "मजदूरों का हाज़िरी विवरण (Laborer Breakdown)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // 6. मजदूर-वार रिपोर्ट कार्ड
        if (filteredLaborerList.isEmpty()) {
            item {
                Text(
                    text = "इस फ़िल्टर में कोई मजदूर नहीं मिला।",
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        } else {
            items(filteredLaborerList, key = { it.id }) { laborer ->
                val laborerLogs = filteredLogs.filter { it.laborerId == laborer.id }
                val pDays = laborerLogs.sumOf { it.dayValue }
                val aDays = laborerLogs.count { it.status == "ABSENT" }
                val earnedWage = laborerLogs.sumOf { it.wageAmount }

                LaborerReportCard(
                    laborer = laborer,
                    presentDays = pDays,
                    absentDays = aDays,
                    totalWage = earnedWage,
                    logs = laborerLogs
                )
            }
        }
    }
}

/**
 * रिपोर्ट के अंदर प्रत्येक लेबर का कार्ड जिसमें प्रेजेंट दिन, एब्सेंट दिन और कुल मजदूरी दिखाई जाती है
 */
@Composable
fun LaborerReportCard(
    laborer: Laborer,
    presentDays: Double,
    absentDays: Int,
    totalWage: Double,
    logs: List<Attendance>
) {
    var expanded by remember { mutableStateOf(false) }
    val sortedLogs = remember(logs) {
        logs.sortedByDescending { it.dateString }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = laborer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (laborer.currentSiteName != null) "🏗️ साइट: ${laborer.currentSiteName}" else "⚪ कोई साइट नहीं",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${totalWage.toInt()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "कुल मजदूरी",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Present Badge
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "🟢 दिहाड़ी: $presentDays",
                        color = Color(0xFF2E7D32),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Absent Badge
                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "🔴 एब्सेंट: $absentDays दिन",
                        color = Color(0xFFC62828),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (logs.isNotEmpty()) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(if (expanded) "बंद करें" else "तारीखें देखें", fontSize = 11.sp)
                        Icon(
                            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded && logs.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "हाज़िरी तारीखवार रिकॉर्ड:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    sortedLogs.forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📅 ${log.dateString}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (log.status == "PRESENT") {
                                Text(
                                    text = "🟢 ${log.dayValue} P (₹${log.wageAmount.toInt()})",
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                Text(
                                    text = "🔴 A (एब्सेंट)",
                                    color = Color(0xFFC62828),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
