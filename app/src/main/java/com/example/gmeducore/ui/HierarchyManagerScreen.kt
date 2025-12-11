package com.example.gmeducore.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.gmeducore.data.model.School
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HierarchyManagerScreen(onBack: () -> Unit, onNavigateToBranches: (String) -> Unit) {
    var schoolName by remember { mutableStateOf("") }
    var schools by remember { mutableStateOf(listOf<School>()) }
    var isLoading by remember { mutableStateOf(false) }
    val db = Firebase.firestore
    val context = LocalContext.current

    // Fetch Schools Real-time
    LaunchedEffect(Unit) {
        db.collection("schools")
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null) {
                    schools = snapshot.toObjects(School::class.java)
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Schools") },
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
                .padding(16.dp)
        ) {
            // Add School Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add New School", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text("School Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (schoolName.isNotEmpty()) {
                                val newSchoolRef = db.collection("schools").document()
                                val newSchool = School(id = newSchoolRef.id, name = schoolName)
                                schoolName = "" // Optimistic clear
                                
                                newSchoolRef.set(newSchool)
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "School Added!", Toast.LENGTH_SHORT).show()
                                    }
                                    .addOnFailureListener { e ->
                                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add School")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Existing Schools (${schools.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn {
                items(schools) { school ->
                    SchoolItem(
                        school = school,
                        onNavigateToBranches = onNavigateToBranches,
                        onDelete = {
                            db.collection("schools").document(school.id).delete()
                                .addOnSuccessListener { Toast.makeText(context, "School Deleted", Toast.LENGTH_SHORT).show() }
                                .addOnFailureListener { e -> Toast.makeText(context, "Error deleting school: ${e.message}", Toast.LENGTH_LONG).show() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SchoolItem(school: School, onNavigateToBranches: (String) -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = school.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))

            Row {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
                Button(onClick = { onNavigateToBranches(school.id) }) {
                    Text("Manage Branches")
                }
            }
        }
    }
}
