package com.example.gmeducore.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gmeducore.data.model.Notification
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    isAdmin: Boolean,
    onNavigateToHierarchy: () -> Unit,
    onNavigateToStudentEntry: () -> Unit,
    onNavigateToExport: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val db = Firebase.firestore
    var notifications by remember { mutableStateOf(listOf<Notification>()) }
    var schoolCount by remember { mutableStateOf(0) }
    var studentData by remember { mutableStateOf<com.example.gmeducore.data.model.Student?>(null) }
    var isLoadingStudent by remember { mutableStateOf(true) }
    
    // Hierarchy Names
    var schoolName by remember { mutableStateOf("Loading...") }
    var branchName by remember { mutableStateOf("Loading...") }
    var className by remember { mutableStateOf("Loading...") }
    var sectionName by remember { mutableStateOf("Loading...") }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showManageSupportDialog by remember { mutableStateOf(false) } // Admin Support Dialog State
    // Local state for badge clearing. We assume initial fetch is all unread, then clear on click.
    var lastViewedCount by remember { mutableStateOf(0) }
    
    // Calculate unread based on local tracking (simple session based)
    val unreadCount = if (notifications.size > lastViewedCount) notifications.size - lastViewedCount else 0

    // Fetch Notifications & Student Data
    // Scroll State
    val scrollState = rememberScrollState()

    // Fetch Notifications & Student Data
    LaunchedEffect(Unit) {
        db.collection("notifications")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) notifications = snapshot.toObjects(Notification::class.java)
            }
            
        // Fetch School Count
        db.collection("schools").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) schoolCount = snapshot.size()
        }

        // Fetch Student Data if not admin
        if (!isAdmin && currentUser != null) {
            isLoadingStudent = true
            db.collection("students")
                .whereEqualTo("userId", currentUser.uid)
                .addSnapshotListener { snapshot, e ->
                    if (snapshot != null && !snapshot.isEmpty) {
                        val student = snapshot.documents[0].toObject(com.example.gmeducore.data.model.Student::class.java)
                        studentData = student
                        isLoadingStudent = false
                    } else {
                        studentData = null
                        isLoadingStudent = false
                    }
                }
        } else {
            isLoadingStudent = false
        }
    }
    
    // Independent Effect: Fetch Hierarchy when studentData changes
    LaunchedEffect(studentData) {
        if (studentData != null) {
            val student = studentData!!
            if (student.sectionId.isNotEmpty()) {
                try {
                    // 1. Fetch Section
                    val secDoc = db.collection("sections").document(student.sectionId).get().await()
                    if (secDoc.exists()) {
                        sectionName = secDoc.getString("name") ?: "N/A"
                        val classId = secDoc.getString("classId") ?: ""
                        
                        // 2. Fetch Class
                        if (classId.isNotEmpty()) {
                            val classDoc = db.collection("classes").document(classId).get().await()
                            if (classDoc.exists()) {
                                className = classDoc.getString("name") ?: "N/A"
                                val branchId = classDoc.getString("branchId") ?: ""
                                
                                // 3. Fetch Branch
                                if (branchId.isNotEmpty()) {
                                    val branchDoc = db.collection("branches").document(branchId).get().await()
                                    if (branchDoc.exists()) {
                                        branchName = branchDoc.getString("name") ?: "N/A"
                                        val schoolId = branchDoc.getString("schoolId") ?: ""
                                        
                                        // 4. Fetch School
                                        if (schoolId.isNotEmpty()) {
                                            val schoolDoc = db.collection("schools").document(schoolId).get().await()
                                            schoolName = if (schoolDoc.exists()) schoolDoc.getString("name") ?: "N/A" else "N/A"
                                        } else { schoolName = "N/A" }
                                    } else { branchName = "N/A"; schoolName = "N/A" }
                                } else { branchName = "N/A"; schoolName = "N/A" }
                            } else { className = "N/A"; branchName = "N/A"; schoolName = "N/A" }
                        } else { className = "N/A"; branchName = "N/A"; schoolName = "N/A" }
                    } else { sectionName = "N/A"; className = "N/A"; branchName = "N/A"; schoolName = "N/A" }
                } catch (e: Exception) {
                    sectionName = "Error"; className = "Error"; branchName = "Error"; schoolName = "Error"
                }
            } else {
                // IMPORTANT: If sectionId is empty, we MUST clear "Loading..."
                sectionName = "Not Assigned"
                className = "Not Assigned"
                branchName = "Not Assigned"
                schoolName = "Not Assigned"
            }
        } else {
             sectionName = "Loading..."
             className = "Loading..."
             branchName = "Loading..."
             schoolName = "Loading..."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isAdmin) "Admin Dashboard" else "Student Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    // Manage Support Button (Admin Only)
                    if (isAdmin) {
                        IconButton(onClick = { showManageSupportDialog = true }) {
                            Icon(Icons.Default.Info, contentDescription = "Manage Support")
                        }
                    }

                    // Notifications Bell
                    IconButton(onClick = { 
                        showNotificationsDialog = true 
                        lastViewedCount = notifications.size // Mark all as viewed locally
                    }) {
                        Box {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                            if (unreadCount > 0) {
                                Badge(
                                    containerColor = Color.Red,
                                    contentColor = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp)
                                ) {
                                    Text(unreadCount.toString())
                                }
                            }
                        }
                    }
                    
                    // Edit Profile Icon (Student Only)
                    if (!isAdmin && studentData != null) {
                        IconButton(onClick = onNavigateToStudentEntry) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Profile")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        
        if (showNotificationsDialog) {
            AlertDialog(
                onDismissRequest = { showNotificationsDialog = false },
                title = { Text("Announcements & Updates") },
                text = {
                    if (notifications.isEmpty()) {
                        Text("No new updates.")
                    } else {
                        LazyColumn {
                            items(notifications) { notif ->
                                DashboardNotificationItem(notif)
                            }
                        }
                    }
                },

                confirmButton = {
                    TextButton(onClick = { showNotificationsDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }

        if (showManageSupportDialog) {
            ManageSupportDialog(
                onDismiss = { showManageSupportDialog = false },
                db = db
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            // --- Student Profile Section (Visible only to Students) ---
            if (!isAdmin) {
                if (isLoadingStudent) {
                    CircularProgressIndicator()
                } else if (studentData != null) {
                    // SHOW FULL PROFILE
                    StudentProfileCard(
                        student = studentData!!,
                        schoolName = schoolName,
                        branchName = branchName,
                        className = className,
                        sectionName = sectionName
                    )
                } else {
                    // SHOW FILL DETAILS BUTTON
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                         Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Welcome!", style = MaterialTheme.typography.headlineSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Please complete your registration to view your dashboard.", style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onNavigateToStudentEntry,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Fill Registration Details")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                // Admin specific tiles could go here
                 Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Admin Overview", style = MaterialTheme.typography.titleMedium)
                        Text("Registered Schools: $schoolCount")
                    }
                }
                
                // Admin Actions shown prominently if admin
                Button(
                    onClick = onNavigateToHierarchy,
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text("Manage Hierarchy (Add/Delete)")
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onNavigateToExport,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("Export Data to Excel")
                }
                 Button(
                    onClick = { onNavigateToNotifications() },
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Post New Announcement")
                }
                
                Button(
                    onClick = { showManageSupportDialog = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Manage Support Info (Phone/Email)")
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Developed by",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
                Text(
                    text = "Gooty Mohammed Sameer Khan",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun StudentProfileCard(
    student: com.example.gmeducore.data.model.Student,
    schoolName: String,
    branchName: String,
    className: String,
    sectionName: String
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Profile Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Photo
                if (student.photoUrl.isNotEmpty()) {
                    Image(
                        painter = coil.compose.rememberAsyncImagePainter(student.photoUrl),
                        contentDescription = "Profile Photo",
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Person, contentDescription = null,
                        modifier = Modifier
                            .size(90.dp)
                            .background(Color.LightGray, CircleShape)
                            .padding(20.dp),
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(student.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("ID: ${student.admissionNo.ifEmpty { "N/A" }}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                    Text("Roll: ${student.rollNo.ifEmpty { "N/A" }}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                    Text(student.status, style = MaterialTheme.typography.labelMedium, color = if(student.status == "Approved") Color.Green else Color.Red)
                }
            }
            
            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // Details Grid
            Text("Academic Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(label = "School", value = schoolName)
                    DetailItem(label = "Branch", value = branchName)
                    DetailItem(label = "Course", value = student.course) // New
                    DetailItem(label = "Admission No", value = student.admissionNo)
                }
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(label = "Class", value = className)
                    DetailItem(label = "Section", value = sectionName)
                    DetailItem(label = "Validity", value = student.validityYears) // New
                    DetailItem(label = "Hall Ticket", value = student.hallTicketNo) // New
                }
            }
            
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            
            Text("Personal Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(4.dp))
             Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(label = "Father", value = student.fatherName)
                    DetailItem(label = "Mother", value = student.mothersName)
                    DetailItem(label = "DOB", value = student.dob?.toDate()?.toString()?.take(10) ?: "N/A")
                    DetailItem(label = "Blood Group", value = student.bloodGroup)
                }
                Column(modifier = Modifier.weight(1f)) {
                     DetailItem(label = "Mobile", value = student.emergencyContact)
                     DetailItem(label = "Address", value = student.address)
                     DetailItem(label = "Aadhar", value = student.aadharNo)
                     DetailItem(label = "Group", value = student.group)
                     DetailItem(label = "Enrollment No", value = student.enrollmentNo) // New
                }
            }
            
             if (student.employeeId.isNotEmpty() || student.department.isNotEmpty()) {
                Divider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Employment Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                         DetailItem(label = "Emp ID", value = student.employeeId)
                         DetailItem(label = "Dept", value = student.department)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        DetailItem(label = "Designation", value = student.designation)
                        DetailItem(label = "PAN", value = student.panCardNo)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailItem(label: String, value: String?) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            if (value.isNullOrBlank()) "N/A" else value, 
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun DashboardNotificationItem(notification: Notification) {
    val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = notification.title, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.weight(1f))
            Text(text = dateFormat.format(notification.timestamp.toDate()), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        }
        Text(
            text = notification.message, 
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 24.dp)
        )
        Divider(modifier = Modifier.padding(top = 8.dp), color = Color.LightGray.copy(alpha = 0.5f))
    }
}

@Composable
fun ManageSupportDialog(onDismiss: () -> Unit, db: com.google.firebase.firestore.FirebaseFirestore) {
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        db.collection("settings").document("support_info").get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    phone = doc.getString("phone") ?: ""
                    email = doc.getString("email") ?: ""
                }
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Support Info") },
        text = {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Column {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Support Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Support Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val data = mapOf("phone" to phone, "email" to email)
                db.collection("settings").document("support_info").set(data)
                    .addOnSuccessListener {
                        android.widget.Toast.makeText(context, "Support Info Updated!", android.widget.Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                     .addOnFailureListener { e ->
                         android.widget.Toast.makeText(context, "Failed: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                     }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
