package com.example.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdvancePayment
import com.example.data.AttendanceRecord
import com.example.data.UserProfile
import com.example.ui.theme.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: AttendanceViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val currentMonthYear by viewModel.currentMonthYear.collectAsStateWithLifecycle()

    val attendanceRecords by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val advancePayments by viewModel.advancePayments.collectAsStateWithLifecycle()
    val hrConnection by viewModel.hrConnection.collectAsStateWithLifecycle()

    // Helper formatting
    val currencyFormat = DecimalFormat("$#,##0.00")
    val decimalFormat = DecimalFormat("0.##")

    // Filtered data for the selected month
    val monthlyRecords = remember(attendanceRecords, currentMonthYear) {
        attendanceRecords.filter { it.dateString.startsWith(currentMonthYear) }
    }
    val monthlyAdvances = remember(advancePayments, currentMonthYear) {
        advancePayments.filter { it.dateString.startsWith(currentMonthYear) }
    }

    // Financial calculations
    val hourlyBaseRate = viewModel.getHourlyRate(userProfile.monthlyBaseSalary)
    val otHourlyRate = viewModel.getOtHourlyRate(userProfile.monthlyBaseSalary)

    val totalOvertimeHours = remember(monthlyRecords) {
        monthlyRecords.sumOf { it.overtimeHours }
    }
    val totalOvertimePay = remember(totalOvertimeHours, otHourlyRate) {
        totalOvertimeHours * otHourlyRate
    }
    val totalAdvances = remember(monthlyAdvances) {
        monthlyAdvances.sumOf { it.amount }
    }
    val estimatedPayout = remember(userProfile.monthlyBaseSalary, totalOvertimePay, totalAdvances) {
        userProfile.monthlyBaseSalary + totalOvertimePay - totalAdvances
    }

    // Current record for the selected date
    val currentDayRecord = remember(attendanceRecords, selectedDate) {
        attendanceRecords.find { it.dateString == selectedDate }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SK Attendance",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (currentRole == "HR Manager") "HR Management Sync (Active)" else "Employee Hub",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentRole == "HR Manager") SpaceNavyWarning else SpaceNavyPrimary
                        )
                    }
                },
                actions = {
                    // Quick role toggle badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E294B))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Role: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                        Box {
                            var dropdownExpanded by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .clickable { dropdownExpanded = true }
                                    .testTag("role_switcher"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentRole,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SpaceNavyPrimary
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Role",
                                    tint = SpaceNavyPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier.background(Color(0xFF161F38))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Employee View", color = Color.White, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        viewModel.setRole("Employee")
                                        dropdownExpanded = false
                                        Toast.makeText(context, "Switched to Employee dashboard", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("HR Manager View", color = Color.White, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        viewModel.setRole("HR Manager")
                                        dropdownExpanded = false
                                        Toast.makeText(context, "Switched to HR Manager dashboard", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B0F19)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = Color(0xFF161F38),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == "home",
                    onClick = { viewModel.setTab("home") },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Dashboard") },
                    label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SpaceNavyPrimary,
                        selectedTextColor = SpaceNavyPrimary,
                        indicatorColor = SpaceNavyPrimary.copy(alpha = 0.15f),
                        unselectedIconColor = Color(0xFF94A3B8),
                        unselectedTextColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.testTag("tab_home")
                )
                NavigationBarItem(
                    selected = currentTab == "analytics",
                    onClick = { viewModel.setTab("analytics") },
                    icon = { Icon(Icons.Default.Calculate, contentDescription = "Calculators") },
                    label = { Text("Analytics", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SpaceNavyPrimary,
                        selectedTextColor = SpaceNavyPrimary,
                        indicatorColor = SpaceNavyPrimary.copy(alpha = 0.15f),
                        unselectedIconColor = Color(0xFF94A3B8),
                        unselectedTextColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.testTag("tab_analytics")
                )
                NavigationBarItem(
                    selected = currentTab == "hr",
                    onClick = { viewModel.setTab("hr") },
                    icon = { Icon(Icons.Default.Share, contentDescription = "HR Sync") },
                    label = { Text("HR Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SpaceNavyPrimary,
                        selectedTextColor = SpaceNavyPrimary,
                        indicatorColor = SpaceNavyPrimary.copy(alpha = 0.15f),
                        unselectedIconColor = Color(0xFF94A3B8),
                        unselectedTextColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.testTag("tab_hr")
                )
                NavigationBarItem(
                    selected = currentTab == "profile",
                    onClick = { viewModel.setTab("profile") },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SpaceNavyPrimary,
                        selectedTextColor = SpaceNavyPrimary,
                        indicatorColor = SpaceNavyPrimary.copy(alpha = 0.15f),
                        unselectedIconColor = Color(0xFF94A3B8),
                        unselectedTextColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier.testTag("tab_profile")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0F19))
                .padding(innerPadding)
        ) {
            // HR access alerts
            if (currentRole == "HR Manager") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SpaceNavyWarning.copy(alpha = 0.15f))
                        .border(1.dp, SpaceNavyWarning.copy(alpha = 0.3f), RoundedCornerShape(0.dp))
                        .padding(vertical = 8.dp, horizontal = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Read Only",
                            tint = SpaceNavyWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HR MODE: Viewing ${userProfile.name}'s shifts. Controls are read-only.",
                            fontSize = 11.sp,
                            color = SpaceNavyWarning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (hrConnection.isLinked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SpaceNavyTertiary.copy(alpha = 0.1f))
                        .border(1.dp, SpaceNavyTertiary.copy(alpha = 0.2f))
                        .padding(vertical = 6.dp, horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SpaceNavyTertiary))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Linked with HR manager: ${hrConnection.hrEmail}",
                            fontSize = 11.sp,
                            color = SpaceNavyTertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Tabs Content
            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    "home" -> HomeScreen(
                        viewModel = viewModel,
                        selectedDate = selectedDate,
                        currentMonthYear = currentMonthYear,
                        currentDayRecord = currentDayRecord,
                        monthlyRecords = monthlyRecords,
                        currentRole = currentRole,
                        currencyFormat = currencyFormat,
                        decimalFormat = decimalFormat,
                        userProfile = userProfile,
                        totalOvertimeHours = totalOvertimeHours,
                        totalOvertimePay = totalOvertimePay,
                        totalAdvances = totalAdvances
                    )
                    "analytics" -> AnalyticsScreen(
                        viewModel = viewModel,
                        currentMonthYear = currentMonthYear,
                        monthlyRecords = monthlyRecords,
                        monthlyAdvances = monthlyAdvances,
                        userProfile = userProfile,
                        totalOvertimeHours = totalOvertimeHours,
                        totalOvertimePay = totalOvertimePay,
                        totalAdvances = totalAdvances,
                        estimatedPayout = estimatedPayout,
                        currencyFormat = currencyFormat,
                        decimalFormat = decimalFormat,
                        currentRole = currentRole
                    )
                    "hr" -> HrConnectScreen(
                        viewModel = viewModel,
                        hrConnection = hrConnection,
                        userProfile = userProfile,
                        currentRole = currentRole
                    )
                    "profile" -> ProfileScreen(
                        viewModel = viewModel,
                        userProfile = userProfile,
                        currentRole = currentRole,
                        currencyFormat = currencyFormat
                    )
                }
            }
        }
    }
}

// ==========================================
// SCREEN 1: HOME / CALENDAR & LOGS
// ==========================================
@Composable
fun HomeScreen(
    viewModel: AttendanceViewModel,
    selectedDate: String,
    currentMonthYear: String,
    currentDayRecord: AttendanceRecord?,
    monthlyRecords: List<AttendanceRecord>,
    currentRole: String,
    currencyFormat: DecimalFormat,
    decimalFormat: DecimalFormat,
    userProfile: UserProfile,
    totalOvertimeHours: Double,
    totalOvertimePay: Double,
    totalAdvances: Double
) {
    val context = LocalContext.current
    val daysInMonth = remember(currentMonthYear) { getDaysInMonth(currentMonthYear) }
    val otHourlyRate = viewModel.getOtHourlyRate(userProfile.monthlyBaseSalary)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1. TOP USER PROFILE SECTION
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gradient Profile Ring/Avatar
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SpaceNavyPrimary, SpaceNavySecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (userProfile.name.isNotEmpty()) userProfile.name.take(2).uppercase() else "SK",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val greeting = when {
                        hour < 12 -> "Good Morning ☀️"
                        hour < 17 -> "Good Afternoon 🌤️"
                        else -> "Good Evening 🌙"
                    }
                    Text(
                        text = greeting,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SpaceNavyPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = userProfile.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "${userProfile.designation} @ ${userProfile.companyName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }

        // 2. 3-COLUMN STATS SUMMARY (Duties, OT, Advance)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: Duties (Shift Counts)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SpaceNavyPrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Work,
                            contentDescription = "Duties",
                            tint = SpaceNavyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "DUTIES",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = "${monthlyRecords.size} Logs",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }

                // Divider line
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(Color(0xFF334155))
                )

                // Column 2: Overtime (Hours & Earnings)
                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SpaceNavyTertiary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Overtime",
                            tint = SpaceNavyTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "OVERTIME",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = "${decimalFormat.format(totalOvertimeHours)}h (+${currencyFormat.format(totalOvertimePay)})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = SpaceNavyTertiary,
                        textAlign = TextAlign.Center
                    )
                }

                // Divider line
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(Color(0xFF334155))
                )

                // Column 3: Advance (Deductions)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SpaceNavyError.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payment,
                            contentDescription = "Advance Taken",
                            tint = SpaceNavyError,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ADVANCES",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = currencyFormat.format(totalAdvances),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = SpaceNavyError
                    )
                }
            }
        }

        // 3. MONTH SWITCHER & CALENDAR VIEW
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Month Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val prevMonth = adjustMonth(currentMonthYear, -1)
                            viewModel.selectMonthYear(prevMonth)
                            viewModel.selectDate("$prevMonth-01")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Prev Month",
                            tint = SpaceNavyPrimary
                        )
                    }

                    Text(
                        text = formatMonthString(currentMonthYear),
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = Color.White
                    )

                    IconButton(
                        onClick = {
                            val nextMonth = adjustMonth(currentMonthYear, 1)
                            viewModel.selectMonthYear(nextMonth)
                            viewModel.selectDate("$nextMonth-01")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Next Month",
                            tint = SpaceNavyPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Date Pill Strip
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(daysInMonth) { dateStr ->
                        val dayNum = dateStr.split("-").last()
                        val isSelected = dateStr == selectedDate
                        val record = monthlyRecords.find { it.dateString == dateStr }

                        val backgroundColor = when {
                            isSelected -> SpaceNavyPrimary
                            record?.shiftType == "Day Shift" -> Color(0xFF1E2D24) // Soft Dark Green
                            record?.shiftType == "Night Shift" -> Color(0xFF322232) // Soft Dark Magenta
                            record?.shiftType == "Off Day" -> Color(0xFF1E293B) // Cool slate dark
                            else -> Color(0xFF0F172A).copy(alpha = 0.4f)
                        }

                        val textColor = when {
                            isSelected -> Color(0xFF0F172A)
                            record != null -> Color.White
                            else -> Color(0xFF94A3B8)
                        }

                        val strokeColor = when {
                            isSelected -> SpaceNavyPrimary
                            record?.shiftType == "Day Shift" -> SpaceNavyTertiary.copy(alpha = 0.4f)
                            record?.shiftType == "Night Shift" -> SpaceNavySecondary.copy(alpha = 0.4f)
                            else -> Color(0xFF334155)
                        }

                        Column(
                            modifier = Modifier
                                .size(height = 72.dp, width = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(backgroundColor)
                                .border(1.dp, strokeColor, RoundedCornerShape(14.dp))
                                .clickable { viewModel.selectDate(dateStr) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = getDayOfWeekAbbreviation(dateStr).uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = textColor.copy(alpha = 0.8f)
                            )
                            Text(
                                text = dayNum,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = textColor
                            )
                            // Small colored dot indicator
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (record?.shiftType) {
                                            "Day Shift" -> SpaceNavyTertiary
                                            "Night Shift" -> SpaceNavySecondary
                                            "Off Day" -> Color(0xFF94A3B8)
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 4. QUICK-TAP SHIFT BUTTONS (Day/Night/Off)
        if (currentRole == "Employee") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "QUICK SHIFT LOGGER (TAP TO MARK DATE)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = SpaceNavyPrimary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeShift = currentDayRecord?.shiftType

                        // Day Shift Quick-Tap
                        val isDay = activeShift == "Day Shift"
                        Button(
                            onClick = {
                                viewModel.logShift(
                                    shiftType = "Day Shift",
                                    location = currentDayRecord?.workLocation ?: "HQ Office",
                                    otHours = currentDayRecord?.overtimeHours ?: 0.0,
                                    comment = currentDayRecord?.comment ?: ""
                                )
                                Toast.makeText(context, "Logged Day Shift for ${formatShortDate(selectedDate)}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("shift_btn_day_shift"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDay) Color(0xFF1E2D24) else Color(0xFF1E294B),
                                contentColor = if (isDay) SpaceNavyTertiary else Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isDay) SpaceNavyTertiary else Color(0xFF334155))
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = "Day Shift", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Day", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Night Shift Quick-Tap
                        val isNight = activeShift == "Night Shift"
                        Button(
                            onClick = {
                                viewModel.logShift(
                                    shiftType = "Night Shift",
                                    location = currentDayRecord?.workLocation ?: "HQ Office",
                                    otHours = currentDayRecord?.overtimeHours ?: 0.0,
                                    comment = currentDayRecord?.comment ?: ""
                                )
                                Toast.makeText(context, "Logged Night Shift for ${formatShortDate(selectedDate)}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("shift_btn_night_shift"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNight) Color(0xFF322232) else Color(0xFF1E294B),
                                contentColor = if (isNight) SpaceNavySecondary else Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isNight) SpaceNavySecondary else Color(0xFF334155))
                        ) {
                            Icon(Icons.Default.NightsStay, contentDescription = "Night Shift", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Night", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Off Day Quick-Tap
                        val isOff = activeShift == "Off Day"
                        Button(
                            onClick = {
                                viewModel.logShift(
                                    shiftType = "Off Day",
                                    location = currentDayRecord?.workLocation ?: "HQ Office",
                                    otHours = 0.0,
                                    comment = currentDayRecord?.comment ?: ""
                                )
                                Toast.makeText(context, "Logged Off Day for ${formatShortDate(selectedDate)}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("shift_btn_off_day"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isOff) Color(0xFF334155) else Color(0xFF1E294B),
                                contentColor = if (isOff) Color.White else Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isOff) Color.White else Color(0xFF334155))
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = "Off Day", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Off", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Selected Date Subheading
        Text(
            text = "SHIFT DETAILS: ${formatFullDate(selectedDate).uppercase()}",
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = SpaceNavyPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // 5. SHIFT LOG DETAILS CARD
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (currentRole == "Employee") {
                    // Editable form
                    var shiftTypeSelection by remember(selectedDate, currentDayRecord) {
                        mutableStateOf(currentDayRecord?.shiftType ?: "Day Shift")
                    }
                    var workLocationText by remember(selectedDate, currentDayRecord) {
                        mutableStateOf(currentDayRecord?.workLocation ?: "HQ Office")
                    }
                    var overtimeHoursText by remember(selectedDate, currentDayRecord) {
                        mutableStateOf(decimalFormat.format(currentDayRecord?.overtimeHours ?: 0.0))
                    }
                    var commentsText by remember(selectedDate, currentDayRecord) {
                        mutableStateOf(currentDayRecord?.comment ?: "")
                    }

                    // Shift selection segmented style buttons in form as well
                    Text(
                        text = "Active Shift Selection",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Day Shift", "Night Shift", "Off Day").forEach { type ->
                            val active = shiftTypeSelection == type
                            val typeColor = when(type) {
                                "Day Shift" -> SpaceNavyTertiary
                                "Night Shift" -> SpaceNavySecondary
                                else -> Color.White
                            }
                            Button(
                                onClick = { shiftTypeSelection = type },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) Color(0xFF1E294B) else Color(0xFF0F172A).copy(alpha = 0.3f),
                                    contentColor = if (active) typeColor else Color(0xFF94A3B8)
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) typeColor.copy(alpha = 0.5f) else Color.Transparent)
                            ) {
                                Text(type, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Location manually pinned
                    Text(
                        text = "Work Location",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = workLocationText,
                        onValueChange = { workLocationText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("location_input"),
                        placeholder = { Text("e.g. Remote, HQ Office, Site Alpha") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = "Location", tint = SpaceNavyPrimary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SpaceNavyPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0B0F19),
                            unfocusedContainerColor = Color(0xFF0B0F19)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Quick location presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("HQ Office", "Site Alpha", "Remote").forEach { loc ->
                            SuggestionChip(
                                onClick = { workLocationText = loc },
                                label = { Text(loc, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = Color(0xFF1E294B)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF334155))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Overtime tracker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Overtime Hours",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                        // Live payout estimation
                        val otVal = overtimeHoursText.toDoubleOrNull() ?: 0.0
                        val liveOtPay = otVal * otHourlyRate
                        Text(
                            text = "+ ${currencyFormat.format(liveOtPay)} Extra",
                            fontSize = 11.sp,
                            color = SpaceNavyTertiary,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = overtimeHoursText,
                            onValueChange = { overtimeHoursText = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ot_hours_input"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = SpaceNavyPrimary,
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0xFF0B0F19),
                                unfocusedContainerColor = Color(0xFF0B0F19)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            placeholder = { Text("0", color = Color.Gray) }
                        )

                        // Quick hours adjusters
                        Button(
                            onClick = {
                                val current = overtimeHoursText.toDoubleOrNull() ?: 0.0
                                overtimeHoursText = decimalFormat.format(current + 1.0)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E294B)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("+1h", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val current = overtimeHoursText.toDoubleOrNull() ?: 0.0
                                val newVal = if (current >= 1.0) current - 1.0 else 0.0
                                overtimeHoursText = decimalFormat.format(newVal)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E294B)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("-1h", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Comments
                    OutlinedTextField(
                        value = commentsText,
                        onValueChange = { commentsText = it },
                        label = { Text("Duty Record Notes & Comments", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SpaceNavyPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0B0F19),
                            unfocusedContainerColor = Color(0xFF0B0F19)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Save / Delete buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentDayRecord != null) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.deleteShiftForSelectedDate()
                                    Toast.makeText(context, "Shift deleted", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("delete_shift_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SpaceNavyError),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SpaceNavyError)
                            ) {
                                Text("Delete Record", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                val otHrs = overtimeHoursText.toDoubleOrNull() ?: 0.0
                                viewModel.logShift(
                                    shiftType = shiftTypeSelection,
                                    location = workLocationText,
                                    otHours = otHrs,
                                    comment = commentsText
                                )
                                Toast.makeText(context, "Shift Saved", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("save_shift_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SpaceNavyPrimary, contentColor = Color(0xFF0F172A))
                        ) {
                            Text(
                                text = if (currentDayRecord == null) "Log Shift Details" else "Update Details",
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                } else {
                    // HR READ ONLY MODE DISPLAY
                    if (currentDayRecord == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "No Record",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No shift logged by employee for this date.",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DetailRow("Shift Type", currentDayRecord.shiftType, isHighlight = true)
                            DetailRow("Work Location", currentDayRecord.workLocation)
                            DetailRow("Overtime Logged", "${decimalFormat.format(currentDayRecord.overtimeHours)} hours")
                            DetailRow("Estimated Overtime Pay", currencyFormat.format(currentDayRecord.overtimeHours * otHourlyRate))
                            DetailRow("Duty Comment", currentDayRecord.comment.ifEmpty { "No comment provided" })
                        }
                    }
                }
            }
        }

        // 6. MONTH SUMMARY TIMELINE LIST
        Text(
            text = "SHIFT TIMELINE LOGS (${monthlyRecords.size})",
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = SpaceNavyPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (monthlyRecords.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Text(
                    text = "No recorded shifts this month. Use calendar or quick mark tools above to track your hours.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    monthlyRecords.forEachIndexed { index, record ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectDate(record.dateString) }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatShortDate(record.dateString),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = "Location", tint = SpaceNavyPrimary, modifier = Modifier.size(11.dp))
                                    Text(record.workLocation, fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                val (bgCol, txtCol) = when (record.shiftType) {
                                    "Day Shift" -> Pair(Color(0xFF1E2D24), SpaceNavyTertiary)
                                    "Night Shift" -> Pair(Color(0xFF322232), SpaceNavySecondary)
                                    else -> Pair(Color(0xFF1E293B), Color.White)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bgCol)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(record.shiftType, fontSize = 10.sp, color = txtCol, fontWeight = FontWeight.Black)
                                }

                                if (record.overtimeHours > 0) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "+${decimalFormat.format(record.overtimeHours)}h Overtime",
                                        fontSize = 10.sp,
                                        color = SpaceNavyTertiary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (index < monthlyRecords.size - 1) {
                            HorizontalDivider(color = Color(0xFF1E294B))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF94A3B8))
        Text(
            text = value,
            fontWeight = if (isHighlight) FontWeight.Black else FontWeight.Bold,
            fontSize = 13.sp,
            color = if (isHighlight) SpaceNavyPrimary else Color.White
        )
    }
}

// ==========================================
// SCREEN 2: FINANCIALS & ANALYTICS
// ==========================================
@Composable
fun AnalyticsScreen(
    viewModel: AttendanceViewModel,
    currentMonthYear: String,
    monthlyRecords: List<AttendanceRecord>,
    monthlyAdvances: List<AdvancePayment>,
    userProfile: UserProfile,
    totalOvertimeHours: Double,
    totalOvertimePay: Double,
    totalAdvances: Double,
    estimatedPayout: Double,
    currencyFormat: DecimalFormat,
    decimalFormat: DecimalFormat,
    currentRole: String
) {
    val context = LocalContext.current
    var inputAmount by remember { mutableStateOf("") }
    var inputDesc by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // High-Fidelity Payslip Statement (Gradient Blue Neon Card)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .shadow(elevation = 12.dp, shape = RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1E294B), Color(0xFF0F172A))
                        )
                    )
                    .border(1.dp, SpaceNavyPrimary.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ESTIMATED MONTH PAYOUT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = SpaceNavyPrimary,
                            letterSpacing = 1.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SpaceNavyPrimary.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "STABLE",
                                color = SpaceNavyPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = currencyFormat.format(estimatedPayout),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )

                    Text(
                        text = "Statement Period: ${formatMonthString(currentMonthYear).uppercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFF334155).copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Breakdown Lines
                    BreakdownItem("Monthly Base Salary", currencyFormat.format(userProfile.monthlyBaseSalary), isHeader = false)
                    Spacer(modifier = Modifier.height(8.dp))
                    BreakdownItem("Overtime Extra Earnings (+)", currencyFormat.format(totalOvertimePay), isHeader = false, valueColor = SpaceNavyTertiary)
                    Spacer(modifier = Modifier.height(8.dp))
                    BreakdownItem("Advance Salary Deduct (-)", "-${currencyFormat.format(totalAdvances)}", isHeader = false, valueColor = SpaceNavyError)
                }
            }
        }

        // Export Report Button
        Button(
            onClick = {
                val reportContent = buildString {
                    appendLine("==========================================")
                    appendLine("          SK ATTENDANCE MONTHLY REPORT     ")
                    appendLine("==========================================")
                    appendLine("Employee Name : ${userProfile.name}")
                    appendLine("Designation   : ${userProfile.designation}")
                    appendLine("Company Name  : ${userProfile.companyName}")
                    appendLine("Report Month  : ${formatMonthString(currentMonthYear)}")
                    appendLine("------------------------------------------")
                    appendLine("Monthly Base Salary   : ${currencyFormat.format(userProfile.monthlyBaseSalary)}")
                    appendLine("Total Overtime Hours  : ${decimalFormat.format(totalOvertimeHours)} hrs")
                    appendLine("Overtime Earnings (+) : ${currencyFormat.format(totalOvertimePay)}")
                    appendLine("Advance Salary Taken  : -${currencyFormat.format(totalAdvances)}")
                    appendLine("------------------------------------------")
                    appendLine("TOTAL ESTIMATED PAYOUT: ${currencyFormat.format(estimatedPayout)}")
                    appendLine("==========================================")
                    appendLine("Generated locally on: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}")
                    appendLine("HR Connected  : ${if (viewModel.hrConnection.value.isLinked) "Yes" else "No"}")
                    appendLine("==========================================")
                }

                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, reportContent)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Slip"))
                Toast.makeText(context, "Slip Export Generated", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("export_report_btn")
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(12.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = SpaceNavySecondary, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Download, contentDescription = "Download", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export Pay Slip & Report Statement", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Calculations Guide Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = "Guide", tint = SpaceNavyPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Overtime Estimation Formula", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Standard monthly hours: 160 hrs. Hourly rate: ${currencyFormat.format(viewModel.getHourlyRate(userProfile.monthlyBaseSalary))}/hr.\nOvertime multiplier is premium (1.5x): ${currencyFormat.format(viewModel.getOtHourlyRate(userProfile.monthlyBaseSalary))}/hr.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total OT Registered:", fontSize = 12.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Text("${decimalFormat.format(totalOvertimeHours)} Hours", fontWeight = FontWeight.Black, fontSize = 12.sp, color = SpaceNavyTertiary)
                }
            }
        }

        // Ledger block title
        Text(
            text = "ADVANCE SALARY LEDGER",
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = SpaceNavyPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (currentRole == "Employee") {
            // Log new Advance payment ledger
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "RECORD NEW SALARY ADVANCE DEDUCTION",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = SpaceNavyPrimary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inputAmount,
                            onValueChange = { inputAmount = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("advance_amount_input"),
                            label = { Text("Amount ($)", color = Color(0xFF94A3B8)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = SpaceNavyPrimary,
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0xFF0B0F19),
                                unfocusedContainerColor = Color(0xFF0B0F19)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = inputDesc,
                            onValueChange = { inputDesc = it },
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("advance_desc_input"),
                            label = { Text("Purpose note", color = Color(0xFF94A3B8)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = SpaceNavyPrimary,
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0xFF0B0F19),
                                unfocusedContainerColor = Color(0xFF0B0F19)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val amt = inputAmount.toDoubleOrNull() ?: 0.0
                            if (amt <= 0.0) {
                                Toast.makeText(context, "Enter a valid amount", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            viewModel.addAdvancePayment(amt, dateStr, inputDesc.ifEmpty { "Salary Advance" })
                            inputAmount = ""
                            inputDesc = ""
                            Toast.makeText(context, "Advance logged", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("save_advance_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SpaceNavyPrimary, contentColor = Color(0xFF0F172A))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Deduction Ledger Entry", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Ledger log items
        if (monthlyAdvances.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Text(
                    text = "No advance payment deductions filed for this month.",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    monthlyAdvances.forEachIndexed { index, adv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = adv.description, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = formatShortDate(adv.dateString), fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "-${currencyFormat.format(adv.amount)}",
                                    fontWeight = FontWeight.Black,
                                    color = SpaceNavyError,
                                    fontSize = 14.sp
                                )
                                if (currentRole == "Employee") {
                                    IconButton(
                                        onClick = {
                                            viewModel.deleteAdvancePayment(adv)
                                            Toast.makeText(context, "Deduction deleted", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Entry",
                                            tint = SpaceNavyError,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (index < monthlyAdvances.size - 1) {
                            HorizontalDivider(color = Color(0xFF1E294B))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BreakdownItem(label: String, value: String, isHeader: Boolean, valueColor: Color = Color.White) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = if (isHeader) 13.sp else 12.sp,
            fontWeight = if (isHeader) FontWeight.Black else FontWeight.Bold,
            color = if (isHeader) Color.White else Color(0xFF94A3B8)
        )
        Text(
            text = value,
            fontSize = if (isHeader) 13.sp else 12.sp,
            fontWeight = FontWeight.Black,
            color = valueColor
        )
    }
}

// ==========================================
// SCREEN 3: HR CONNECT & COLLABORATION
// ==========================================
@Composable
fun HrConnectScreen(
    viewModel: AttendanceViewModel,
    hrConnection: com.example.data.HrConnection,
    userProfile: UserProfile,
    currentRole: String
) {
    val context = LocalContext.current
    var inputEmail by remember { mutableStateOf(hrConnection.hrEmail) }
    var inputCode by remember { mutableStateOf(hrConnection.inviteCode) }

    val uniqueEmployeeCode = remember { "SK-EMP-${Math.abs(userProfile.name.hashCode() % 100000)}" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "HR MANAGEMENT SYNC GATE",
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = SpaceNavyPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            text = "Enable seamless shift tracking for your manager. Connecting links your offline database with real-time HR viewing panels, providing accurate payroll audits.",
            fontSize = 12.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.padding(bottom = 16.dp),
            lineHeight = 16.sp
        )

        // Employee pairing unique code card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E294B)),
            border = BorderStroke(1.dp, SpaceNavyPrimary.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "YOUR EXCLUSIVE SYSTEM PAIRING CODE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = uniqueEmployeeCode,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = SpaceNavyPrimary
                    )
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("SK Employee Code", uniqueEmployeeCode)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied pairing code", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = SpaceNavyPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Provide this system code to your HR Representative to enable automated cross-referencing.",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Link Form card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (hrConnection.isLinked) "SYNCED ACTIVE REPRESENTATIVE" else "LINK NEW HR MANAGER",
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = SpaceNavyPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (hrConnection.isLinked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SpaceNavyTertiary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Linked",
                                tint = SpaceNavyTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = hrConnection.hrEmail, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color.White)
                            Text(text = "Sync Status: Active & Secured", fontSize = 11.sp, color = SpaceNavyTertiary, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (currentRole == "Employee") {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.disconnectHr()
                                inputEmail = ""
                                inputCode = ""
                                Toast.makeText(context, "Sync Link Disconnected", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SpaceNavyError),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SpaceNavyError)
                        ) {
                            Text("Disconnect Authorized Representative Link", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    if (currentRole == "Employee") {
                        OutlinedTextField(
                            value = inputEmail,
                            onValueChange = { inputEmail = it },
                            label = { Text("Manager Representative Email", color = Color(0xFF94A3B8)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hr_email_input"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email", tint = SpaceNavyPrimary) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = SpaceNavyPrimary,
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0xFF0B0F19),
                                unfocusedContainerColor = Color(0xFF0B0F19)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = inputCode,
                            onValueChange = { inputCode = it },
                            label = { Text("Verification Manager PIN", color = Color(0xFF94A3B8)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hr_code_input"),
                            singleLine = true,
                            placeholder = { Text("e.g. HR-903-SK", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = SpaceNavyPrimary,
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0xFF0B0F19),
                                unfocusedContainerColor = Color(0xFF0B0F19)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (inputEmail.isEmpty() || !inputEmail.contains("@")) {
                                    Toast.makeText(context, "Enter a valid HR email", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (inputCode.isEmpty()) {
                                    Toast.makeText(context, "Verification PIN cannot be empty", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.connectHr(inputEmail, inputCode)
                                Toast.makeText(context, "Sync Link Verified", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("save_hr_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SpaceNavyPrimary, contentColor = Color(0xFF0F172A))
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = "Connect Sync", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Establish Real-time Synchronization", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    } else {
                        Text(
                            text = "No HR representative connected yet.",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 4: PROFILE & STYLING SETTINGS
// ==========================================
@Composable
fun ProfileScreen(
    viewModel: AttendanceViewModel,
    userProfile: UserProfile,
    currentRole: String,
    currencyFormat: DecimalFormat
) {
    val context = LocalContext.current

    var editName by remember(userProfile) { mutableStateOf(userProfile.name) }
    var editDesignation by remember(userProfile) { mutableStateOf(userProfile.designation) }
    var editCompany by remember(userProfile) { mutableStateOf(userProfile.companyName) }
    var editSalary by remember(userProfile) { mutableStateOf(userProfile.monthlyBaseSalary.toString()) }
    var editDarkMode by remember(userProfile) { mutableStateOf(userProfile.useDarkMode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // High fidelity Profile Badge
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circle avatar gradient ring
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SpaceNavyPrimary, SpaceNavySecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (userProfile.name.isNotEmpty()) userProfile.name.take(2).uppercase() else "SK",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(text = userProfile.name, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color.White)
                    Text(text = "${userProfile.designation} • ${userProfile.companyName}", fontSize = 12.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Monthly Base Salary: ${currencyFormat.format(userProfile.monthlyBaseSalary)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = SpaceNavyPrimary
                    )
                }
            }
        }

        // Profile Details Header
        Text(
            text = "PROFILE CONFIGURATION SETTINGS",
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = SpaceNavyPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (currentRole == "Employee") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input"),
                        label = { Text("Employee Full Name", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SpaceNavyPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0B0F19),
                            unfocusedContainerColor = Color(0xFF0B0F19)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = editDesignation,
                        onValueChange = { editDesignation = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_post_input"),
                        label = { Text("Post / Designation", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SpaceNavyPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0B0F19),
                            unfocusedContainerColor = Color(0xFF0B0F19)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = editCompany,
                        onValueChange = { editCompany = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_company_input"),
                        label = { Text("Company Name", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SpaceNavyPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0B0F19),
                            unfocusedContainerColor = Color(0xFF0B0F19)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = editSalary,
                        onValueChange = { editSalary = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_salary_input"),
                        label = { Text("Monthly Base Salary ($)", color = Color(0xFF94A3B8)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SpaceNavyPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0B0F19),
                            unfocusedContainerColor = Color(0xFF0B0F19)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            val sal = editSalary.toDoubleOrNull() ?: 0.0
                            if (editName.isEmpty()) {
                                Toast.makeText(context, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (sal <= 0.0) {
                                Toast.makeText(context, "Salary must be greater than zero", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.updateProfile(
                                name = editName,
                                designation = editDesignation,
                                companyName = editCompany,
                                baseSalary = sal,
                                useDarkMode = editDarkMode
                            )
                            Toast.makeText(context, "Profile settings successfully saved", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("save_profile_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SpaceNavyPrimary, contentColor = Color(0xFF0F172A))
                    ) {
                        Text("Save Profile Changes", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
                border = BorderStroke(1.dp, Color(0xFF1E294B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "HR MODE: You are viewing the employee profile configuration. Editing capabilities are locked.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // System information block
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161F38)),
            border = BorderStroke(1.dp, Color(0xFF1E294B))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "SK Attendance Manager", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
                Text(text = "Enterprise Suite • v1.0.0", fontSize = 11.sp, color = SpaceNavyPrimary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Encrypted local database sync. Payroll audits verified.",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


// ==========================================
// DATE & MONTH FORMATTING HELPER FUNCTIONS
// ==========================================

fun getDaysInMonth(monthYearString: String): List<String> {
    val days = mutableListOf<String>()
    try {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val date = sdf.parse(monthYearString) ?: return emptyList()
        val cal = Calendar.getInstance()
        cal.time = date
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val parts = monthYearString.split("-")
        for (i in 1..totalDays) {
            val dayStr = String.format(Locale.US, "%02d", i)
            days.add("${parts[0]}-${parts[1]}-$dayStr")
        }
    } catch (e: Exception) {
        val parts = monthYearString.split("-")
        val monthPart = if (parts.size >= 2) parts[1] else "07"
        val yearPart = if (parts.isNotEmpty()) parts[0] else "2026"
        for (i in 1..30) {
            days.add("$yearPart-$monthPart-${String.format(Locale.US, "%02d", i)}")
        }
    }
    return days
}

fun adjustMonth(currentMonthYear: String, offset: Int): String {
    try {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val date = sdf.parse(currentMonthYear) ?: return currentMonthYear
        val cal = Calendar.getInstance()
        cal.time = date
        cal.add(Calendar.MONTH, offset)
        return sdf.format(cal.time)
    } catch (e: Exception) {
        return currentMonthYear
    }
}

fun formatMonthString(monthYearString: String): String {
    try {
        val parser = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val date = parser.parse(monthYearString) ?: return monthYearString
        val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return formatter.format(date)
    } catch (e: Exception) {
        return monthYearString
    }
}

fun formatFullDate(dateString: String): String {
    try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = parser.parse(dateString) ?: return dateString
        val formatter = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        return formatter.format(date)
    } catch (e: Exception) {
        return dateString
    }
}

fun formatShortDate(dateString: String): String {
    try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = parser.parse(dateString) ?: return dateString
        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return formatter.format(date)
    } catch (e: Exception) {
        return dateString
    }
}

fun getDayOfWeekAbbreviation(dateString: String): String {
    try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = parser.parse(dateString) ?: return ""
        val formatter = SimpleDateFormat("EEE", Locale.getDefault())
        return formatter.format(date)
    } catch (e: Exception) {
        return ""
    }
}
