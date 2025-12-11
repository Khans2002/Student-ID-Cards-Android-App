package com.example.gmeducore.ui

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
import androidx.compose.ui.unit.dp
import com.example.gmeducore.data.model.ClassEntity
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassManagerScreen(branchId: String, onBack: () -> Unit, onNavigateToSections: (String) -> Unit) {
    var className by remember { mutableStateOf("") }
    var classes by remember { mutableStateOf(listOf<ClassEntity>()) }
    var isLoading by remember { mutableStateOf(false) }
    val db = Firebase.firestore

    // Fetch Classes for this Branch
    LaunchedEffect(branchId) {
        db.collection("classes")
            .whereEqualTo("branchId", branchId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null) {
                    classes = snapshot.toObjects(ClassEntity::class.java)
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Classes") },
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
            // Add Class Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add New Class", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class Name (e.g., Class 10)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (className.isNotEmpty()) {
                                val newClassRef = db.collection("classes").document()
                                val newClass = ClassEntity(
                                    id = newClassRef.id, 
                                    branchId = branchId, 
                                    name = className
                                )
                                className = "" // Optimistic clear
                                
                                newClassRef.set(newClass)
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Class")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Existing Classes (${classes.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn {
                items(classes) { classEntity ->
                    ClassItem(
                        classEntity = classEntity, 
                        onNavigateToSections = onNavigateToSections,
                        onDelete = {
                            db.collection("classes").document(classEntity.id).delete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ClassItem(classEntity: ClassEntity, onNavigateToSections: (String) -> Unit, onDelete: () -> Unit) {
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
            Text(text = classEntity.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            
            Row {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
                Button(onClick = { onNavigateToSections(classEntity.id) }) {
                    Text("Manage Sections")
                }
            }
        }
    }
}
