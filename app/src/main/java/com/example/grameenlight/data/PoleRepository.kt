package com.example.grameenlight.data

import com.example.grameenlight.model.Complaint
import com.example.grameenlight.model.Pole
import com.example.grameenlight.model.PoleStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

interface PoleRepository {
    fun getPoles(): Flow<List<Pole>>
    fun getComplaints(): Flow<List<Complaint>>
    suspend fun reportIssue(poleId: String, issueType: String): Complaint
    suspend fun updateComplaintStatus(complaint: Complaint, newStatus: com.example.grameenlight.model.ComplaintStatus)
}

class RoomPoleRepository(private val dao: AppDao) : PoleRepository {

    init {
        // Seed initial data if empty
        CoroutineScope(Dispatchers.IO).launch {
            dao.insertPoles(
                listOf(
                    Pole("P-101", 28.7041, 77.1025, PoleStatus.WORKING),
                    Pole("P-102", 28.7045, 77.1030, PoleStatus.FUSED),
                    Pole("P-103", 28.7050, 77.1035, PoleStatus.DAYTIME_ON),
                    Pole("P-104", 28.7055, 77.1040, PoleStatus.WORKING),
                    Pole("P-105", 28.7060, 77.1045, PoleStatus.WORKING),
                    Pole("P-106", 28.7065, 77.1050, PoleStatus.FUSED),
                )
            )
        }
    }

    override fun getPoles(): Flow<List<Pole>> = dao.getAllPoles()

    override fun getComplaints(): Flow<List<Complaint>> = dao.getAllComplaints()

    override suspend fun reportIssue(poleId: String, issueType: String): Complaint {
        val newComplaint = Complaint(
            complaintId = "CMP-${System.currentTimeMillis().toString().takeLast(6)}",
            poleId = poleId,
            issueType = issueType,
            status = com.example.grameenlight.model.ComplaintStatus.PENDING,
            timestamp = System.currentTimeMillis()
        )
        
        dao.insertComplaint(newComplaint)
        
        // Update pole status based on issue type
        val pole = dao.getPoleById(poleId)
        if (pole != null) {
            val newStatus = when (issueType) {
                "Fused" -> PoleStatus.FUSED
                "ON in daytime" -> PoleStatus.DAYTIME_ON
                else -> pole.status
            }
            dao.updatePole(pole.copy(status = newStatus))
        }

        return newComplaint
    }

    override suspend fun updateComplaintStatus(complaint: Complaint, newStatus: com.example.grameenlight.model.ComplaintStatus) {
        val updatedComplaint = complaint.copy(status = newStatus)
        dao.updateComplaint(updatedComplaint)
        
        // If status is FIXED, we might want to change the pole back to WORKING
        if (newStatus == com.example.grameenlight.model.ComplaintStatus.FIXED) {
            val pole = dao.getPoleById(complaint.poleId)
            if (pole != null) {
                dao.updatePole(pole.copy(status = PoleStatus.WORKING))
            }
        }
    }
}
