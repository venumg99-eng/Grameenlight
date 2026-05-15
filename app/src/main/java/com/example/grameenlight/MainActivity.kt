package com.example.grameenlight

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.grameenlight.data.AppDatabase
import com.example.grameenlight.data.RoomPoleRepository
import com.example.grameenlight.model.Complaint
import com.example.grameenlight.model.Pole
import com.example.grameenlight.model.PoleStatus
import com.example.grameenlight.ui.theme.GrameenLightTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppRole { VILLAGER, AUTHORITY, NONE }
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Room Database
        val dao = AppDatabase.getDatabase(applicationContext).appDao()
        val repository = RoomPoleRepository(dao)

        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository) as T
            }
        }
        viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            var isDarkMode by remember { mutableStateOf(false) }
            var appRole by remember { mutableStateOf(AppRole.NONE) }

            GrameenLightTheme(darkTheme = isDarkMode) {
                if (appRole == AppRole.NONE) {
                    RoleSelectionScreen(onRoleSelected = { appRole = it })
                } else {
                    MainAppScreen(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        appRole = appRole,
                        onThemeToggle = { isDarkMode = !isDarkMode },
                        onLogout = { appRole = AppRole.NONE }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: MainViewModel,
    isDarkMode: Boolean,
    appRole: AppRole,
    onThemeToggle: () -> Unit,
    onLogout: () -> Unit
) {
    val poles by viewModel.poles.collectAsState()
    val complaints by viewModel.complaints.collectAsState()
    val energySavedKwh by viewModel.energySavedKwh.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }
    var selectedPole by remember { mutableStateOf<Pole?>(null) }

    val sheetState = rememberModalBottomSheetState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (appRole == AppRole.VILLAGER) "Grameen-Light (Villager)" else "Grameen-Light (Authority)") },
                actions = {
                    TextButton(onClick = onThemeToggle) {
                        Text(
                            text = if (isDarkMode) "☀️ Day" else "🌙 Night",
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    TextButton(onClick = onLogout) {
                        Text(
                            text = "Logout",
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            
            if (appRole == AppRole.VILLAGER) {
                // Energy Goal Dashboard Visual
                EnergyGoalCard(energySavedKwh)

                PolesListScreen(
                    poles = poles,
                    onPoleClick = {
                        selectedPole = it
                        showBottomSheet = true
                    },
                    modifier = Modifier.weight(1f)
                )
            } else if (appRole == AppRole.AUTHORITY) {
                ComplaintsListScreen(
                    complaints = complaints,
                    onStatusUpdate = { complaint, newStatus ->
                        viewModel.updateComplaintStatus(complaint, newStatus)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (showBottomSheet && selectedPole != null) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = sheetState
            ) {
                ReportIssueContent(
                    pole = selectedPole!!,
                    onSubmit = { issueType ->
                        viewModel.reportIssue(selectedPole!!.poleId, issueType) {
                            showBottomSheet = false
                        }
                    },
                    onCancel = {
                        showBottomSheet = false
                    }
                )
            }
        }
    }
}

@Composable
fun RoleSelectionScreen(onRoleSelected: (AppRole) -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Welcome to Grameen-Light", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Select your role to continue", style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(48.dp))
            
            Button(
                onClick = { onRoleSelected(AppRole.VILLAGER) },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(text = "I am a Villager (Report Issues)", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { onRoleSelected(AppRole.AUTHORITY) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text(text = "I am an Authority (View & Manage)", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun EnergyGoalCard(energySavedKwh: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "🌱 Energy Goal Dashboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "$energySavedKwh kWh Saved", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF4CAF50))
            Text(text = "this month via daytime reporting!", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun PolesListScreen(poles: List<Pole>, onPoleClick: (Pole) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(poles) { pole ->
            PoleItem(pole = pole, onClick = { onPoleClick(pole) })
        }
    }
}

@Composable
fun PoleItem(pole: Pole, onClick: () -> Unit) {
    val (statusColor, statusText) = when (pole.status) {
        PoleStatus.WORKING -> Color(0xFF4CAF50) to "Working"
        PoleStatus.FUSED -> Color(0xFFF44336) to "Not Working"
        PoleStatus.DAYTIME_ON -> Color(0xFFFFEB3B) to "ON during Daytime"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(statusColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = "Pole ID: ${pole.poleId}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(text = "Status: $statusText", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Loc: ${pole.latitude}, ${pole.longitude}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
    }
}

@Composable
fun ReportIssueContent(pole: Pole, onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var selectedIssue by remember { mutableStateOf("Fused") }
    val issues = listOf("Working", "Fused", "ON in daytime")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = "Report Issue for ${pole.poleId}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        issues.forEach { issue ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedIssue = issue }
                    .padding(vertical = 8.dp)
            ) {
                RadioButton(
                    selected = (issue == selectedIssue),
                    onClick = { selectedIssue = issue }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = issue)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { onSubmit(selectedIssue) }) {
                Text("Submit Report")
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ComplaintsListScreen(complaints: List<Complaint>, onStatusUpdate: (Complaint, com.example.grameenlight.model.ComplaintStatus) -> Unit, modifier: Modifier = Modifier) {
    if (complaints.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No complaints reported yet.", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(complaints) { complaint ->
                ComplaintItem(complaint, onStatusUpdate)
            }
        }
    }
}

@Composable
fun ComplaintItem(complaint: Complaint, onStatusUpdate: (Complaint, com.example.grameenlight.model.ComplaintStatus) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Complaint ID: ${complaint.complaintId}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(text = "Pole ID: ${complaint.poleId}", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Issue: ${complaint.issueType}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            Text(text = "Status: ${complaint.status}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            
            val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(complaint.timestamp))
            Text(text = "Reported on: $date", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (complaint.status == com.example.grameenlight.model.ComplaintStatus.PENDING) {
                    OutlinedButton(onClick = { onStatusUpdate(complaint, com.example.grameenlight.model.ComplaintStatus.ASSIGNED) }) {
                        Text("Mark Assigned")
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                if (complaint.status != com.example.grameenlight.model.ComplaintStatus.FIXED) {
                    Button(onClick = { onStatusUpdate(complaint, com.example.grameenlight.model.ComplaintStatus.FIXED) }) {
                        Text("Mark Fixed")
                    }
                }
            }
        }
    }
}