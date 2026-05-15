package com.example.grameenlight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grameenlight.data.PoleRepository
import com.example.grameenlight.model.Complaint
import com.example.grameenlight.model.Pole
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: PoleRepository
) : ViewModel() {

    val poles: StateFlow<List<Pole>> = repository.getPoles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val complaints: StateFlow<List<Complaint>> = repository.getComplaints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val energySavedKwh: StateFlow<Int> = repository.getComplaints()
        .map { list -> list.count { it.issueType == "ON in daytime" } * 5 } // 5 kWh simulated saving per report
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun reportIssue(poleId: String, issueType: String, onResult: (Complaint) -> Unit) {
        viewModelScope.launch {
            val complaint = repository.reportIssue(poleId, issueType)
            onResult(complaint)
        }
    }

    fun updateComplaintStatus(complaint: Complaint, newStatus: com.example.grameenlight.model.ComplaintStatus) {
        viewModelScope.launch {
            repository.updateComplaintStatus(complaint, newStatus)
        }
    }
}
