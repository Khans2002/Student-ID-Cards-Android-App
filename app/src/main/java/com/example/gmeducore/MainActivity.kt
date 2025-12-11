package com.example.gmeducore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.gmeducore.ui.DashboardScreen
import com.example.gmeducore.ui.HierarchyManagerScreen
import com.example.gmeducore.ui.LoginScreen
import com.example.gmeducore.ui.theme.GMEduCoreTheme
import com.example.gmeducore.ui.BranchManagerScreen
import com.example.gmeducore.ui.ClassManagerScreen
import com.example.gmeducore.ui.SectionManagerScreen
import com.example.gmeducore.ui.StudentEntryScreen
import com.example.gmeducore.ui.ExportSelectionScreen
import com.example.gmeducore.ui.NotificationManagerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GMEduCoreTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

sealed class Screen {
    object Login : Screen()
    object Dashboard : Screen()
    object Hierarchy : Screen()
    object StudentEntry : Screen()
    object ExportSelection : Screen()
    object NotificationManager : Screen()
    data class BranchManager(val schoolId: String) : Screen()
    data class ClassManager(val branchId: String) : Screen()
    data class SectionManager(val classId: String) : Screen()
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Login) }
    var isAdmin by remember { mutableStateOf(false) }
    
    // Dialog States for Sidebar Actions
    var showSupportDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

    // Only show drawer if not in Login screen
    if (currentScreen == Screen.Login) {
        LoginScreen(onLoginSuccess = { adminStatus -> 
            isAdmin = adminStatus
            currentScreen = Screen.Dashboard 
        })
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                com.example.gmeducore.ui.AppDrawer(
                    currentRoute = if (currentScreen == Screen.Dashboard) "dashboard" else "",
                    onNavigate = { route ->
                        if (route == "dashboard") currentScreen = Screen.Dashboard
                        if (route == "support") { scope.launch { drawerState.close() }; showSupportDialog = true }
                        if (route == "about") { scope.launch { drawerState.close() }; showAboutDialog = true }
                    },
                    onLogout = {
                        auth.signOut()
                        currentScreen = Screen.Login
                    },
                    onClose = {
                        scope.launch { drawerState.close() }
                    }
                )
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                
                when (val screen = currentScreen) {
                    is Screen.Login -> {} // Already handled above
                    is Screen.Dashboard -> DashboardScreen(
                        isAdmin = isAdmin,
                        onNavigateToHierarchy = { currentScreen = Screen.Hierarchy },
                        onNavigateToStudentEntry = { currentScreen = Screen.StudentEntry },
                        onNavigateToExport = { currentScreen = Screen.ExportSelection },
                        onNavigateToNotifications = { currentScreen = Screen.NotificationManager },
                        onOpenDrawer = { scope.launch { drawerState.open() } }
                    )
                    is Screen.NotificationManager -> NotificationManagerScreen(
                        onBack = { currentScreen = Screen.Dashboard }
                    )
                    is Screen.Hierarchy -> HierarchyManagerScreen(
                        onBack = { currentScreen = Screen.Dashboard },
                        onNavigateToBranches = { schoolId -> currentScreen = Screen.BranchManager(schoolId) }
                    )
                    is Screen.BranchManager -> BranchManagerScreen(
                        schoolId = screen.schoolId,
                        onBack = { currentScreen = Screen.Hierarchy },
                        onNavigateToClasses = { branchId -> currentScreen = Screen.ClassManager(branchId) }
                    )
                    is Screen.ClassManager -> ClassManagerScreen(
                        branchId = screen.branchId,
                        onBack = { currentScreen = Screen.Hierarchy },
                        onNavigateToSections = { classId -> currentScreen = Screen.SectionManager(classId) }
                    )
                    is Screen.SectionManager -> SectionManagerScreen(
                        classId = screen.classId,
                        onBack = { currentScreen = Screen.Hierarchy }
                    )
                    is Screen.StudentEntry -> StudentEntryScreen(
                        onBack = { currentScreen = Screen.Dashboard }
                    )
                    is Screen.ExportSelection -> ExportSelectionScreen(
                        onBack = { currentScreen = Screen.Dashboard }
                    )
                }
                
                // --- Support Dialog (User View) ---
                if (showSupportDialog) {
                    var phone by remember { mutableStateOf("Loading...") }
                    var email by remember { mutableStateOf("Loading...") }
                    
                    LaunchedEffect(Unit) {
                        db.collection("settings").document("support_info").get()
                            .addOnSuccessListener { doc ->
                                if (doc.exists()) {
                                    phone = doc.getString("phone") ?: "Not Available"
                                    email = doc.getString("email") ?: "Not Available"
                                } else {
                                    phone = "Not Set"
                                    email = "Not Set"
                                }
                            }
                    }
                    
                    AlertDialog(
                        onDismissRequest = { showSupportDialog = false },
                        title = { Text("Contact Support") },
                        text = {
                            Column {
                                Text("Reach out to us for any queries:", style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(phone, style = MaterialTheme.typography.bodyLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(email, style = MaterialTheme.typography.bodyLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showSupportDialog = false }) { Text("Close") }
                        }
                    )
                }
                
                // --- About Dialog ---
                if (showAboutDialog) {
                    AlertDialog(
                        onDismissRequest = { showAboutDialog = false },
                        title = { Text("About App") },
                        text = {
                            Column {
                                Text("ORK ID Solutions", style = MaterialTheme.typography.titleMedium)
                                Text("Version 1.0", style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Developed by Gooty Mohammed Sameer Khan", style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
                        }
                    )
                }
            }
        }
    }
}