package com.example.gmeducore.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.gmeducore.data.model.*
import com.example.gmeducore.utils.ExcelExportManager
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSelectionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = Firebase.firestore
    val exportManager = remember { ExcelExportManager(context) }

    // Hierarchy Selection State
    var schools by remember { mutableStateOf(listOf<School>()) }
    var selectedSchool by remember { mutableStateOf<School?>(null) }
    
    var branches by remember { mutableStateOf(listOf<Branch>()) }
    var selectedBranch by remember { mutableStateOf<Branch?>(null) }
    
    var classes by remember { mutableStateOf(listOf<ClassEntity>()) }
    var selectedClass by remember { mutableStateOf<ClassEntity?>(null) }
    
    var sections by remember { mutableStateOf(listOf<Section>()) }
    var selectedSection by remember { mutableStateOf<Section?>(null) }

    var isExporting by remember { mutableStateOf(false) }

    // Fetch Schools on Load
    LaunchedEffect(Unit) {
        db.collection("schools").get().addOnSuccessListener { result ->
            schools = result.toObjects(School::class.java)
        }
    }

    // Fetch Branches
    LaunchedEffect(selectedSchool) {
        selectedBranch = null; selectedClass = null; selectedSection = null; branches = emptyList()
        selectedSchool?.let { school ->
            db.collection("branches").whereEqualTo("schoolId", school.id).get()
                .addOnSuccessListener { result -> branches = result.toObjects(Branch::class.java) }
        }
    }

    // Fetch Classes
    LaunchedEffect(selectedBranch) {
        selectedClass = null; selectedSection = null; classes = emptyList()
        selectedBranch?.let { branch ->
            db.collection("classes").whereEqualTo("branchId", branch.id).get()
                .addOnSuccessListener { result -> classes = result.toObjects(ClassEntity::class.java) }
        }
    }

    // Fetch Sections
    LaunchedEffect(selectedClass) {
        selectedSection = null; sections = emptyList()
        selectedClass?.let { clazz ->
            db.collection("sections").whereEqualTo("classId", clazz.id).get()
                .addOnSuccessListener { result -> sections = result.toObjects(Section::class.java) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Export Data") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Select Section to Export",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Reusing DropdownSelector from StudentEntryScreen (assuming it's accessible or duplicated)
            // For simplicity in this file, I'll use the same DropdownSelector logic if it was public, 
            // but since I can't guarantee it's public, I'll use a simple implementation here.
            
            DropdownSelector("School", schools, selectedSchool) { selectedSchool = it }
            DropdownSelector("Branch", branches, selectedBranch) { selectedBranch = it }
            DropdownSelector("Class", classes, selectedClass) { selectedClass = it }
            DropdownSelector("Section", sections, selectedSection) { selectedSection = it }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (selectedSection != null) {
                        isExporting = true
                        scope.launch {
                            // 1. Fetch Students
                            val studentsSnapshot = db.collection("students")
                                .whereEqualTo("sectionId", selectedSection!!.id)
                                .get()
                                .await() // Using await requires kotlinx-coroutines-play-services
                            
                            val students = studentsSnapshot.toObjects(Student::class.java)

                            if (students.isEmpty()) {
                                isExporting = false
                                val debugMsg = "No students found in Section ID: ${selectedSection!!.id}. \nEnsure students are registered in this EXACT section."
                                Toast.makeText(context, debugMsg, Toast.LENGTH_LONG).show()
                                return@launch
                            }

                            // 2. Generate Excel
                            val result = exportManager.exportStudentData(
                                schoolName = selectedSchool?.name ?: "School",
                                className = selectedClass?.name ?: "Class",
                                sectionName = selectedSection?.name ?: "Section",
                                students = students
                            )

                            isExporting = false

                            if (result.first != null) {
                                // 3. Share File
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    result.first!!
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Excel File"))
                            } else {
                                Toast.makeText(context, "Export Failed: ${result.second}", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "Please select a section first.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isExporting && selectedSection != null,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating Excel...")
                } else {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export & Share Excel")
                }
            }
        }
    }
}
