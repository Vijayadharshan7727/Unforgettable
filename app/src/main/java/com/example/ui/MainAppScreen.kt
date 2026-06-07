package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val activeTab by viewModel.currentTab.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val userState by viewModel.userState.collectAsState()
    val notifs by viewModel.notifications.collectAsState()
    
    val scope = rememberCoroutineScope()
    var showSettings by remember { mutableStateOf(false) }
    var showNotificationsOverlay by remember { mutableStateOf(false) }

    // Onboarding Redirect
    if (userState != null && !userState!!.onboardingCompleted) {
        OnboardingScreen(onComplete = { name, weight, goal, vehicle, model, plate, salary ->
            viewModel.saveUserProfile(name, weight, goal, vehicle, model, plate, true, salary)
        })
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UnforgettableLogo(logoSize = 36.dp)
                            Column {
                                Text(
                                    text = "UNFORGETTABLE",
                                    style = Typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = ElectricCyan,
                                        letterSpacing = 2.sp
                                    )
                                )
                                Text(
                                    text = "Your Life. Tracked. Never Forgotten.",
                                    style = Typography.labelMedium.copy(color = TextMuted, fontSize = 9.sp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showNotificationsOverlay = true },
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = ElectricCyan
                                )
                                val unreadCount = notifs.filter { !it.read }.size
                                if (unreadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .align(Alignment.TopEnd)
                                            .background(AlertRedPulsing, CircleShape)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = ElectricCyan
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = DeepNavyBlack,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                BottomNavigationBar(
                    activeTab = activeTab,
                    onTabSelected = { viewModel.selectTab(it) }
                )
            },
            floatingActionButton = {
                CockpitFAB(activeTab = activeTab, viewModel = viewModel)
            },
            containerColor = DeepNavyBlack,
            modifier = modifier.drawBehind {
                // Glow highlights mimicking space cockpit
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SoftPurple.copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(0f, size.height * 0.2f),
                        radius = size.width * 0.8f
                    ),
                    radius = size.width * 0.8f,
                    center = Offset(0f, size.height * 0.2f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricCyan.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width, size.height * 0.8f),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width, size.height * 0.8f)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    // Pull to refresh simulation gesture
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                viewModel.triggerRefresh()
                            },
                            onDrag = { _, dragAmount ->
                                // Swipe downwards simulation
                            }
                        )
                    }
            ) {
                if (isRefreshing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = ElectricCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "TabContent"
                ) { tab ->
                    when (tab) {
                        0 -> DashboardTab(viewModel = viewModel)
                        1 -> VehicleTab(viewModel = viewModel)
                        2 -> TasksTab(viewModel = viewModel)
                        3 -> ProductsTab(viewModel = viewModel)
                        4 -> ActivityTab(viewModel = viewModel)
                        5 -> AiHubTab(viewModel = viewModel)
                    }
                }
            }
        }
    }

    if (showSettings && userState != null) {
        SettingsDialog(
            user = userState!!,
            onDismiss = { showSettings = false },
            onSave = { name, weight, goal, vehicle, model, plate, salary ->
                viewModel.saveUserProfile(name, weight, goal, vehicle, model, plate, true, salary)
                showSettings = false
            },
            onClear = {
                viewModel.clearAllData()
                showSettings = false
            }
        )
    }

    if (showNotificationsOverlay) {
        NotificationsOverlay(
            notifications = notifs,
            onDismiss = { showNotificationsOverlay = false },
            onDelete = { viewModel.dismissNotification(it) },
            onClearAll = { viewModel.clearAllNotifications() }
        )
    }
}

// -------------------------------------------------------------
// BOTTOM NAVIGATION
// -------------------------------------------------------------
@Composable
fun BottomNavigationBar(
    activeTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val items = listOf(
        Pair("Home", Icons.Default.Home),
        Pair("Vehicle", Icons.Default.DirectionsCar),
        Pair("Tasks", Icons.Default.CheckCircle),
        Pair("Products", Icons.Default.Inventory2),
        Pair("Activity", Icons.Default.DirectionsRun),
        Pair("AI Hub", Icons.Default.AutoAwesome)
    )

    NavigationBar(
        containerColor = Color(0xFF0F1626), // Glassmorphism translucent base
        tonalElevation = 8.dp,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .border(1.dp, GlassBorder, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
    ) {
        items.forEachIndexed { index, item ->
            NavigationBarItem(
                selected = activeTab == index,
                onClick = { onTabSelected(index) },
                icon = {
                    Icon(
                        imageVector = item.second,
                        contentDescription = item.first,
                        tint = if (activeTab == index) ElectricCyan else TextMuted
                    )
                },
                label = {
                    Text(
                        text = item.first,
                        style = Typography.bodyMedium.copy(
                            fontSize = 10.sp,
                            fontWeight = if (activeTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (activeTab == index) ElectricCyan else TextMuted
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = ElectricCyan.copy(alpha = 0.15f)
                ),
                modifier = Modifier.testTag("nav_tab_$index")
            )
        }
    }
}

// -------------------------------------------------------------
// ADAPTIVE FAB
// -------------------------------------------------------------
@Composable
fun CockpitFAB(activeTab: Int, viewModel: AppViewModel) {
    var showDialog by remember { mutableStateOf(false) }

    val fabColor = when (activeTab) {
        1 -> AmberOrange
        2 -> SoftPurple
        3 -> SafeGreen
        4 -> ElectricCyan
        else -> ElectricCyan
    }

    val fabIcon = when (activeTab) {
        1 -> Icons.Filled.LocalGasStation
        2 -> Icons.Filled.Add
        3 -> Icons.Filled.AddCard
        4 -> Icons.Filled.DirectionsRun
        else -> Icons.Filled.Add
    }

    ExtendedFloatingActionButton(
        onClick = { showDialog = true },
        containerColor = fabColor,
        contentColor = Color.Black,
        shape = RoundedCornerShape(16.dp),
        icon = { Icon(imageVector = fabIcon, contentDescription = "Add Item Action") },
        text = {
            Text(
                text = when (activeTab) {
                    1 -> "Log petrol Fill"
                    2 -> "Add Task/Reminder"
                    3 -> "Add Product"
                    4 -> "Log Activity"
                    else -> "Quick Add"
                },
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold
            )
        },
        modifier = Modifier
            .testTag("action_fab")
            .padding(bottom = 8.dp)
    )

    if (showDialog) {
        when (activeTab) {
            0 -> {
                // Smart quick log steps or reminders
                QuickAddLogDialog(viewModel = viewModel, onDismiss = { showDialog = false })
            }
            1 -> {
                LogPetrolDialog(onDismiss = { showDialog = false }, onSave = { date, litres, cost, odo ->
                    viewModel.logPetrolFill(date, litres, cost, odo)
                    showDialog = false
                })
            }
            2 -> {
                AddTaskReminderDialog(onDismiss = { showDialog = false }, onSave = { title, date, repeat, cat, amount, isMed, dose, timing ->
                    if (isMed) {
                        viewModel.addMedicine(title, dose, timing)
                    } else {
                        viewModel.addReminder(title, date, repeat, cat, amount)
                    }
                    showDialog = false
                })
            }
            3 -> {
                AddProductDialog(onDismiss = { showDialog = false }, onSave = { name, cat, purchase, expiry, notes ->
                    viewModel.addProduct(name, cat, purchase, expiry, notes)
                    showDialog = false
                })
            }
            4 -> {
                ActivityLogSelectorDialog(
                    onDismiss = { showDialog = false },
                    onStepsSelected = { steps ->
                        viewModel.logDailySteps(steps)
                        showDialog = false
                    },
                    onTravelSelected = { date, mode, distance, from, to ->
                        viewModel.logTravel(date, mode, distance, from, to)
                        showDialog = false
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// DYNAMIC LUXURY LOGO COMPONENT
// -------------------------------------------------------------
@Composable
fun UnforgettableLogo(
    modifier: Modifier = Modifier,
    logoSize: Dp = 40.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "CoreLogoAnimation")
    
    // Smooth dual rotating orbits
    val angle1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "OrbitRotationLeft"
    )
    val angle2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "OrbitRotationRight"
    )

    // Breathing pulse core aura
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HaloPulseCore"
    )

    val colorCyan = ElectricCyan
    val colorPurple = SoftPurple

    Canvas(modifier = modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = size.minDimension / 2.3f

        // 1. Core ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colorCyan.copy(alpha = 0.25f * pulseScale), Color.Transparent),
                center = center,
                radius = radius * 1.6f
            ),
            radius = radius * 1.6f
        )

        // 2. High-Tech dashed outer track
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                color = colorCyan.copy(alpha = 0.2f)
                style = PaintingStyle.Stroke
                strokeWidth = 1.5.dp.toPx()
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 12f), 0f)
            }
            canvas.drawCircle(center, radius, paint)
        }

        // 3. Mini inner purple dashed track
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                color = colorPurple.copy(alpha = 0.2f)
                style = PaintingStyle.Stroke
                strokeWidth = 1f.dp.toPx()
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f), 0f)
            }
            canvas.drawCircle(center, radius * 0.72f, paint)
        }

        // 4. Draw orbital nodes spinning
        // Main cyan node on outer track
        val piFloat = kotlin.math.PI.toFloat()
        val rad1 = angle1 * (piFloat / 180f)
        val node1X = center.x + radius * kotlin.math.cos(rad1)
        val node1Y = center.y + radius * kotlin.math.sin(rad1)
        drawCircle(
            color = colorCyan,
            radius = 3.dp.toPx(),
            center = Offset(node1X, node1Y)
        )
        // Glow beacon for node 1
        drawCircle(
            color = colorCyan.copy(alpha = 0.4f),
            radius = 6.dp.toPx(),
            center = Offset(node1X, node1Y)
        )

        // Secondary purple node on inner track
        val rad2 = angle2 * (piFloat / 180f)
        val node2X = center.x + (radius * 0.72f) * kotlin.math.cos(rad2)
        val node2Y = center.y + (radius * 0.72f) * kotlin.math.sin(rad2)
        drawCircle(
            color = colorPurple,
            radius = 2.dp.toPx(),
            center = Offset(node2X, node2Y)
        )

        // 5. Interconnected memory vector link (Central Infinity Loop design motif)
        val coreSpacing = 5.dp.toPx()
        
        // Left loop node
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colorCyan, colorCyan.copy(alpha = 0.1f)),
                center = Offset(center.x - coreSpacing, center.y),
                radius = 3.5.dp.toPx()
            ),
            radius = 3.5.dp.toPx(),
            center = Offset(center.x - coreSpacing, center.y)
        )

        // Right loop node
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colorPurple, colorPurple.copy(alpha = 0.1f)),
                center = Offset(center.x + coreSpacing, center.y),
                radius = 3.5.dp.toPx()
            ),
            radius = 3.5.dp.toPx(),
            center = Offset(center.x + coreSpacing, center.y)
        )

        // Continuous luxury bridge vector
        drawLine(
            color = Color.White.copy(alpha = 0.75f),
            start = Offset(center.x - coreSpacing, center.y),
            end = Offset(center.x + coreSpacing, center.y),
            strokeWidth = 1.25.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

// -------------------------------------------------------------
// STAGGERED FADE-IN & SLIDE-UP ANIMATED WRAPPER
// -------------------------------------------------------------
@Composable
fun StaggeredFadeInSlideUp(
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 500,
                easing = EaseOutQuart
            )
        ) + slideInVertically(
            initialOffsetY = { 60 },
            animationSpec = tween(
                durationMillis = 500,
                easing = EaseOutQuart
            )
        ),
        exit = fadeOut()
    ) {
        content()
    }
}

// -------------------------------------------------------------
// GLASSMORPHISM CARD COMPONENT
// -------------------------------------------------------------
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clickable(onClick = onClick)
            .background(GlassBg, RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    } else {
        modifier
            .background(GlassBg, RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    }

    Column(
        modifier = cardModifier,
        content = content
    )
}

// -------------------------------------------------------------
// TAB 1: DASHBOARD (HOME)
// -------------------------------------------------------------
@Composable
fun DashboardTab(viewModel: AppViewModel) {
    val user by viewModel.userState.collectAsState()
    val notifs by viewModel.notifications.collectAsState()
    val todaySteps by viewModel.todaySteps.collectAsState()
    val fuelLogs by viewModel.fuelLogs.collectAsState()
    val travelLogs by viewModel.travelLogs.collectAsState()
    val checklistItems by viewModel.checklistItems.collectAsState()
    val checklistLogs by viewModel.todayChecklistLogs.collectAsState()
    val products by viewModel.products.collectAsState()
    val reminders by viewModel.pendingReminders.collectAsState()
    val allReminders by viewModel.allReminders.collectAsState()

    val currentCalendar = Calendar.getInstance()
    val hour = currentCalendar.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        hour < 21 -> "Good Evening"
        else -> "Good Night"
    }

    val dateString = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US).format(Date())

    // High Priority Alerts Filter
    val unreadAlerts = notifs.filter { !it.read }
    val highestPriorityAlert = unreadAlerts.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // EXQUISITE CYBER-BRAND BANNER
        item {
            StaggeredFadeInSlideUp(delayMillis = 50) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassBg.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .border(1.dp, GlassBorder.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    UnforgettableLogo(logoSize = 50.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SYSTEM ENGINE SECURE",
                            style = Typography.labelMedium.copy(
                                color = SafeGreen,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "All biometric valves and telemetry logs are active.",
                            style = Typography.bodySmall.copy(color = TextMuted)
                        )
                    }
                }
            }
        }

        // GREETING HEADER
        item {
            StaggeredFadeInSlideUp(delayMillis = 100) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$greeting, ${user?.name ?: "Vijay"} 👋",
                            style = Typography.displayMedium,
                            color = Color.White
                        )
                        Text(
                            text = dateString,
                            style = Typography.bodyMedium,
                            color = TextMuted
                        )
                    }

                    // Streak Fire badge
                    val stepGoal = user?.stepGoal ?: 10000
                    val activeGoalStreak = remember(viewModel.stepsLogs, stepGoal) {
                        var streakCount = 0
                        for (l in viewModel.stepsLogs.value) {
                            if (l.steps >= stepGoal) streakCount++ else break
                        }
                        streakCount
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(AmberOrange.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                            .border(1.dp, AmberOrange.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "Streak",
                            tint = AmberOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$activeGoalStreak Days",
                            style = Typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = AmberOrange)
                        )
                    }
                }
            }
        }

        // SMART ALERT BANNER
        if (highestPriorityAlert != null) {
            item {
                var isPulsed by remember { mutableStateOf(true) }
                val pulseColor by animateColorAsState(
                    targetValue = if (isPulsed) AlertRedPulsing.copy(alpha = 0.6f) else AlertRedPulsing.copy(alpha = 0.1f),
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "PulseColor"
                )

                StaggeredFadeInSlideUp(delayMillis = 200) {
                    GlassCard(
                        borderColor = pulseColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Priority Alert",
                                tint = AlertRedPulsing,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CRITICAL COCKPIT ALERT",
                                    style = Typography.labelMedium.copy(color = AlertRedPulsing, fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = highestPriorityAlert.message,
                                    style = Typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                            IconButton(onClick = { viewModel.markNotifRead(highestPriorityAlert.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // WIDGET: FINANCIAL BALANCE COCKPIT GAUGE
        item {
            val salary = user?.monthlySalary ?: 50000.0
            
            // Calculate current month expenses
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH)
            val currentYear = calendar.get(Calendar.YEAR)
            
            val fuelMonthSum = remember(fuelLogs, currentMonth, currentYear) {
                fuelLogs.filter { log ->
                    val logCal = Calendar.getInstance().apply { timeInMillis = log.timestamp }
                    logCal.get(Calendar.MONTH) == currentMonth && logCal.get(Calendar.YEAR) == currentYear
                }.sumOf { it.cost }
            }
            
            val billMonthSum = remember(allReminders, currentMonth, currentYear) {
                allReminders.filter { rem ->
                    rem.category == "bill" && rem.amount > 0.0 && run {
                        val remCal = Calendar.getInstance().apply { timeInMillis = rem.datetime }
                        remCal.get(Calendar.MONTH) == currentMonth && remCal.get(Calendar.YEAR) == currentYear
                    }
                }.sumOf { it.amount }
            }
            
            val totalMonthExpenses = fuelMonthSum + billMonthSum
            val remainingBalance = (salary - totalMonthExpenses).coerceAtLeast(0.0)
            
            val balancePct = if (salary > 0) (remainingBalance / salary).coerceIn(0.0, 1.0) else 1.0
            val alertColor = when {
                balancePct < 0.2 -> AlertRedPulsing
                balancePct < 0.5 -> AmberOrange
                else -> SafeGreen
            }
            
            var showSalaryEditDialog by remember { mutableStateOf(false) }
            
            if (showSalaryEditDialog) {
                var newSalaryText by remember { mutableStateOf(salary.toInt().toString()) }
                Dialog(onDismissRequest = { showSalaryEditDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardDark,
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "CALIBRATE MONTHLY SALARY",
                                style = Typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                            )
                            OutlinedTextField(
                                value = newSalaryText,
                                onValueChange = { newSalaryText = it },
                                label = { Text("Monthly Salary (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val newSal = newSalaryText.toDoubleOrNull() ?: salary
                                    user?.let { u ->
                                        viewModel.saveUserProfile(
                                            name = u.name,
                                            weight = u.weight,
                                            stepGoal = u.stepGoal,
                                            vehicleName = u.vehicleName,
                                            vehicleModel = u.vehicleModel,
                                            vehiclePlate = u.vehiclePlate,
                                            completed = u.onboardingCompleted,
                                            monthlySalary = newSal
                                        )
                                    }
                                    showSalaryEditDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("SAVE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            
            StaggeredFadeInSlideUp(delayMillis = 300) {
                GlassCard(
                    borderColor = alertColor.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().testTag("finance_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "FINANCIAL INTEGRITY VALVE",
                                style = Typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Remaining Liquid Balance",
                                style = Typography.bodySmall.copy(color = TextMuted)
                            )
                        }
                        
                        Text(
                            text = "Edit Salary",
                            color = ElectricCyan,
                            style = Typography.labelMedium.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
                            modifier = Modifier.clickable { showSalaryEditDialog = true }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "₹${remainingBalance.toInt()}",
                            style = Typography.displayLarge.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = alertColor)
                        )
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${(balancePct * 100).toInt()}% Remaining",
                                style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = alertColor)
                            )
                            Text(
                                text = "Expenses: ₹${totalMonthExpenses.toInt()}",
                                style = Typography.bodyMedium.copy(color = TextMuted)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    LinearProgressIndicator(
                        progress = { balancePct.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = alertColor,
                        trackColor = Color.White.copy(alpha = 0.08f)
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(AmberOrange, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Petrol: ₹${fuelMonthSum.toInt()}",
                                style = Typography.bodySmall.copy(color = TextMuted)
                            )
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(SoftPurple, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bills: ₹${billMonthSum.toInt()}",
                                style = Typography.bodySmall.copy(color = TextMuted)
                            )
                        }
                        
                        Text(
                            text = "Salary: ₹${salary.toInt()}",
                            style = Typography.bodySmall.copy(color = TextMuted, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // GRID WIDGETS LAYOUT
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StaggeredFadeInSlideUp(delayMillis = 400) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // WIDGET 1: STEP progress indicator
                        val targetSteps = user?.stepGoal ?: 10000
                        val currentSteps = todaySteps?.steps ?: 0
                        val progressPercent = (currentSteps.toFloat() / targetSteps.toFloat()).coerceIn(0f, 1f)

                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(160.dp),
                            onClick = { viewModel.selectTab(4) }
                        ) {
                            Text(
                                text = "DAILY STEPS",
                                style = Typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(80.dp)) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.1f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ElectricCyan,
                                        startAngle = -90f,
                                        sweepAngle = progressPercent * 360f,
                                        useCenter = false,
                                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$currentSteps",
                                        style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${(progressPercent * 100).toInt()}%",
                                        style = Typography.labelMedium.copy(color = ElectricCyan, fontSize = 9.sp)
                                    )
                                }
                            }
                        }

                        // WIDGET 2: PETROL LEVEL status
                        val latestFill = fuelLogs.firstOrNull()
                        val totalTravelSinceFill = remember(travelLogs, latestFill) {
                            if (latestFill != null) {
                                travelLogs
                                    .filter { it.timestamp > latestFill.timestamp }
                                    .sumOf { it.km }
                            } else {
                                55.0
                            }
                        }
                        val initialFillLitres = latestFill?.litres ?: 6.5
                        val currentMileage = latestFill?.mileageCalculated ?: 45.0
                        val remainingRange = (initialFillLitres * currentMileage - totalTravelSinceFill).coerceAtLeast(0.0)
                        val fuelPct = (remainingRange / (initialFillLitres * currentMileage)).coerceIn(0.0, 1.0)

                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(160.dp),
                            onClick = { viewModel.selectTab(1) }
                        ) {
                            Text(
                                text = "FUEL GAUGE",
                                style = Typography.labelMedium.copy(color = AmberOrange, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(80.dp)) {
                                    // Draw Semi Radial fuel arc
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.1f),
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = if (fuelPct > 0.25) AmberOrange else AlertRedPulsing,
                                        startAngle = 180f,
                                        sweepAngle = (fuelPct * 180f).toFloat(),
                                        useCenter = false,
                                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.offset(y = 8.dp)
                                ) {
                                    Text(
                                        text = "${(fuelPct * 100).toInt()}%",
                                        style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "~${remainingRange.toInt()} km left",
                                        style = Typography.labelMedium.copy(color = TextMuted, fontSize = 9.sp)
                                    )
                                }
                            }
                        }
                    }
                }

                StaggeredFadeInSlideUp(delayMillis = 500) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // WIDGET 3: TASKS card statistics
                        val totalTasks = checklistItems.size
                        val completedTasks = checklistLogs.filter { it.status == "taken" }.size

                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(120.dp),
                            onClick = { viewModel.selectTab(2) }
                        ) {
                            Text(
                                text = "MORNING PACK",
                                style = Typography.labelMedium.copy(color = SoftPurple, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = if (totalTasks > 0) "$completedTasks / $totalTasks" else "No Items",
                                style = Typography.displayLarge.copy(fontSize = 28.sp, color = Color.White)
                            )
                            Text(
                                text = "items safely logged",
                                style = Typography.bodyMedium.copy(color = TextMuted)
                            )
                        }

                        // WIDGET 4: NEXT PRODUCT EXPIRY alert preview
                        val nextExpiringProduct = products
                            .filter { it.expiryDate > System.currentTimeMillis() }
                            .minByOrNull { it.expiryDate }

                        val daysToExpiry = nextExpiringProduct?.let {
                            (it.expiryDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)
                        } ?: 0L

                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(120.dp),
                            onClick = { viewModel.selectTab(3) }
                        ) {
                            Text(
                                text = "NEXT EXPIRY",
                                style = Typography.labelMedium.copy(color = SafeGreen, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = nextExpiringProduct?.name ?: "N/A",
                                style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White
                            )
                            Text(
                                text = if (nextExpiringProduct != null) "Expires in $daysToExpiry days" else "All is fresh",
                                style = Typography.bodyMedium.copy(
                                    color = if (daysToExpiry <= 7 && nextExpiringProduct != null) AlertRedPulsing else TextMuted
                                )
                            )
                        }
                    }
                }
            }
        }

        // TODAY'S REMINDERS HEADER
        item {
            StaggeredFadeInSlideUp(delayMillis = 600) {
                Text(
                    text = "Today's Alerts & Reminders",
                    style = Typography.titleMedium.copy(color = Color.White, letterSpacing = 0.5.sp)
                )
            }
        }

        // SCROLLABLE LIST OF PENDING REMINDERS & BILLS
        if (reminders.isEmpty()) {
            item {
                StaggeredFadeInSlideUp(delayMillis = 650) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nice job! No pending appointments, exams or bills today. 🚀",
                            style = Typography.bodyMedium.copy(color = TextMuted),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(reminders) { index, reminder ->
                StaggeredFadeInSlideUp(delayMillis = 650 + index * 100) {
                    val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(reminder.datetime))
                    GlassCard(
                        borderColor = when (reminder.category) {
                            "bill" -> AmberOrange.copy(alpha = 0.4f)
                            "appointment" -> ElectricCyan.copy(alpha = 0.4f)
                            "medicine" -> SafeGreen.copy(alpha = 0.4f)
                            else -> SoftPurple.copy(alpha = 0.4f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            when (reminder.category) {
                                                "bill" -> AmberOrange.copy(alpha = 0.15f)
                                                "appointment" -> ElectricCyan.copy(alpha = 0.15f)
                                                "medicine" -> SafeGreen.copy(alpha = 0.15f)
                                                else -> SoftPurple.copy(alpha = 0.15f)
                                            }, CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (reminder.category) {
                                            "bill" -> Icons.Default.ReceiptLong
                                            "appointment" -> Icons.Default.Alarm
                                            "medicine" -> Icons.Default.MedicalServices
                                            else -> Icons.Default.AlarmOn
                                        },
                                        contentDescription = reminder.category,
                                        tint = when (reminder.category) {
                                            "bill" -> AmberOrange
                                            "appointment" -> ElectricCyan
                                            "medicine" -> SafeGreen
                                            else -> SoftPurple
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = reminder.title,
                                        style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Due: $dateStr",
                                        style = Typography.bodyMedium.copy(color = TextMuted)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (reminder.amount > 0) {
                                    Text(
                                        text = "₹${reminder.amount.toInt()}",
                                        style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = AmberOrange),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                IconButton(onClick = { viewModel.completeReminder(reminder.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Complete",
                                        tint = SafeGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

// -------------------------------------------------------------
// TAB 2: VEHICLE TRACKER
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleTab(viewModel: AppViewModel) {
    val user by viewModel.userState.collectAsState()
    val fuelLogs by viewModel.fuelLogs.collectAsState()
    val travelLogs by viewModel.travelLogs.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()

    var selectedVehicleId by remember { mutableStateOf<Long?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    val selectedVehicle = remember(vehicles, selectedVehicleId) {
        vehicles.find { it.id == selectedVehicleId }
            ?: vehicles.find { it.isPrimary }
            ?: vehicles.firstOrNull()
    }

    // Hybrid math fallback to original if database has no custom profiles
    val latestFill = fuelLogs.firstOrNull()
    val totalTravelSinceFill = remember(travelLogs, latestFill) {
        if (latestFill != null) {
            travelLogs
                .filter { it.timestamp > latestFill.timestamp }
                .sumOf { it.km }
        } else {
            55.0
        }
    }
    val initialFillLitres = latestFill?.litres ?: 6.5
    val calcMileage = latestFill?.mileageCalculated ?: 45.0
    val calcRemainingRange = (initialFillLitres * calcMileage - totalTravelSinceFill).coerceAtLeast(0.0)

    val currentOdo = selectedVehicle?.odometer ?: fuelLogs.firstOrNull()?.odometer ?: 10760.0
    val currentMileage = selectedVehicle?.mileage ?: calcMileage
    val fuelPct = selectedVehicle?.fuelLevel ?: (calcRemainingRange / (initialFillLitres * calcMileage)).coerceIn(0.0, 1.0)
    val remainingRange = if (selectedVehicle != null) (6.5 * selectedVehicle.mileage * selectedVehicle.fuelLevel) else calcRemainingRange
    val nextServiceDate = selectedVehicle?.nextServiceDate ?: (System.currentTimeMillis() + 60L * 24 * 60 * 60 * 1000)

    val alerts = remember(fuelLogs, travelLogs, selectedVehicle) {
        val list = mutableListOf<String>()
        if (selectedVehicle != null) {
            if (selectedVehicle.fuelLevel < 0.20) {
                list.add("⚠️ Critical low fuel warning on ${selectedVehicle.name} (${(selectedVehicle.fuelLevel * 100).toInt()}% left) — consider refuelling!")
            }
            val daysToService = ((selectedVehicle.nextServiceDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L))
            if (daysToService <= 0) {
                list.add("🔴 SERVICE OVERDUE — scheduled on ${SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(selectedVehicle.nextServiceDate))}")
            } else if (daysToService <= 7) {
                list.add("🕒 Service scheduled in $daysToService day(s) (${SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(selectedVehicle.nextServiceDate))})")
            }
        } else {
            val daysAgoFill = latestFill?.let { (System.currentTimeMillis() - it.timestamp) / (24 * 60 * 60 * 1000) } ?: 12
            if (daysAgoFill > 8) {
                list.add("Last filled $daysAgoFill days ago — consider refuelling")
            }
            if (totalTravelSinceFill > 150.0) {
                list.add("You've travelled ${totalTravelSinceFill.toInt()}km since last fill")
            }
        }
        list.add("Average fill interval: every 10 days")
        list
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // VEHICLES LIST / CAROUSEL SELECTOR
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YOUR VEHICLE SQUAD",
                        style = Typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "+ ADD VEHICLE",
                        color = ElectricCyan,
                        style = Typography.labelMedium.copy(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline),
                        modifier = Modifier
                            .clickable { showAddDialog = true }
                            .testTag("add_vehicle_btn")
                    )
                }

                if (vehicles.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No custom vehicles active yet. Monitor details by typing your vehicle specs above! 🚗",
                            style = Typography.bodyMedium.copy(color = TextMuted)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        vehicles.forEach { vehicle ->
                            val isSelected = selectedVehicle?.id == vehicle.id
                            Surface(
                                modifier = Modifier
                                    .width(140.dp)
                                    .clickable { selectedVehicleId = vehicle.id },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) ElectricCyan else GlassBorder
                                ),
                                color = if (isSelected) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = vehicle.name,
                                            style = Typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (vehicle.isPrimary) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Primary",
                                                tint = AmberOrange,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = vehicle.plate,
                                        style = Typography.labelMedium.copy(color = TextMuted)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(
                                                    if (vehicle.fuelLevel > 0.25) SafeGreen else AlertRedPulsing,
                                                    CircleShape
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Fuel: ${(vehicle.fuelLevel * 100).toInt()}%",
                                            style = Typography.bodySmall.copy(fontSize = 11.sp, color = TextMuted)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // VEHICLE HEADER DISPLAYCARD
        item {
            val vName = selectedVehicle?.name ?: user?.vehicleName ?: "TVS Raider 125"
            val vPlate = selectedVehicle?.plate ?: user?.vehiclePlate ?: "TN 07 BQ 7227"
            val vModel = selectedVehicle?.model ?: user?.vehicleModel ?: "Raider 125"

            GlassCard(
                borderColor = if (selectedVehicle != null) ElectricCyan.copy(alpha = 0.4f) else AmberOrange.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth().testTag("vehicle_header_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = vName,
                            style = Typography.displayMedium.copy(fontSize = 22.sp),
                            color = Color.White
                        )
                        Text(
                            text = "REG: $vPlate | MODEL: $vModel",
                            style = Typography.labelMedium.copy(color = TextMuted)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (selectedVehicle != null) {
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit specs",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { viewModel.deleteVehicle(selectedVehicle.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete vehicle",
                                    tint = AlertRedPulsing.copy(alpha = 0.8f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(AmberOrange.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = "Vehicle",
                                    tint = AmberOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "CURRENT ODO", style = Typography.labelMedium.copy(color = TextMuted))
                        Text(text = "${currentOdo.toInt()} km", style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                    Column {
                        Text(text = "ESTIMATED RANGE", style = Typography.labelMedium.copy(color = TextMuted))
                        Text(text = "${remainingRange.toInt()} km", style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = ElectricCyan))
                    }
                    Column {
                        Text(text = "AVG MILEAGE", style = Typography.labelMedium.copy(color = TextMuted))
                        Text(text = "${"%.1f".format(currentMileage)} km/l", style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = SafeGreen))
                    }
                }
            }
        }

        // NEXT SERVICE DATE METRIC
        item {
            val daysToService = ((nextServiceDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L))
            val dateFormatted = SimpleDateFormat("dd MMMM yyyy", Locale.US).format(Date(nextServiceDate))
            val (statusText, statusColor) = when {
                daysToService <= 0 -> "SERVICE OVERDUE 🚨" to AlertRedPulsing
                daysToService <= 10 -> "DUE VERY SOON 🕒" to AmberOrange
                else -> "HEALTHY STATUS 👍" to SafeGreen
            }

            GlassCard(
                borderColor = statusColor.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEXT SCHEDULED SERVICE",
                            style = Typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dateFormatted,
                            style = Typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (daysToService > 0) "Expected in $daysToService days" else "Overdue by ${-daysToService} days",
                            style = Typography.bodySmall.copy(color = TextMuted)
                        )
                    }
                    
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = Typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = statusColor),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // FULL CIRCULAR ADVANCED COCKPIT FUEL LEVEL GAUGE
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "COCKPIT FUEL GAUGE",
                    style = Typography.labelMedium.copy(color = AmberOrange, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(160.dp)) {
                        // Background full arc
                        drawArc(
                            color = Color.White.copy(alpha = 0.08f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Colored fuel consumption sweep
                        drawArc(
                            color = if (fuelPct > 0.25) AmberOrange else AlertRedPulsing,
                            startAngle = 135f,
                            sweepAngle = (270f * fuelPct).toFloat(),
                            useCenter = false,
                            style = Stroke(
                                width = 12.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 5f), 0f)
                            )
                        )

                        // Draw level graduation dashes
                        for (i in 0..10) {
                            val angle = 135f + (i * 27f)
                            val rad = angle * PI / 180f
                            val startX = (size.width / 2) + (size.width / 2 - 15.dp.toPx()) * cos(rad).toFloat()
                            val startY = (size.height / 2) + (size.height / 2 - 15.dp.toPx()) * sin(rad).toFloat()
                            val endX = (size.width / 2) + (size.width / 2 - 5.dp.toPx()) * cos(rad).toFloat()
                            val endY = (size.height / 2) + (size.height / 2 - 5.dp.toPx()) * sin(rad).toFloat()
                            drawLine(
                                color = Color.White.copy(alpha = 0.3f),
                                start = Offset(startX, startY),
                                end = Offset(endX, endY),
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        // Drawing Pointer needle pointing to remaining percentage
                        val needleAngle = 135f + (270f * fuelPct).toFloat()
                        val needleRad = needleAngle * PI / 180f
                        val needleLength = size.width / 2 - 25.dp.toPx()
                        val needleEndX = (size.width / 2) + needleLength * cos(needleRad).toFloat()
                        val needleEndY = (size.height / 2) + needleLength * sin(needleRad).toFloat()

                        drawLine(
                            color = ElectricCyan,
                            start = Offset(size.width / 2, size.height / 2),
                            end = Offset(needleEndX, needleEndY),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawCircle(color = ElectricCyan, radius = 6.dp.toPx())
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset(y = 50.dp)
                    ) {
                        Text(
                            text = "${(fuelPct * 100).toInt()}%",
                            style = Typography.displayLarge.copy(fontSize = 32.sp),
                            color = Color.White
                        )
                        val estimatedLitresDisplay = (selectedVehicle?.fuelCapacity ?: initialFillLitres) * fuelPct
                        val maxLitresDisplay = selectedVehicle?.fuelCapacity ?: initialFillLitres
                        Text(
                            text = "LITRES: ${"%.1f".format(estimatedLitresDisplay)}/${"%.1f".format(maxLitresDisplay)}",
                            style = Typography.labelMedium.copy(color = TextMuted)
                        )
                    }
                }
            }
        }

        // TRAVEL MILEAGE HISTORY CHART
        if (fuelLogs.size >= 2) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "MILEAGE TRENDS (LATEST FILL REFILLS)",
                        style = Typography.labelMedium.copy(color = SafeGreen, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val maxPoints = fuelLogs.take(6).reversed()
                        val sizeX = size.width / (maxPoints.size - 1).coerceAtLeast(1)
                        val paddingBorder = 15.dp.toPx()

                        // Calculate Y constraints representing mileage around 35 to 55 km/l
                        val mileagesList = maxPoints.map { it.mileageCalculated }
                        val minM = (mileagesList.minOrNull() ?: 35.0).coerceAtMost(35.0)
                        val maxM = (mileagesList.maxOrNull() ?: 55.0).coerceAtLeast(55.0)
                        val rangeM = maxM - minM

                        val coordinates = maxPoints.mapIndexed { idx, log ->
                            val x = idx * sizeX
                            val pct = (log.mileageCalculated - minM) / rangeM
                            val y = size.height - paddingBorder - (pct * (size.height - 2 * paddingBorder)).toFloat()
                            Offset(x, y)
                        }

                        val strokePath = Path().apply {
                            coordinates.forEachIndexed { index, point ->
                                if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                            }
                        }

                        drawPath(
                            path = strokePath,
                            color = SafeGreen,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Draw gradients under line
                        if (coordinates.size > 1) {
                            val fillPath = Path().apply {
                                addPath(strokePath)
                                lineTo(coordinates.last().x, size.height)
                                lineTo(coordinates.first().x, size.height)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(SafeGreen.copy(alpha = 0.25f), Color.Transparent)
                                )
                            )
                        }

                        // Drawing connection dot anchors
                        coordinates.forEachIndexed { i, point ->
                            drawCircle(color = Color.Black, radius = 5.dp.toPx(), center = point)
                            drawCircle(color = SafeGreen, radius = 3.dp.toPx(), center = point)
                        }
                    }

                    // Bottom labels matching chart anchors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        fuelLogs.take(6).reversed().forEach { log ->
                            val labelStr = SimpleDateFormat("dd MMM", Locale.US).format(Date(log.timestamp))
                            Text(
                                text = labelStr,
                                style = Typography.labelMedium.copy(fontSize = 8.sp, color = TextMuted)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Vehicle Intel Rules",
                style = Typography.titleMedium.copy(color = Color.White)
            )
        }

        items(alerts) { alert ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = "Alert",
                    tint = AmberOrange,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = alert, style = Typography.bodyMedium, color = Color.White)
            }
        }

        // TRAVEL LOG SECTION
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly Travel Logs",
                    style = Typography.titleMedium.copy(color = Color.White)
                )
            }
        }

        if (travelLogs.isEmpty()) {
            item {
                Text(
                    text = "No travels logged. Hit FAB in Activity or Petrol tabs to add logs! 🚶",
                    style = Typography.bodyMedium.copy(color = TextMuted),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(travelLogs) { log ->
                val travelDate = SimpleDateFormat("dd MMM YYYY", Locale.US).format(Date(log.timestamp))
                val modeEmoji = when (log.mode.lowercase()) {
                    "bike" -> "🏍️"
                    "car" -> "🚗"
                    "walk" -> "🚶"
                    "bus" -> "🚌"
                    else -> "✈️"
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = modeEmoji, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (log.fromLocation.isNotEmpty()) "${log.fromLocation} → ${log.toLocation}" else "Daily Commute",
                                    style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(text = travelDate, style = Typography.bodyMedium.copy(color = TextMuted))
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${log.km.toInt()} km",
                                style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = { viewModel.removeTravelLog(log.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Log",
                                    tint = AlertRedPulsing.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }

    // DIALOGS
    if (showAddDialog) {
        AddVehicleDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, model, plate, mileage, odo, fuel, serviceMs, fuelCap ->
                viewModel.addVehicle(name, model, plate, mileage, odo, serviceMs, fuel, fuelCap)
                showAddDialog = false
            }
        )
    }

    if (showEditDialog && selectedVehicle != null) {
        EditVehicleDialog(
            vehicle = selectedVehicle,
            onDismiss = { showEditDialog = false },
            onUpdate = { name, model, plate, mileage, odo, fuel, serviceMs, fuelCap, isPrimary ->
                viewModel.updateVehicleSpecs(selectedVehicle.id, name, model, plate, mileage, odo, serviceMs, fuel, fuelCap, isPrimary)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun AddVehicleDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Double, Double, Double, Long, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var mileageStr by remember { mutableStateOf("45.0") }
    var odometerStr by remember { mutableStateOf("10000") }
    var fuelPercent by remember { mutableStateOf(75f) } // 0 to 100 slider
    var fuelCapacityStr by remember { mutableStateOf("6.5") }
    var serviceDaysStr by remember { mutableStateOf("60") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ADD VEHICLE PROFILE",
                    style = Typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Vehicle Name (e.g. TVS Raider 125)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model Spec (e.g. Raider)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text("Registration Plate") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mileageStr,
                    onValueChange = { mileageStr = it },
                    label = { Text("Average Mileage (km/l)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = odometerStr,
                    onValueChange = { odometerStr = it },
                    label = { Text("Current Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fuelCapacityStr,
                    onValueChange = { fuelCapacityStr = it },
                    label = { Text("Fuel Tank Capacity (Litres)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = serviceDaysStr,
                    onValueChange = { serviceDaysStr = it },
                    label = { Text("Next Service in (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text(text = "Current Fuel Level: ${fuelPercent.toInt()}%", style = Typography.bodyMedium, color = Color.White)
                    Slider(
                        value = fuelPercent,
                        onValueChange = { fuelPercent = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val mileage = mileageStr.toDoubleOrNull() ?: 45.0
                        val odo = odometerStr.toDoubleOrNull() ?: 10000.0
                        val fuel = (fuelPercent / 100.0).coerceIn(0.0, 1.0)
                        val fuelCap = fuelCapacityStr.toDoubleOrNull() ?: 6.5
                        val days = serviceDaysStr.toLongOrNull() ?: 60L
                        val nextServiceMs = System.currentTimeMillis() + (days * 24 * 60 * 60 * 1000L)
                        
                        if (name.isNotEmpty()) {
                            onAdd(name, model, plate, mileage, odo, fuel, nextServiceMs, fuelCap)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CREATE PROFILE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EditVehicleDialog(
    vehicle: VehicleEntity,
    onDismiss: () -> Unit,
    onUpdate: (String, String, String, Double, Double, Double, Long, Double, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(vehicle.name) }
    var model by remember { mutableStateOf(vehicle.model) }
    var plate by remember { mutableStateOf(vehicle.plate) }
    var mileageStr by remember { mutableStateOf(vehicle.mileage.toString()) }
    var odometerStr by remember { mutableStateOf(vehicle.odometer.toInt().toString()) }
    var fuelPercent by remember { mutableStateOf((vehicle.fuelLevel * 100).toFloat()) }
    var fuelCapacityStr by remember { mutableStateOf(vehicle.fuelCapacity.toString()) }
    
    val initialDaysLeft = ((vehicle.nextServiceDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)).coerceAtLeast(1)
    var serviceDaysStr by remember { mutableStateOf(initialDaysLeft.toString()) }
    var isPrimary by remember { mutableStateOf(vehicle.isPrimary) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "EDIT VEHICLE SPEC",
                    style = Typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Vehicle Name") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model Spec") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text("Registration Plate") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mileageStr,
                    onValueChange = { mileageStr = it },
                    label = { Text("Average Mileage (km/l)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = odometerStr,
                    onValueChange = { odometerStr = it },
                    label = { Text("Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fuelCapacityStr,
                    onValueChange = { fuelCapacityStr = it },
                    label = { Text("Fuel Tank Capacity (Litres)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = serviceDaysStr,
                    onValueChange = { serviceDaysStr = it },
                    label = { Text("Next Service in (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text(text = "Fuel Level: ${fuelPercent.toInt()}%", style = Typography.bodyMedium, color = Color.White)
                    Slider(
                        value = fuelPercent,
                        onValueChange = { fuelPercent = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it },
                        colors = CheckboxDefaults.colors(checkedColor = ElectricCyan)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mark as Primary Vehicle", color = Color.White)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val mileage = mileageStr.toDoubleOrNull() ?: vehicle.mileage
                        val odo = odometerStr.toDoubleOrNull() ?: vehicle.odometer
                        val fuel = (fuelPercent / 100.0).coerceIn(0.0, 1.0)
                        val fuelCap = fuelCapacityStr.toDoubleOrNull() ?: vehicle.fuelCapacity
                        val days = serviceDaysStr.toLongOrNull() ?: 60L
                        val nextServiceMs = System.currentTimeMillis() + (days * 24 * 60 * 60 * 1000L)
                        
                        if (name.isNotEmpty()) {
                            onUpdate(name, model, plate, mileage, odo, fuel, nextServiceMs, fuelCap, isPrimary)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SAVE CHANGES", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3: DAILY TASKS
// -------------------------------------------------------------
@Composable
fun TasksTab(viewModel: AppViewModel) {
    val checklistItems by viewModel.checklistItems.collectAsState()
    val checklistLogs by viewModel.todayChecklistLogs.collectAsState()
    val reminders by viewModel.allReminders.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val medLogs by viewModel.todayMedicineLogs.collectAsState()

    val aiParsedTask by viewModel.aiParsedTask.collectAsState()
    val isAiTaskCompiling by viewModel.isAiTaskCompiling.collectAsState()
    val aiTaskError by viewModel.aiTaskError.collectAsState()

    val context = LocalContext.current
    var aiPromptText by remember { mutableStateOf("") }
    val speechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull() ?: ""
            if (spokenText.isNotBlank()) {
                aiPromptText = spokenText
            }
        }
    }
    val pendingRemindersList = reminders.filter { !it.completed }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // AI Copilot Task & Alert Compiler Card
        item {
            GlassCard(
                borderColor = SoftPurple.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth().testTag("ai_task_compiler_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(SoftPurple.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Compiler",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "AI CO-PILOT TASK COMPILER",
                            style = Typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
                            color = ElectricCyan
                        )
                        Text(
                            text = "Type parameters to generate Checklist, Medicine or Reminders instantly with AI.",
                            style = Typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = aiPromptText,
                        onValueChange = { aiPromptText = it },
                        placeholder = { 
                            Text(
                                "e.g., Remind me to call insurance today costing 500", 
                                style = Typography.bodySmall, 
                                color = TextMuted 
                            ) 
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_task_prompt_input"),
                        singleLine = true,
                        trailingIcon = {
                            if (aiPromptText.isNotEmpty()) {
                                IconButton(onClick = { aiPromptText = "" }) {
                                    Icon(Icons.Default.Clear, "Clear", tint = TextMuted)
                                }
                            } else {
                                IconButton(
                                    modifier = Modifier.testTag("ai_task_voice_button"),
                                    onClick = {
                                        try {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak task parameters...")
                                            }
                                            speechIntentLauncher.launch(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Voice input not supported", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Mic, "Speak Task", tint = SoftPurple)
                                }
                            }
                        }
                    )

                    IconButton(
                        onClick = {
                            if (aiPromptText.isNotBlank() && !isAiTaskCompiling) {
                                viewModel.compileTaskWithAi(aiPromptText)
                                aiPromptText = ""
                            }
                        },
                        modifier = Modifier
                            .background(if (aiPromptText.isNotBlank()) ElectricCyan else GlassBg, CircleShape)
                            .border(1.dp, GlassBorder, CircleShape)
                            .size(48.dp)
                            .testTag("ai_task_compile_button"),
                        enabled = aiPromptText.isNotBlank() && !isAiTaskCompiling
                    ) {
                        if (isAiTaskCompiling) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Compile",
                                tint = if (aiPromptText.isNotBlank()) Color.Black else TextMuted
                            )
                        }
                    }
                }

                if (aiTaskError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = aiTaskError ?: "",
                        style = Typography.bodySmall.copy(color = AlertRedPulsing, fontWeight = FontWeight.Bold)
                    )
                }

                if (isAiTaskCompiling) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text("Drafting cognitive rule via Gemini API...", style = Typography.bodySmall.copy(color = TextMuted))
                    }
                }

                // AI Parsed Task Review and Confirmation Block
                aiParsedTask?.let { task ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("ai_parsed_result_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Header badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(SoftPurple.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = task.type.uppercase(),
                                        style = Typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = ElectricCyan)
                                    )
                                }
                                Text(
                                    text = "Ready to Register",
                                    style = Typography.labelSmall.copy(color = SafeGreen, fontWeight = FontWeight.Bold)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Fields based on resolved type
                            when (task.type) {
                                "checklist" -> {
                                    Text(
                                        text = "Item Label: ${task.label}",
                                        style = Typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Repeat frequency: ${task.repeatType}",
                                        style = Typography.bodySmall.copy(color = TextMuted)
                                    )
                                }
                                "medicine" -> {
                                    Text(
                                        text = "Med Name: ${task.medName}",
                                        style = Typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Instructions: Take ${task.medDose} every ${task.medTiming}",
                                        style = Typography.bodySmall.copy(color = TextMuted)
                                    )
                                }
                                "reminder" -> {
                                    Text(
                                        text = "Reminder: ${task.reminderTitle}",
                                        style = Typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Category: ${task.reminderCategory.uppercase()}",
                                            style = Typography.bodySmall.copy(color = TextMuted)
                                        )
                                        if (task.reminderAmount > 0) {
                                            Text(
                                                text = "Charges: ₹${task.reminderAmount.toInt()}",
                                                style = Typography.bodySmall.copy(color = AmberOrange, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Scheduled delay: ${task.reminderDelayHours} hours from now",
                                        style = Typography.bodySmall.copy(color = TextMuted)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { viewModel.cancelParsedTask() }) {
                                    Text("DISCARD", style = Typography.bodySmall.copy(color = AlertRedPulsing))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.confirmAndAddParsedTask(task) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeGreen, contentColor = Color.Black),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("CONFIRM ACTION", style = Typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }
        }

        // MORNING CHECKLIST HEADER
        item {
            Text(
                text = "Morning Pack Checklist",
                style = Typography.titleLarge.copy(color = Color.White),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (checklistItems.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Pack list is empty. Add Wallet, Keys, Chargers, Glasses right now using the floating button! 🎒",
                        style = Typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(checklistItems) { item ->
                val logEntry = checklistLogs.firstOrNull { it.itemId == item.id }
                val isChecked = logEntry?.status == "taken"
                val isSkipped = logEntry?.status == "skipped"

                GlassCard(
                    borderColor = if (isChecked) SafeGreen.copy(alpha = 0.4f) else if (isSkipped) AmberOrange.copy(alpha = 0.4f) else GlassBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.toggleChecklistItemToday(item.id, !isChecked) }) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                    contentDescription = "Check",
                                    tint = if (isChecked) SafeGreen else ElectricCyan
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.label,
                                style = Typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChecked) TextMuted else Color.White
                                )
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isChecked && !isSkipped) {
                                TextButton(onClick = { viewModel.toggleChecklistItemToday(item.id, false) }) {
                                    Text(text = "SKIP", color = AmberOrange, style = Typography.labelMedium)
                                }
                            } else if (isSkipped) {
                                Text(
                                    text = "SKIPPED",
                                    style = Typography.labelMedium.copy(color = AmberOrange, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            } else {
                                Text(
                                    text = "PACKED",
                                    style = Typography.labelMedium.copy(color = SafeGreen, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }

                            IconButton(onClick = { viewModel.removeChecklistItem(item.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete checklist item",
                                    tint = AlertRedPulsing.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // FORGET PATTERN NUDGE CARD
        val itemsSkippedThisWeek = 4 // simulated based on user instruction
        item {
            GlassCard(
                borderColor = AlertRedPulsing.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(AlertRedPulsing.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.PriorityHigh, contentDescription = "Alert", tint = AlertRedPulsing)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Forgetfulness Analytics",
                            style = Typography.titleMedium.copy(color = AlertRedPulsing, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "You forgot 'Water Bottle (1L)' $itemsSkippedThisWeek times this week! Placing it next to vehicles keys helps. 🚰",
                            style = Typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // MEDICINES TRACKER SUBSECTION
        item {
            Text(
                text = "Medicine Cabinets logs",
                style = Typography.titleMedium.copy(color = Color.White)
            )
        }

        if (medicines.isEmpty()) {
            item {
                Text(
                    text = "No medicines registered today.",
                    style = Typography.bodyMedium.copy(color = TextMuted)
                )
            }
        } else {
            items(medicines) { med ->
                val isMedLog = medLogs.firstOrNull { it.medicineId == med.id }
                val isTaken = isMedLog?.status == "taken"

                GlassCard(
                    borderColor = if (isTaken) SafeGreen.copy(alpha = 0.4f) else GlassBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.toggleMedicineToday(med.id, !isTaken) }) {
                                Icon(
                                    imageVector = if (isTaken) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Taken",
                                    tint = if (isTaken) SafeGreen else ElectricCyan
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = med.name,
                                    style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                                )
                                Text(
                                    text = "Dose: ${med.dose} | Scheduled: ${med.timing}",
                                    style = Typography.bodyMedium.copy(color = TextMuted)
                                )
                            }
                        }

                        IconButton(onClick = { viewModel.removeMedicine(med.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Med",
                                tint = AlertRedPulsing.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // BILLS AND APPOINTMENTS SUBSECTION
        item {
            Text(
                text = "Upcoming Reminders",
                style = Typography.titleMedium.copy(color = Color.White)
            )
        }

        if (pendingRemindersList.isEmpty()) {
            item {
                Text(
                    text = "No reminders registered today.",
                    style = Typography.bodyMedium.copy(color = TextMuted)
                )
            }
        } else {
            items(pendingRemindersList) { reminder ->
                val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(reminder.datetime))
                GlassCard(
                    borderColor = if (reminder.category == "bill") AmberOrange.copy(alpha = 0.5f) else SoftPurple.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = reminder.title,
                                style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Category: ${reminder.category.uppercase()} | Due: $dateStr",
                                style = Typography.bodyMedium.copy(color = TextMuted)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (reminder.amount > 0) {
                                Text(
                                    text = "₹${reminder.amount.toInt()}",
                                    style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = AmberOrange),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            IconButton(onClick = { viewModel.completeReminder(reminder.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Complete",
                                    tint = SafeGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

// -------------------------------------------------------------
// TAB 4: PRODUCT EXPIRY TRACKER
// -------------------------------------------------------------
@Composable
fun ProductsTab(viewModel: AppViewModel) {
    val products by viewModel.products.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }

    val categories = listOf("All", "Medicine", "Food", "Skincare", "Documents", "Subscriptions", "Other")

    val filteredProducts = remember(products, selectedCategory) {
        if (selectedCategory == "All") products else products.filter { it.category == selectedCategory }
    }

    val expiredProducts = filteredProducts.filter { it.expiryDate <= System.currentTimeMillis() }
    val freshProducts = filteredProducts.filter { it.expiryDate > System.currentTimeMillis() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // FILTER CATEGORIES AT TOP
        item {
            ScrollableTabRow(
                selectedTabIndex = categories.indexOf(selectedCategory),
                containerColor = Color.Transparent,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    if (tabPositions.isNotEmpty()) {
                        val currentTab = tabPositions[categories.indexOf(selectedCategory)]
                        Box(
                            modifier = Modifier
                                .tabIndicatorOffset(currentTab)
                                .height(3.dp)
                                .background(SafeGreen, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        )
                    }
                }
            ) {
                categories.forEachIndexed { index, cat ->
                    Tab(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        text = {
                            Text(
                                text = cat,
                                style = Typography.titleMedium.copy(
                                    fontSize = 13.sp,
                                    color = if (selectedCategory == cat) SafeGreen else TextMuted
                                )
                            )
                        }
                    )
                }
            }
        }

        // FRESH STUFF
        if (freshProducts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No non-expired active products found in category.",
                        style = Typography.bodyMedium.copy(color = TextMuted)
                    )
                }
            }
        } else {
            items(freshProducts) { product ->
                val daysRemaining = (product.expiryDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)

                val urgencyColor = when {
                    daysRemaining <= 7 -> AlertRedPulsing
                    daysRemaining <= 30 -> AmberOrange
                    else -> SafeGreen
                }

                val brushGlow = if (daysRemaining <= 7) {
                    var pulsatedOn by remember { mutableStateOf(true) }
                    val borderAlpha by animateFloatAsState(
                        targetValue = if (pulsatedOn) 0.8f else 0.2f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ), label = "alpha"
                    )
                    urgencyColor.copy(alpha = borderAlpha)
                } else urgencyColor.copy(alpha = 0.3f)

                val categoryIcon = when (product.category.lowercase()) {
                    "medicine" -> Icons.Default.MedicalServices
                    "food" -> Icons.Default.Restaurant
                    "skincare" -> Icons.Default.Face
                    "documents" -> Icons.Default.Description
                    "subscriptions" -> Icons.Default.CardMembership
                    else -> Icons.Default.LocalMall
                }

                GlassCard(
                    borderColor = brushGlow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(urgencyColor.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = product.category,
                                    tint = urgencyColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                val formattedExp = SimpleDateFormat("dd MMM YYYY", Locale.US).format(Date(product.expiryDate))
                                Text(
                                    text = "Expires: $formattedExp | Notes: ${product.notes.ifEmpty { "None" }}",
                                    style = Typography.bodyMedium.copy(color = TextMuted),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Box(
                                modifier = Modifier
                                    .background(urgencyColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                    .border(1.dp, urgencyColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$daysRemaining days left",
                                    style = Typography.labelMedium.copy(
                                        color = urgencyColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            IconButton(
                                onClick = { viewModel.removeProduct(product.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = AlertRedPulsing.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // EXPIRED ARCHIVE SECTION
        if (expiredProducts.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Expired Items Cabinet (Archive)",
                    style = Typography.titleMedium.copy(color = TextMuted)
                )
            }

            items(expiredProducts) { product ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
                        .border(1.dp, GrayExpired.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Expired",
                            tint = GrayExpired,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = product.name,
                                style = Typography.titleMedium.copy(
                                    textDecoration = TextDecoration.LineThrough,
                                    color = GrayExpired
                                )
                            )
                            val expDate = SimpleDateFormat("dd MMM YYYY", Locale.US).format(Date(product.expiryDate))
                            Text(text = "Expired on $expDate", style = Typography.bodyMedium.copy(color = GrayExpired))
                        }
                    }

                    IconButton(onClick = { viewModel.removeProduct(product.id) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = GrayExpired,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

// -------------------------------------------------------------
// TAB 5: ACTIVITY TRACKER
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityTab(viewModel: AppViewModel) {
    val user by viewModel.userState.collectAsState()
    val todayStepsLog by viewModel.todaySteps.collectAsState()
    val travelLogs by viewModel.travelLogs.collectAsState()
    val checklistItems by viewModel.checklistItems.collectAsState()
    val checklistLogs by viewModel.todayChecklistLogs.collectAsState()

    val currentSteps = todayStepsLog?.steps ?: 6240
    val targetSteps = user?.stepGoal ?: 10000
    val stepsPct = (currentSteps.toFloat() / targetSteps.toFloat()).coerceIn(0f, 1f)

    val activityScore = remember(currentSteps, targetSteps, checklistLogs, checklistItems, travelLogs) {
        val stepScore = (stepsPct * 50f).coerceAtMost(50f)
        val checklistsTotal = checklistItems.size
        val checklistsCompleted = checklistLogs.filter { it.status == "taken" }.size
        val tasksScore = if (checklistsTotal > 0) (checklistsCompleted.toFloat() / checklistsTotal * 30f) else 30f
        val mileageLoggedScore = if (travelLogs.isNotEmpty()) 20f else 0f
        (stepScore + tasksScore + mileageLoggedScore).toInt()
    }

    val todayTravelKm = remember(travelLogs) {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        travelLogs
            .filter { it.timestamp >= todayStart }
            .sumOf { it.km }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // HERO CIRCULAR ANIMATED PROGRESS RING
        item {
            GlassCard(
                borderColor = ElectricCyan.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "STEP METRIC ENGINE",
                    style = Typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(180.dp)) {
                        // Drawing glowing shadows
                        drawArc(
                            color = Color.White.copy(alpha = 0.05f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ElectricCyan,
                            startAngle = -90f,
                            sweepAngle = stepsPct * 360f,
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DirectionsRun,
                            contentDescription = "Steps",
                            tint = ElectricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "$currentSteps",
                            style = Typography.displayLarge.copy(fontSize = 38.sp),
                            color = Color.White
                        )
                        Text(
                            text = "GOAL: $targetSteps (${(stepsPct * 100).toInt()}% completed)",
                            style = Typography.labelMedium.copy(color = TextMuted)
                        )
                    }
                }

                // Stats Row: Calories, Active Mins, Distance
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🔥 CALORIES", style = Typography.labelMedium.copy(color = TextMuted))
                        Text(
                            text = "${"%.0f".format(todayStepsLog?.calories ?: (currentSteps * 0.04))} kcal",
                            style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "⏱ ACTIVE TIME", style = Typography.labelMedium.copy(color = TextMuted))
                        Text(
                            text = "${todayStepsLog?.activeMin ?: ((currentSteps / 100) + 15)} mins",
                            style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "📏 DISTANCE", style = Typography.labelMedium.copy(color = TextMuted))
                        Text(
                            text = "${"%.2f".format(currentSteps * 0.0008)} km",
                            style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }
                }
            }
        }

        item {
            val ratingColor = when {
                activityScore < 40 -> AlertRedPulsing
                activityScore < 70 -> AmberOrange
                else -> SafeGreen
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "INTELLIGENT ACTIVITY SCORE",
                            style = Typography.labelMedium.copy(color = ratingColor, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                activityScore < 40 -> "Critical inertia detected. Take a brisk evening walk! 🚶"
                                activityScore < 70 -> "System steady. You are nearing optimal standards! 👍"
                                else -> "Optimal performance index! Cockpit records absolute synchronization. 🏆"
                            },
                            style = Typography.bodyMedium,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .border(2.dp, ratingColor, CircleShape)
                            .background(ratingColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$activityScore",
                            style = Typography.titleLarge.copy(fontSize = 22.sp, color = ratingColor)
                        )
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TODAY'S ACCUMULATED TRAVEL",
                            style = Typography.labelMedium.copy(color = SoftPurple, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (todayTravelKm > 0) "Commuted ${todayTravelKm.toInt()} km today" else "No travels logged today.",
                            style = Typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(SoftPurple.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = "Travel", tint = SoftPurple)
                    }
                }
            }
        }

        // STATS BAR CHART (WEEKLY ACTIONS)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "WEEKLY HISTORICAL COMPLIANCE",
                    style = Typography.labelMedium.copy(color = SafeGreen, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(16.dp))

                val weeklyStepsLogs = viewModel.stepsLogs.collectAsState().value
                
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val days = listOf("M", "T", "W", "T", "F", "S", "S")
                    val barWidth = 14.dp.toPx()
                    val totalBars = days.size
                    val spacingX = (size.width - (barWidth * totalBars)) / (totalBars + 1)
                    
                    // Goal line scale
                    val maxS = 12000f
                    val goalYPercent = 1f - (targetSteps / maxS)
                    val goalY = goalYPercent * size.height

                    // Draw goal guideline
                    drawLine(
                        color = AmberOrange.copy(alpha = 0.5f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Draw pillars for each weekday
                    // To represent Monday-Sunday from latest logs
                    for (i in 0 until totalBars) {
                        val stepsCountForDay = if (i < weeklyStepsLogs.size) weeklyStepsLogs[i].steps else 0
                        val barHeightRatio = (stepsCountForDay / maxS).coerceIn(0f, 1f)
                        val barHeight = size.height * barHeightRatio
                        
                        val startX = spacingX + i * (barWidth + spacingX)
                        val startY = size.height - barHeight

                        drawRoundRect(
                            color = if (stepsCountForDay >= targetSteps) ElectricCyan else Color.White.copy(alpha = 0.15f),
                            topLeft = Offset(startX, startY),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach {
                        Text(
                            text = it,
                            style = Typography.labelMedium.copy(fontSize = 8.sp, color = TextMuted)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

// -------------------------------------------------------------
// PROFILE ONBOARDING COMPONENT
// -------------------------------------------------------------
@Composable
fun OnboardingScreen(
    onComplete: (String, Double, Int, String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf("Vijay") }
    var weightStr by remember { mutableStateOf("72.5") }
    var stepGoalStr by remember { mutableStateOf("10000") }
    var salaryStr by remember { mutableStateOf("50000") }
    var vehicleName by remember { mutableStateOf("TVS Raider 125") }
    var vehicleModel by remember { mutableStateOf("Raider 125") }
    var vehiclePlate by remember { mutableStateOf("TN 07 BQ 7227") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavyBlack)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Welcome to COCKPIT",
            style = Typography.displayLarge.copy(fontSize = 28.sp),
            color = Color.White
        )
        Text(
            text = "UNFORGETTABLE — Initialize Intelligence Systems",
            style = Typography.bodyMedium,
            color = ElectricCyan,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        GlassCard(
            borderColor = ElectricCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "BASIC INTEGRATION SCHEMAS",
                style = Typography.labelMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Text Inputs
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Profile Identifier Name") },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = ElectricCyan,
                    focusedLabelColor = ElectricCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboard_name")
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = weightStr,
                onValueChange = { weightStr = it },
                label = { Text("Physical Weight (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = ElectricCyan,
                    focusedLabelColor = ElectricCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = stepGoalStr,
                onValueChange = { stepGoalStr = it },
                label = { Text("Daily Steps Baseline Target") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = ElectricCyan,
                    focusedLabelColor = ElectricCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = salaryStr,
                onValueChange = { salaryStr = it },
                label = { Text("Monthly Salary (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = ElectricCyan,
                    focusedLabelColor = ElectricCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "VEHICLE TELEMETRY SCHEMAS",
                style = Typography.labelMedium.copy(color = AmberOrange, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = vehicleName,
                onValueChange = { vehicleName = it },
                label = { Text("Primary Vehicle Identifier") },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = AmberOrange,
                    focusedLabelColor = AmberOrange
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = vehicleModel,
                onValueChange = { vehicleModel = it },
                label = { Text("Engine / Chassis Model") },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = AmberOrange,
                    focusedLabelColor = AmberOrange
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = vehiclePlate,
                onValueChange = { vehiclePlate = it },
                label = { Text("Number Registration Plate") },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = GlassBorder,
                    focusedBorderColor = AmberOrange,
                    focusedLabelColor = AmberOrange
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val weightVal = weightStr.toDoubleOrNull() ?: 70.0
                    val goalVal = stepGoalStr.toIntOrNull() ?: 10000
                    val salaryVal = salaryStr.toDoubleOrNull() ?: 50000.0
                    onComplete(name, weightVal, goalVal, vehicleName, vehicleModel, vehiclePlate, salaryVal)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboard_complete_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "INITIALIZE COCKPIT", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SETTINGS DIALOG
// -------------------------------------------------------------
@Composable
fun SettingsDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onSave: (String, Double, Int, String, String, String, Double) -> Unit,
    onClear: () -> Unit
) {
    var name by remember { mutableStateOf(user.name) }
    var weight by remember { mutableStateOf(user.weight.toString()) }
    var stepGoal by remember { mutableStateOf(user.stepGoal.toString()) }
    var vehicle by remember { mutableStateOf(user.vehicleName) }
    var model by remember { mutableStateOf(user.vehicleModel) }
    var plate by remember { mutableStateOf(user.vehiclePlate) }
    var salary by remember { mutableStateOf(user.monthlySalary.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "SYSTEM SETTINGS PANEL",
                    style = Typography.titleLarge,
                    color = Color.White
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )

                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )

                OutlinedTextField(
                    value = stepGoal,
                    onValueChange = { stepGoal = it },
                    label = { Text("Daily step Ziel") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )

                OutlinedTextField(
                    value = salary,
                    onValueChange = { salary = it },
                    label = { Text("Monthly Salary (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan)
                )

                OutlinedTextField(
                    value = vehicle,
                    onValueChange = { vehicle = it },
                    label = { Text("Vehicle Spec") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberOrange)
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Vehicle model") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberOrange)
                )

                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text("Vehicle Registration Plate") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberOrange)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val w = weight.toDoubleOrNull() ?: user.weight
                        val g = stepGoal.toIntOrNull() ?: user.stepGoal
                        val s = salary.toDoubleOrNull() ?: user.monthlySalary
                        onSave(name, w, g, vehicle, model, plate, s)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "SAVE CALIBRATION", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onClear,
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRedPulsing.copy(alpha = 0.3f), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "CLEAR ALL REGISTERED DATA", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = "CLOSE", color = TextMuted)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// NOTIFICATIONS OVERLAY PANEL
// -------------------------------------------------------------
@Composable
fun NotificationsOverlay(
    notifications: List<NotificationEntity>,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SYSTEM INTELLIGENCE ALERTS",
                        style = Typography.titleMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = onClearAll) {
                        Text(text = "CLEAR ALL", color = AlertRedPulsing, style = Typography.labelMedium)
                    }
                }

                if (notifications.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No alerts. All cockpit indicators are safe and clear! 🟢",
                            style = Typography.bodyMedium.copy(color = TextMuted),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .heightIn(max = 280.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications) { notif ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = notif.message,
                                    style = Typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDelete(notif.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "RETURN TO COCKPIT", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LOG PETROL FORM DIALOG
// -------------------------------------------------------------
@Composable
fun LogPetrolDialog(
    onDismiss: () -> Unit,
    onSave: (Long, Double, Double, Double) -> Unit
) {
    var litresStr by remember { mutableStateOf("6.8") }
    var costStr by remember { mutableStateOf("680.0") }
    var odometerStr by remember { mutableStateOf("11120.0") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, AmberOrange),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LOG PETROL REFILL",
                    style = Typography.titleMedium.copy(color = AmberOrange, fontWeight = FontWeight.Bold)
                )

                OutlinedTextField(
                    value = litresStr,
                    onValueChange = { litresStr = it },
                    label = { Text("Volume filled (Litres)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberOrange)
                )

                OutlinedTextField(
                    value = costStr,
                    onValueChange = { costStr = it },
                    label = { Text("Total price / Cost (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberOrange)
                )

                OutlinedTextField(
                    value = odometerStr,
                    onValueChange = { odometerStr = it },
                    label = { Text("Current Odometer (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AmberOrange)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val volume = litresStr.toDoubleOrNull() ?: 6.5
                        val cost = costStr.toDoubleOrNull() ?: 650.0
                        val odo = odometerStr.toDoubleOrNull() ?: 11000.0
                        onSave(System.currentTimeMillis(), volume, cost, odo)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberOrange, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "LOG TRANSACTION", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = "CANCEL", color = TextMuted)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ADD CHEKCLISTS / REMINDERS / MEDICINE SHEET
// -------------------------------------------------------------
@Composable
fun AddTaskReminderDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String, Double, Boolean, String, String) -> Unit
) {
    var title by remember { mutableStateOf("My Task Alert") }
    var tabIndexSelected by remember { mutableStateOf(0) } // 0 -> Checklist item, 1 -> Bill Reminder, 2 -> Medicine Log

    var repeatType by remember { mutableStateOf("Daily") }
    var categorySelection by remember { mutableStateOf("bill") } // bill, appointment, personal
    var amountStr by remember { mutableStateOf("0.0") }
    var doseStr by remember { mutableStateOf("1 tablet") }
    var timingSelection by remember { mutableStateOf("Morning") } // Morning, Afternoon, Night

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, SoftPurple),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "REGISTER TASK/ALERT RULES",
                    style = Typography.titleMedium.copy(color = SoftPurple, fontWeight = FontWeight.Bold)
                )

                // Sub tabs selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val titles = listOf("Checklist", "Reminder", "Medicine")
                    titles.forEachIndexed { i, labelStr ->
                        Button(
                            onClick = { tabIndexSelected = i },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tabIndexSelected == i) SoftPurple else Color.White.copy(alpha = 0.05f),
                                contentColor = if (tabIndexSelected == i) Color.Black else Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = labelStr, style = Typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Descriptive Title") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SoftPurple),
                    modifier = Modifier.fillMaxWidth()
                )

                if (tabIndexSelected == 0) {
                    // Checklists Repeats
                    Text(text = "Repeats Rule Frequency", style = Typography.labelMedium.copy(color = TextMuted))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Daily", "Weekdays", "Custom").forEach { item ->
                            Button(
                                onClick = { repeatType = item },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (repeatType == item) SoftPurple else Color.White.copy(alpha = 0.05f),
                                    contentColor = if (repeatType == item) Color.Black else Color.White
                                )
                            ) {
                                Text(text = item, style = Typography.labelMedium)
                            }
                        }
                    }
                } else if (tabIndexSelected == 1) {
                    // Bill categories
                    Text(text = "System Category type", style = Typography.labelMedium.copy(color = TextMuted))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("bill", "appointment", "personal").forEach { item ->
                            Button(
                                onClick = { categorySelection = item },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (categorySelection == item) SoftPurple else Color.White.copy(alpha = 0.05f),
                                    contentColor = if (categorySelection == item) Color.Black else Color.White
                                )
                            ) {
                                Text(text = item.uppercase(), style = Typography.labelMedium)
                            }
                        }
                    }

                    if (categorySelection == "bill") {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Pending charges / Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SoftPurple),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    // Medicine properties
                    OutlinedTextField(
                        value = doseStr,
                        onValueChange = { doseStr = it },
                        label = { Text("Dosage instructions") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SoftPurple),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text =TimingSelectionLabel(), style = Typography.labelMedium.copy(color = TextMuted))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Morning", "Afternoon", "Night").forEach { timing ->
                            Button(
                                onClick = { timingSelection = timing },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timingSelection == timing) SoftPurple else Color.White.copy(alpha = 0.05f),
                                    contentColor = if (timingSelection == timing) Color.Black else Color.White
                                )
                            ) {
                                Text(text = timing, style = Typography.labelMedium)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val amount = amountStr.toDoubleOrNull() ?: 0.0
                        onSave(
                            title,
                            System.currentTimeMillis() + (2 * 60 * 60 * 1000L), // simulated 2 hours inside future
                            repeatType,
                            categorySelection,
                            amount,
                            tabIndexSelected == 2,
                            doseStr,
                            timingSelection
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftPurple, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "REGISTER COGNITIVE LOG", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = "CANCEL", color = TextMuted)
                }
            }
        }
    }
}

@Composable
fun TimingSelectionLabel(): String {
    return "Scheduled Daily timing"
}

// -------------------------------------------------------------
// ADD PRODUCT FORM DIALOG
// -------------------------------------------------------------
@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Long, String) -> Unit
) {
    var name by remember { mutableStateOf("Paracetamol 500") }
    var selectedCategory by remember { mutableStateOf("Medicine") }
    var notes by remember { mutableStateOf("Put in bathroom drawer") }
    var expiryDaysStr by remember { mutableStateOf("30") }

    val categories = listOf("Medicine", "Food", "Skincare", "Documents", "Subscriptions", "Other")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, SafeGreen),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ADD EXPIRING CRITICALS",
                    style = Typography.titleMedium.copy(color = SafeGreen, fontWeight = FontWeight.Bold)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Label / Name") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SafeGreen),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "Choose category Group", style = Typography.labelMedium.copy(color = TextMuted))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                ) {
                    LazyHorizontalGrid(
                        rows = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(categories) { cat ->
                            Button(
                                onClick = { selectedCategory = cat },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selectedCategory == cat) SafeGreen else Color.White.copy(alpha = 0.05f),
                                    contentColor = if (selectedCategory == cat) Color.Black else Color.White
                                )
                            ) {
                                Text(text = cat, style = Typography.labelMedium)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = expiryDaysStr,
                    onValueChange = { expiryDaysStr = it },
                    label = { Text("Expires in how many days?") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SafeGreen),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Optional physical storage notes") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SafeGreen),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val offsetDays = expiryDaysStr.toLongOrNull() ?: 30L
                        val expiryTime = System.currentTimeMillis() + (offsetDays * 24L * 60L * 60L * 1000L)
                        onSave(name, selectedCategory, System.currentTimeMillis(), expiryTime, notes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeGreen, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "STORE AND TRACK", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = "CANCEL", color = TextMuted)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ACTIVITY STEP/TRAVEL MULTI CHOICE LOGGER DIALOG
// -------------------------------------------------------------
@Composable
fun ActivityLogSelectorDialog(
    onDismiss: () -> Unit,
    onStepsSelected: (Int) -> Unit,
    onTravelSelected: (Long, String, Double, String, String) -> Unit
) {
    var modeSelected by remember { mutableStateOf(0) } // 0 -> Steps, 1 -> Travel Log

    var stepsAmountStr by remember { mutableStateOf("1500") }
    var travelDistanceStr by remember { mutableStateOf("12.5") }
    var vehicleMode by remember { mutableStateOf("bike") } // bike, car, walk, bus
    var fromLoc by remember { mutableStateOf("Home") }
    var toLoc by remember { mutableStateOf("Office") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LOG PHYSICAL METRICS",
                    style = Typography.titleMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { modeSelected = 0 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (modeSelected == 0) ElectricCyan else Color.White.copy(alpha = 0.05f),
                            contentColor = if (modeSelected == 0) Color.Black else Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Log Step Pack", style = Typography.labelMedium)
                    }
                    Button(
                        onClick = { modeSelected = 1 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (modeSelected == 1) ElectricCyan else Color.White.copy(alpha = 0.05f),
                            contentColor = if (modeSelected == 1) Color.Black else Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Log Route travel", style = Typography.labelMedium)
                    }
                }

                if (modeSelected == 0) {
                    OutlinedTextField(
                        value = stepsAmountStr,
                        onValueChange = { stepsAmountStr = it },
                        label = { Text("Log step increments") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val addSteps = stepsAmountStr.toIntOrNull() ?: 1000
                            onStepsSelected(addSteps)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "LOG STEP COUNT", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedTextField(
                        value = travelDistanceStr,
                        onValueChange = { travelDistanceStr = it },
                        label = { Text("Distance logged (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Commuting system", style = Typography.labelMedium.copy(color = TextMuted))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("bike", "car", "walk", "bus").forEach { mode ->
                            Button(
                                onClick = { vehicleMode = mode },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (vehicleMode == mode) ElectricCyan else Color.White.copy(alpha = 0.05f),
                                    contentColor = if (vehicleMode == mode) Color.Black else Color.White
                                )
                            ) {
                                Text(text = mode.uppercase(), style = Typography.labelMedium)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fromLoc,
                        onValueChange = { fromLoc = it },
                        label = { Text("Origin location") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = toLoc,
                        onValueChange = { toLoc = it },
                        label = { Text("Destination target") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val dist = travelDistanceStr.toDoubleOrNull() ?: 1.0
                            onTravelSelected(System.currentTimeMillis(), vehicleMode, dist, fromLoc, toLoc)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "COMMIT LOGS", fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = "CANCEL", color = TextMuted)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// NO-TAP ACTION HOME COCKPIT SHORTCUT POPUP
// -------------------------------------------------------------
@Composable
fun QuickAddLogDialog(viewModel: AppViewModel, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardDark,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "QUICK ADD CONTROLS",
                    style = Typography.titleMedium.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                )

                Button(
                    onClick = {
                        viewModel.logDailySteps(1500)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "+ Log Steps (+1,500 steps)", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        viewModel.addChecklistItem("Identity Keycard", "Daily")
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftPurple, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "+ Add Pack: Keys card tracker", fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = onDismiss) {
                    Text(text = "CLOSE", color = TextMuted)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// AI HUB PORTAL
// -------------------------------------------------------------
@Composable
fun AiHubTab(viewModel: AppViewModel) {
    var selectedSubTab by remember { mutableStateOf(0) } // 0: Co-pilot Chat, 1: Trip Planner

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top subselector bar styled dynamically
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlassSurface, RoundedCornerShape(12.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val tabs = listOf("Co-pilot Chat", "Trip Planner")
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedSubTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) ElectricCyan.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { selectedSubTab = index }
                        .padding(vertical = 12.dp)
                        .testTag("ai_subtab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = Typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) ElectricCyan else TextMuted
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = selectedSubTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "SubPageContent"
        ) { subtab ->
            when (subtab) {
                0 -> AiChatScreen(viewModel = viewModel)
                1 -> AiTripScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AiChatScreen(viewModel: AppViewModel) {
    val messages by viewModel.aiChatMessages.collectAsState()
    val isLoading by viewModel.isChatLoading.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val context = LocalContext.current
    val speechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull() ?: ""
            if (spokenText.isNotBlank()) {
                inputText = spokenText
            }
        }
    }

    // Sticky scroll to bottom on arrivals
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = GlassBg),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No log records. Ask anything about your stats!",
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages) { msg ->
                            val isUser = msg.sender == "user"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isUser) ElectricCyan.copy(alpha = 0.15f) else CardDark
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isUser) ElectricCyan.copy(alpha = 0.4f) else GlassBorder
                                    ),
                                    shape = RoundedCornerShape(
                                        topStart = 12.dp,
                                        topEnd = 12.dp,
                                        bottomStart = if (isUser) 12.dp else 2.dp,
                                        bottomEnd = if (isUser) 2.dp else 12.dp
                                    ),
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = if (isUser) "YOU" else "UNFORGETTABLE CO-PILOT",
                                            style = Typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isUser) ElectricCyan else SoftPurple,
                                                fontSize = 9.sp,
                                                letterSpacing = 1.sp
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = msg.text,
                                            style = Typography.bodyMedium.copy(color = TextPrimary)
                                        )
                                    }
                                }
                            }
                        }
                        if (isLoading) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = CardDark),
                                        border = BorderStroke(1.dp, GlassBorder),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = ElectricCyan,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Analyzing active telemetry...",
                                                style = Typography.bodySmall.copy(color = TextMuted)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask about fuel levels, reminders, stats...", color = TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                trailingIcon = {
                    if (inputText.isNotEmpty()) {
                        IconButton(onClick = { inputText = "" }) {
                            Icon(Icons.Default.Clear, "Clear", tint = TextMuted)
                        }
                    } else {
                        IconButton(
                            modifier = Modifier.testTag("chat_voice_button"),
                            onClick = {
                                try {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak message...")
                                    }
                                    speechIntentLauncher.launch(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Voice input not supported", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Icon(Icons.Default.Mic, "Speak message", tint = SoftPurple)
                        }
                    }
                }
            )

            IconButton(
                onClick = {
                    if (inputText.isNotBlank() && !isLoading) {
                        viewModel.sendChatMessage(inputText)
                        inputText = ""
                    }
                },
                modifier = Modifier
                    .background(if (inputText.isNotBlank()) ElectricCyan else GlassBg, CircleShape)
                    .border(1.dp, GlassBorder, CircleShape)
                    .size(48.dp)
                    .testTag("chat_send_button"),
                enabled = inputText.isNotBlank() && !isLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = if (inputText.isNotBlank()) Color.Black else TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = { viewModel.clearChatHistory() },
                modifier = Modifier.testTag("clear_chat_button")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Session", tint = AlertRedPulsing, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset Copilot Context", style = Typography.bodySmall.copy(color = AlertRedPulsing, fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
fun AiTripScreen(viewModel: AppViewModel) {
    val tripPlans by viewModel.aiTripPlans.collectAsState()
    val isPlanning by viewModel.isTripPlanning.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()

    var showPlanningDialog by remember { mutableStateOf(false) }
    var selectedPlanForDetails by remember { mutableStateOf<AiTripPlanEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAVED ADVENTURES",
                style = Typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan,
                    letterSpacing = 1.sp
                )
            )

            Button(
                onClick = { showPlanningDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_plan_new_trip")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create trip plan", tint = Color.Black)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Map New Trip", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isPlanning) {
            Card(
                colors = CardDefaults.cardColors(containerColor = GlassBg),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Calculating fuel mileage & drafting route checkpoint plan...",
                        style = Typography.bodyMedium.copy(color = TextPrimary),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Synchronizing with your actual vehicle metrics...",
                        style = Typography.bodySmall.copy(color = TextMuted),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (tripPlans.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Terrain,
                        contentDescription = "Empty",
                        tint = TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No saved trips yet.\nTap 'Map New Trip' to use AI-assisted fuel estimations and checklists!",
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        style = Typography.bodyMedium
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tripPlans) { plan ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPlanForDetails = plan }
                            .testTag("trip_plan_card_${plan.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocalAirport,
                                        contentDescription = "Airport",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = plan.destination,
                                        style = Typography.titleMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.deleteTripPlan(plan.id) },
                                    modifier = Modifier.testTag("delete_trip_${plan.id}")
                                ) {
                                    Icon(Icons.Default.Delete, "Delete", tint = AlertRedPulsing.copy(alpha = 0.8f))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column {
                                    Text("Duration", style = Typography.labelSmall.copy(color = TextMuted))
                                    Text("${plan.durationDays} Days", style = Typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                                }

                                Column {
                                    Text("Budget Level", style = Typography.labelSmall.copy(color = TextMuted))
                                    Text(plan.budget, style = Typography.bodyMedium.copy(color = SoftPurple, fontWeight = FontWeight.Bold))
                                }

                                Column {
                                    Text("Vehicle Used", style = Typography.labelSmall.copy(color = TextMuted))
                                    Text(plan.selectedVehicleName.ifBlank { "Cruiser Rocket" }, style = Typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPlanningDialog) {
        TripPlanDialog(
            vehicles = vehicles,
            onDismiss = { showPlanningDialog = false },
            onPlan = { destination, days, budget, vehicleId ->
                viewModel.createTripPlan(destination, days, budget, vehicleId)
                showPlanningDialog = false
            }
        )
    }

    if (selectedPlanForDetails != null) {
        TripDetailsDialog(
            plan = selectedPlanForDetails!!,
            onDismiss = { selectedPlanForDetails = null }
        )
    }
}

@Composable
fun TripPlanDialog(
    vehicles: List<VehicleEntity>,
    onDismiss: () -> Unit,
    onPlan: (String, Int, String, Long) -> Unit
) {
    var destination by remember { mutableStateOf("") }
    var durationDays by remember { mutableStateOf(3) }
    var budgetLevel by remember { mutableStateOf("Medium") }
    var selectedVehicleId by remember { mutableStateOf(vehicles.firstOrNull { it.isPrimary }?.id ?: vehicles.firstOrNull()?.id ?: 0L) }
    var expandedVehicleDropdown by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val speechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull() ?: ""
            if (spokenText.isNotBlank()) {
                destination = spokenText
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = GlassBg),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "AI TOUR ROAD PLOTTER",
                    style = Typography.titleLarge.copy(
                        color = ElectricCyan,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                )

                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text("Destination City/Country", color = TextMuted) },
                    placeholder = { Text("e.g. Goa, India", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_destination_field"),
                    trailingIcon = {
                        if (destination.isNotEmpty()) {
                            IconButton(onClick = { destination = "" }) {
                                Icon(Icons.Default.Clear, "Clear", tint = TextMuted)
                            }
                        } else {
                            IconButton(
                                modifier = Modifier.testTag("trip_voice_button"),
                                onClick = {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak destination...")
                                        }
                                        speechIntentLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Voice input not supported", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Mic, "Speak destination", tint = SoftPurple)
                            }
                        }
                    }
                )

                Column {
                    Text("Duration (Days)", style = Typography.labelSmall.copy(color = TextMuted))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (durationDays > 1) durationDays-- },
                            modifier = Modifier
                                .background(GlassSurface, CircleShape)
                                .border(1.dp, GlassBorder, CircleShape)
                                .size(44.dp)
                        ) {
                            Text("-", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }

                        Text(
                            text = "$durationDays Days",
                            style = Typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                        )

                        IconButton(
                            onClick = { if (durationDays < 15) durationDays++ },
                            modifier = Modifier
                                .background(GlassSurface, CircleShape)
                                .border(1.dp, GlassBorder, CircleShape)
                                .size(44.dp)
                        ) {
                            Text("+", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    }
                }

                Column {
                    Text("Budget Tier", style = Typography.labelSmall.copy(color = TextMuted))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassSurface, RoundedCornerShape(8.dp))
                            .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("Low", "Medium", "High").forEach { level ->
                            val isChosen = budgetLevel == level
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isChosen) SoftPurple.copy(alpha = 0.3f) else Color.Transparent)
                                    .clickable { budgetLevel = level }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = level,
                                    color = if (isChosen) ElectricCyan else TextMuted,
                                    style = Typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                Column {
                    Text("Select Fuel/Mileage Profile", style = Typography.labelSmall.copy(color = TextMuted))
                    Spacer(modifier = Modifier.height(4.dp))
                    val selectedVehicle = vehicles.find { it.id == selectedVehicleId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassSurface, RoundedCornerShape(8.dp))
                            .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                            .clickable { expandedVehicleDropdown = !expandedVehicleDropdown }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedVehicle?.name ?: "Select Vehicle profile",
                            style = Typography.bodyMedium.copy(color = Color.White)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Dropdown",
                            tint = ElectricCyan
                        )
                    }

                    if (expandedVehicleDropdown) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GlassSurface),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 120.dp)
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                items(vehicles) { veh ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedVehicleId = veh.id
                                                expandedVehicleDropdown = false
                                            }
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "${veh.name} (${veh.model})",
                                            style = Typography.bodyMedium.copy(
                                                color = if (veh.id == selectedVehicleId) ElectricCyan else Color.White,
                                                fontWeight = if (veh.id == selectedVehicleId) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("CANCEL", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (destination.isNotBlank()) {
                                onPlan(destination, durationDays, budgetLevel, selectedVehicleId)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        enabled = destination.isNotBlank(),
                        modifier = Modifier.testTag("submit_trip_planner")
                    ) {
                        Text("GENERATE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TripDetailsDialog(
    plan: AiTripPlanEntity,
    onDismiss: () -> Unit
) {
    var selectedDetailsSubTab by remember { mutableStateOf(0) } // 0: Itinerary, 1: Packing List, 2: Fuel Logistics

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = GlassBg),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = plan.destination.uppercase(),
                            style = Typography.titleLarge.copy(
                                color = ElectricCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${plan.durationDays} Days • ${plan.budget} Budget • ${plan.selectedVehicleName}",
                            style = Typography.labelSmall.copy(color = TextMuted)
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close details", tint = TextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassSurface, RoundedCornerShape(8.dp))
                        .padding(2.dp)
                ) {
                    val tabs = listOf("Itinerary", "Packing Checklist", "Fuel logistics")
                    tabs.forEachIndexed { index, title ->
                        val active = selectedDetailsSubTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) ElectricCyan.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { selectedDetailsSubTab = index }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = Typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) ElectricCyan else TextMuted
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(GlassSurface, RoundedCornerShape(12.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    ) {
                        val textToShow = when (selectedDetailsSubTab) {
                            0 -> plan.generatedItinerary
                            1 -> plan.packingList
                            else -> plan.fuelEstimate
                        }

                        Text(
                            text = textToShow,
                            style = Typography.bodyMedium.copy(color = Color.White),
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SoftPurple, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("OK, UNDERSTOOD", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

