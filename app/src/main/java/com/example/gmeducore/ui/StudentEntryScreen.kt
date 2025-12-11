package com.example.gmeducore.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.gmeducore.data.model.*
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentEntryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val db = Firebase.firestore
    val storage = Firebase.storage
    val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    // UI State
    var currentStep by remember { mutableStateOf(1) } // 1: Select Hierarchy, 2: Fill Details
    var isEditing by remember { mutableStateOf(false) }
    var existingStudentId by remember { mutableStateOf("") }
    var isLoadingSchools by remember { mutableStateOf(true) }
    var schoolLoadError by remember { mutableStateOf<String?>(null) }

    // Hierarchy Selection State
    var schools by remember { mutableStateOf(listOf<School>()) }
    var selectedSchool by remember { mutableStateOf<School?>(null) }
    
    var branches by remember { mutableStateOf(listOf<Branch>()) }
    var selectedBranch by remember { mutableStateOf<Branch?>(null) }
    
    var classes by remember { mutableStateOf(listOf<ClassEntity>()) }
    var selectedClass by remember { mutableStateOf<ClassEntity?>(null) }
    
    var sections by remember { mutableStateOf(listOf<Section>()) }
    var selectedSection by remember { mutableStateOf<Section?>(null) }

    // Student Data State
    var studentName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var mothersName by remember { mutableStateOf("") }
    var admissionNo by remember { mutableStateOf("") }
    var rollNo by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var busNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    // Photo State
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var existingPhotoUrl by remember { mutableStateOf("") }
    var isUploading by remember { mutableStateOf(false) }

    // Image Picker
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
    }

    // Check for Existing Student Data
    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            db.collection("students")
                .whereEqualTo("userId", currentUser.uid)
                .get()
                .addOnSuccessListener { documents ->
                    if (!documents.isEmpty) {
                        val student = documents.documents[0].toObject(Student::class.java)
                        if (student != null) {
                            isEditing = true
                            existingStudentId = student.id
                            studentName = student.fullName
                            fatherName = student.fatherName
                            mothersName = student.mothersName
                            admissionNo = student.admissionNo
                            rollNo = student.rollNo
                            bloodGroup = student.bloodGroup
                            busNumber = student.busNumber
                            emergencyContact = student.emergencyContact
                            notes = student.notes
                            // dob = student.dob // TODO: Format Timestamp to String
                            address = student.address
                            existingPhotoUrl = student.photoUrl
                            
                            // Fetch Hierarchy for Display/Edit Context
                            // We need to populate selectedSchool, selectedBranch, etc. for the UI to show names
                            // Since we only have sectionId from Student, we fetch upwards.
                            if (student.sectionId.isNotEmpty()) {
                                db.collection("sections").document(student.sectionId).get().addOnSuccessListener { secDoc ->
                                    val section = secDoc.toObject(Section::class.java)
                                    selectedSection = section
                                    sections = listOf(section!!) // minimal list for display
                                    
                                    if (section.classId.isNotEmpty()) {
                                        db.collection("classes").document(section.classId).get().addOnSuccessListener { classDoc ->
                                            val clazz = classDoc.toObject(ClassEntity::class.java)
                                            selectedClass = clazz
                                            classes = listOf(clazz!!)
                                            
                                            if (clazz.branchId.isNotEmpty()) {
                                                db.collection("branches").document(clazz.branchId).get().addOnSuccessListener { branchDoc ->
                                                    val branch = branchDoc.toObject(Branch::class.java)
                                                    selectedBranch = branch
                                                    branches = listOf(branch!!)
                                                    
                                                    if (branch.schoolId.isNotEmpty()) {
                                                        db.collection("schools").document(branch.schoolId).get().addOnSuccessListener { schoolDoc ->
                                                            val school = schoolDoc.toObject(School::class.java)
                                                            selectedSchool = school
                                                            schools = listOf(school!!)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            currentStep = 2 
                        }
                    }
                }
        }
    }

    // Fetch Schools on Load (Real-time)
    LaunchedEffect(Unit) {
        isLoadingSchools = true
        db.collection("schools")
            .addSnapshotListener { snapshot, e ->
                isLoadingSchools = false
                if (e != null) {
                    schoolLoadError = e.message
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    schools = snapshot.toObjects(School::class.java)
                    if (schools.isEmpty()) {
                        schoolLoadError = "No schools found in database."
                    } else {
                        schoolLoadError = null
                    }
                }
            }
    }

    // Fetch Branches when School Selected
    LaunchedEffect(selectedSchool) {
        selectedBranch = null
        selectedClass = null
        selectedSection = null
        branches = emptyList()
        selectedSchool?.let { school ->
            db.collection("branches").whereEqualTo("schoolId", school.id).get()
                .addOnSuccessListener { result -> branches = result.toObjects(Branch::class.java) }
        }
    }

    // Fetch Classes when Branch Selected
    LaunchedEffect(selectedBranch) {
        selectedClass = null
        selectedSection = null
        classes = emptyList()
        selectedBranch?.let { branch ->
            db.collection("classes").whereEqualTo("branchId", branch.id).get()
                .addOnSuccessListener { result -> classes = result.toObjects(ClassEntity::class.java) }
        }
    }

    // Fetch Sections when Class Selected
    LaunchedEffect(selectedClass) {
        selectedSection = null
        sections = emptyList()
        selectedClass?.let { clazz ->
            db.collection("sections").whereEqualTo("classId", clazz.id).get()
                .addOnSuccessListener { result -> sections = result.toObjects(Section::class.java) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit My Details" else "Student Registration") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentStep == 2 && !isEditing) {
                            currentStep = 1
                        } else {
                            onBack()
                        }
                    }) {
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
                .verticalScroll(rememberScrollState())
        ) {
            
            if (currentStep == 1) {
                // --- STEP 1: Hierarchy Selection ---
                Text("Step 1: Select Your Class", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                
                if (isLoadingSchools) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Loading Schools...", modifier = Modifier.align(Alignment.CenterHorizontally))
                } else if (schoolLoadError != null) {
                    Text(
                        text = "Error: $schoolLoadError",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { /* Retry logic could go here, but listener is real-time */ }) {
                        Text("Check Internet / Permissions")
                    }
                } else {
                    DropdownSelector("Select School", schools, selectedSchool) { selectedSchool = it }
                    DropdownSelector("Select Branch", branches, selectedBranch) { selectedBranch = it }
                    DropdownSelector("Select Class", classes, selectedClass) { selectedClass = it }
                    DropdownSelector("Select Section", sections, selectedSection) { selectedSection = it }

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = { currentStep = 2 },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = selectedSection != null
                    ) {
                        Text("Next: Fill Details")
                    }
                    
                    if (selectedSection == null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Please select all options to proceed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            } else {
                // --- STEP 2: Student Form ---
                Text("Step 2: Personal Details", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))

                // Display Selected/Existing Hierarchy
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha=0.1f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Selected Hierarchy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        val sName = if (isEditing) schools.find { it.id == selectedSchool?.id }?.name ?: "Loading..." else selectedSchool?.name ?: "N/A"
                        val bName = if (isEditing) branches.find { it.id == selectedBranch?.id }?.name ?: "Loading..." else selectedBranch?.name ?: "N/A"
                        val cName = if (isEditing) classes.find { it.id == selectedClass?.id }?.name ?: "Loading..." else selectedClass?.name ?: "N/A"
                        val secName = if (isEditing) sections.find { it.id == selectedSection?.id }?.name ?: "Loading..." else selectedSection?.name ?: "N/A"
                        
                        Text("School: $sName", style = MaterialTheme.typography.bodySmall)
                        Text("Branch: $bName", style = MaterialTheme.typography.bodySmall)
                        Text("Class: $cName", style = MaterialTheme.typography.bodySmall)
                        Text("Section: $secName", style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Photo Upload
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.LightGray)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable { launcher.launch("image/*") }
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUri != null) {
                        Image(
                            painter = rememberAsyncImagePainter(imageUri),
                            contentDescription = "Student Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (existingPhotoUrl.isNotEmpty()) {
                         Image(
                            painter = rememberAsyncImagePainter(existingPhotoUrl),
                            contentDescription = "Student Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Upload Photo",
                            modifier = Modifier.size(60.dp),
                            tint = Color.Gray
                        )
                    }
                }
                Text(
                    "Tap to Change Photo (Optional)",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father's Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(value = mothersName, onValueChange = { mothersName = it }, label = { Text("Mother's Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = admissionNo, onValueChange = { admissionNo = it }, label = { Text("Admission Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (DD/MM/YYYY)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text("Blood Group (e.g. O+)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = mobileNumber, onValueChange = { mobileNumber = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = { Text("Emergency Contact Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = busNumber, onValueChange = { busNumber = it }, label = { Text("Bus Route Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                
                // Notes Section
                OutlinedTextField(value = notes, 
                    onValueChange = { notes = it }, 
                    label = { Text("Additional Notes (Optional)") }, 
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    maxLines = 5
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("Additional Details (ID Card)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                
                // New Fields Batch
                var course by remember { mutableStateOf("") }
                var validityYears by remember { mutableStateOf("") }
                var enrollmentNo by remember { mutableStateOf("") }
                var hallTicketNo by remember { mutableStateOf("") }
                var department by remember { mutableStateOf("") }
                var designation by remember { mutableStateOf("") }
                var aadharNo by remember { mutableStateOf("") }
                var employeeId by remember { mutableStateOf("") }
                var panCardNo by remember { mutableStateOf("") }
                var group by remember { mutableStateOf("") }

                // Pre-fill Logic for New Fields
                LaunchedEffect(isEditing) {
                    if (isEditing && existingStudentId.isNotEmpty()) {
                         db.collection("students").document(existingStudentId).get().addOnSuccessListener { doc ->
                             val s = doc.toObject(Student::class.java)
                             if (s != null) {
                                 course = s.course
                                 validityYears = s.validityYears
                                 enrollmentNo = s.enrollmentNo
                                 hallTicketNo = s.hallTicketNo
                                 department = s.department
                                 designation = s.designation
                                 aadharNo = s.aadharNo
                                 employeeId = s.employeeId
                                 panCardNo = s.panCardNo
                                 group = s.group
                             }
                         }
                    }
                }

                OutlinedTextField(value = course, onValueChange = { course = it }, label = { Text("Course") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Group (e.g. MPC)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = validityYears, onValueChange = { validityYears = it }, label = { Text("Validity Years") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = hallTicketNo, onValueChange = { hallTicketNo = it }, label = { Text("Hall Ticket No") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = enrollmentNo, onValueChange = { enrollmentNo = it }, label = { Text("Enrollment / Employment No") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = employeeId, onValueChange = { employeeId = it }, label = { Text("Employee ID") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = aadharNo, onValueChange = { aadharNo = it }, label = { Text("Aadhar No") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = panCardNo, onValueChange = { panCardNo = it }, label = { Text("Pan Card No") }, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (studentName.isNotEmpty()) {
                            isUploading = true
                            
                            // Helper to default to NA
                            fun String.defaultIfEmpty(): String = if (this.isBlank()) "NA" else this

                            // Function to save data
                            fun saveData(photoUrl: String) {
                                val studentData = Student(
                                    id = if (isEditing) existingStudentId else db.collection("students").document().id,
                                    userId = currentUser?.uid ?: "",
                                    sectionId = selectedSection?.id ?: "", 
                                    fullName = studentName,
                                    fatherName = fatherName.defaultIfEmpty(),
                                    mothersName = mothersName.defaultIfEmpty(),
                                    admissionNo = admissionNo.defaultIfEmpty(),
                                    rollNo = rollNo.defaultIfEmpty(),
                                    bloodGroup = bloodGroup.defaultIfEmpty(),
                                    busNumber = busNumber.defaultIfEmpty(),
                                    emergencyContact = emergencyContact.defaultIfEmpty(),
                                    notes = notes,
                                    course = course.defaultIfEmpty(),
                                    validityYears = validityYears.defaultIfEmpty(),
                                    enrollmentNo = enrollmentNo.defaultIfEmpty(),
                                    hallTicketNo = hallTicketNo.defaultIfEmpty(),
                                    department = department.defaultIfEmpty(),
                                    designation = designation.defaultIfEmpty(),
                                    aadharNo = aadharNo.defaultIfEmpty(),
                                    employeeId = employeeId.defaultIfEmpty(),
                                    panCardNo = panCardNo.defaultIfEmpty(),
                                    group = group.defaultIfEmpty(),
                                    dob = com.google.firebase.Timestamp.now(), 
                                    address = address.defaultIfEmpty(),
                                    photoUrl = photoUrl
                                )
                                
                                val docRef = db.collection("students").document(studentData.id)
                                docRef.set(studentData)
                                    .addOnSuccessListener {
                                        isUploading = false
                                        Toast.makeText(context, "Details Saved Successfully!", Toast.LENGTH_LONG).show()
                                        onBack()
                                    }
                                    .addOnFailureListener { e ->
                                        isUploading = false
                                        Toast.makeText(context, "Error saving data: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }

                            if (imageUri != null) {
                                val photoRef = storage.reference.child("student_photos/${UUID.randomUUID()}.jpg")
                                photoRef.putFile(imageUri!!)
                                    .addOnSuccessListener {
                                        photoRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                                            saveData(downloadUrl.toString())
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        // Graceful failure for billing issue
                                        Toast.makeText(context, "Photo upload skipped (Billing required). Saving details only.", Toast.LENGTH_LONG).show()
                                        saveData(existingPhotoUrl) // Save without new photo
                                    }
                            } else {
                                // No photo selected, save with existing or empty
                                saveData(existingPhotoUrl)
                            }
                        } else {
                            Toast.makeText(context, "Full Name is required.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !isUploading
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving...")
                    } else {
                        Text(if (isEditing) "Update Details" else "Save Details")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownSelector(label: String, items: List<T>, selectedItem: T?, onItemSelected: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = (selectedItem as? School)?.name ?: (selectedItem as? Branch)?.name ?: (selectedItem as? ClassEntity)?.name ?: (selectedItem as? Section)?.name ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (items.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No items found", color = Color.Gray) },
                    onClick = { expanded = false }
                )
            } else {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { 
                            Text((item as? School)?.name ?: (item as? Branch)?.name ?: (item as? ClassEntity)?.name ?: (item as? Section)?.name ?: "") 
                        },
                        onClick = {
                            onItemSelected(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
