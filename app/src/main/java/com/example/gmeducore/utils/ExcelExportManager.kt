package com.example.gmeducore.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import com.example.gmeducore.data.model.Student
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.ClientAnchor
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class ExcelExportManager(private val context: Context) {

    suspend fun exportStudentData(
        schoolName: String,
        className: String,
        sectionName: String,
        students: List<Student>
    ): Pair<File?, String?> = withContext(Dispatchers.IO) {
        try {
            val workbook: Workbook = XSSFWorkbook()
            val sheet = workbook.createSheet("Students")

            // Create Header Row
            val headerRow = sheet.createRow(0)
            val headers = listOf(
                "Photo", "Admission No", "Name", "Father's Name", "Mother's Name", 
                "DOB", "Roll No", "Blood Group", "Mobile", "Emergency Contact", 
                "Bus Route", "Address", "Notes",
                "Course", "Group", "Department", "Validity", "Hall Ticket", 
                "Enrollment No", "Employee ID", "Designation", "Aadhar No", "Pan Card"
            )
            headers.forEachIndexed { index, title ->
                headerRow.createCell(index).setCellValue(title)
            }

            // Drawing patriarch for images
            val drawing = sheet.createDrawingPatriarch()
            // Create Cell Style for coloring
            val evenStyle = workbook.createCellStyle()
            evenStyle.fillForegroundColor = org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.index
            evenStyle.fillPattern = org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND
            val oddStyle = workbook.createCellStyle() // Default, no fill or white

            var rowIndex = 1
            students.forEach { student ->
                // STICT FILTERING: Check if ANY exported field is blank
                // Note: Assuming photoUrl might be optional or handled separately, but user said "didn't fill any details".
                // I will include photoUrl in the check if it's considered a "detail" to be filled.
                // However, often photos are optional. But "details" usually refers to text fields. 
                // Let's check text fields strictly.
                val fieldsToCheck = listOf(
                    student.admissionNo, student.fullName, student.fatherName, student.mothersName,
                    student.rollNo, student.bloodGroup, student.emergencyContact,
                    student.busNumber, student.address, student.notes,
                    student.course, student.group, student.department, student.validityYears,
                    student.hallTicketNo, student.enrollmentNo, student.employeeId,
                    student.designation, student.aadharNo, student.panCardNo
                    // Excluding DOB check here as it might be complex object, but should check if null
                )

                val isAnyFieldBlank = fieldsToCheck.any { it.trim().isEmpty() } || (student.dob == null)
                // If we really want to enforce "lines by line" and "no empty boxes", we skip.
                if (!isAnyFieldBlank) {
                    val row = sheet.createRow(rowIndex)
                    row.heightInPoints = 80f // Set row height for photo

                    // Apply style based on row index (Zebra Striping)
                    // rowIndex is 1-based here. 
                    if (rowIndex % 2 == 0) {
                        row.rowStyle = evenStyle
                    }

                    // Helper to create styled cell
                    fun createStyledCell(colIndex: Int, value: String) {
                        val cell = row.createCell(colIndex)
                        cell.setCellValue(value)
                         if (rowIndex % 2 == 0) {
                            cell.cellStyle = evenStyle
                        }
                    }

                    // 1. Admission No
                    createStyledCell(1, student.admissionNo)
                    // 2. Name
                    createStyledCell(2, student.fullName)
                    // 3. Father's Name
                    createStyledCell(3, student.fatherName)
                    // 4. Mother's Name
                    createStyledCell(4, student.mothersName)
                    // 5. DOB
                    createStyledCell(5, student.dob?.toDate()?.toString() ?: "")
                    // 6. Roll No
                    createStyledCell(6, student.rollNo)
                    // 7. Blood Group
                    createStyledCell(7, student.bloodGroup)
                    // 8. Mobile (Placeholder as discussed)
                    createStyledCell(8, "") 
                    // 9. Emergency Contact
                    createStyledCell(9, student.emergencyContact)
                    // 10. Bus Route
                    createStyledCell(10, student.busNumber)
                    // 11. Address
                    createStyledCell(11, student.address)
                    // 12. Notes
                    createStyledCell(12, student.notes)
                    // 13. Course
                    createStyledCell(13, student.course)
                    // 14. Group
                    createStyledCell(14, student.group)
                    // 15. Department
                    createStyledCell(15, student.department)
                    // 16. Validity
                    createStyledCell(16, student.validityYears)
                    // 17. Hall Ticket
                    createStyledCell(17, student.hallTicketNo)
                    // 18. Enrollment No
                    createStyledCell(18, student.enrollmentNo)
                    // 19. Employee ID
                    createStyledCell(19, student.employeeId)
                    // 20. Designation
                    createStyledCell(20, student.designation)
                    // 21. Aadhar No
                    createStyledCell(21, student.aadharNo)
                    // 22. Pan Card
                    createStyledCell(22, student.panCardNo)

                    // 0. Photo (Download and Insert)
                    // Still creating cell for photo to apply style?
                    // Images float over cells, but underlying cell might need style.
                    val photoCell = row.createCell(0)
                     if (rowIndex % 2 == 0) {
                        photoCell.cellStyle = evenStyle
                    }

                    if (student.photoUrl.isNotEmpty()) {
                        try {
                            val bitmap = downloadImage(student.photoUrl)
                            if (bitmap != null) {
                                val jpegData = convertBitmapToBytes(bitmap)
                                val pictureIdx = workbook.addPicture(jpegData, Workbook.PICTURE_TYPE_JPEG)
                                val helper = workbook.creationHelper
                                val anchor = helper.createClientAnchor()
                                
                                anchor.setCol1(0)
                                anchor.setRow1(rowIndex) // Correct row index
                                anchor.setCol2(1)
                                anchor.setRow2(rowIndex + 1) // Correct row end
                                
                                // Create the picture
                                val picture = drawing.createPicture(anchor, pictureIdx)
                                // picture.resize() // Optional: resize to fit cell
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    rowIndex++ // Only increment if row was added
                }
            }

            // Resize columns
            for (i in 0..22) {
                sheet.setColumnWidth(i, 20 * 256) // Approx 20 chars wide
            }
            sheet.setColumnWidth(0, 30 * 256) // Wider for photo

            // Save File
            // Sanitize filenames to remove slashes and other illegal characters
            val safeSchool = schoolName.replace("[^a-zA-Z0-9.-]".toRegex(), "_")
            val safeClass = className.replace("[^a-zA-Z0-9.-]".toRegex(), "_")
            val safeSection = sectionName.replace("[^a-zA-Z0-9.-]".toRegex(), "_")
            
            val fileName = "StudentData_${safeSchool}_${safeClass}_${safeSection}_${System.currentTimeMillis()}.xlsx"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            val fileOut = FileOutputStream(file)
            workbook.write(fileOut)
            fileOut.close()
            workbook.close()

            return@withContext Pair(file, null)
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext Pair(null, e.toString())
        }
    }

    private fun downloadImage(urlString: String): Bitmap? {
        return try {
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.doInput = true
            connection.connect()
            val input = connection.inputStream
            BitmapFactory.decodeStream(input)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun convertBitmapToBytes(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
        return stream.toByteArray()
    }
}
