package com.example.gmeducore.data.model

import com.google.firebase.Timestamp

data class Student(
    val id: String = "",
    val userId: String = "", // Links to Firebase Auth UID
    val sectionId: String = "",
    val fullName: String = "",
    val rollNo: String = "",
    val dob: Timestamp? = null,
    val bloodGroup: String = "",
    val fatherName: String = "",
    val address: String = "",
    val busNumber: String = "",
    val mothersName: String = "", // New
    val admissionNo: String = "", // New
    val emergencyContact: String = "",
    val notes: String = "",
    // New Fields from Final Request
    val course: String = "",
    val validityYears: String = "",
    val enrollmentNo: String = "", // "Employee ment no" interpreted as Enrollment No
    val hallTicketNo: String = "",
    val department: String = "",
    val designation: String = "", // "Design."
    val aadharNo: String = "",
    val employeeId: String = "", // "Employee id no"
    val panCardNo: String = "",
    val group: String = "",
    val photoUrl: String = "",
    val status: String = "Pending" // Pending, Approved
)
