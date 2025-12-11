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
import com.example.gmeducore.data.model.Branch
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchManagerScreen(schoolId: String, onBack: () -> Unit, onNavigateToClasses: (String) -> Unit) {
    var branchName by remember { mutableStateOf("") }
    var branches by remember { mutableStateOf(listOf<Branch>()) }
    var isLoading by remember { mutableStateOf(false) }
    val db = Firebase.firestore

    // Fetch Branches for this School
    LaunchedEffect(schoolId) {
        db.collection("branches")
            .whereEqualTo("schoolId", schoolId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null) {
                    branches = snapshot.toObjects(Branch::class.java)
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Branches") },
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
            // Add Branch Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Add New Branch", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = branchName,
                        onValueChange = { branchName = it },
                        label = { Text("Branch Name (e.g., Main Campus)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (branchName.isNotEmpty()) {
                                val newBranchRef = db.collection("branches").document()
                                val newBranch = Branch(
                                    id = newBranchRef.id, 
                                    schoolId = schoolId, 
                                    name = branchName
                                )
                                branchName = "" // Optimistic clear
                                
                                newBranchRef.set(newBranch)
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Branch")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Existing Branches (${branches.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn {
                items(branches) { branch ->
                    BranchItem(
                        branch = branch, 
                        onNavigateToClasses = onNavigateToClasses,
                        onDelete = {
                            db.collection("branches").document(branch.id).delete()
                                .addOnSuccessListener { 
                                    // Optional: Delete sub-collections (classes) manually or via Cloud Functions
                                }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BranchItem(branch: Branch, onNavigateToClasses: (String) -> Unit, onDelete: () -> Unit) {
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
            Text(text = branch.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            
            Row {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
                Button(onClick = { onNavigateToClasses(branch.id) }) {
                    Text("Manage Classes")
                }
            }
        }
    }
}
