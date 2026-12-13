package com.roadwatch.nativeapp.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.DocumentSnapshot
import com.roadwatch.nativeapp.data.model.FilterState
import com.roadwatch.nativeapp.data.model.Report
import com.roadwatch.nativeapp.data.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: ReportRepository
) : ViewModel() {

    private val _reports = MutableStateFlow<List<Report>>(emptyList())
    val reports: StateFlow<List<Report>> = _reports.asStateFlow()

    private val _filters = MutableStateFlow(FilterState())
    val filters: StateFlow<FilterState> = _filters.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    val totalCount: StateFlow<Int> = _reports.map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)
        
    val criticalCount: StateFlow<Int> = _reports.map { list -> list.count { it.severity.lowercase() == "critical" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)
        
    val resolvedCount: StateFlow<Int> = _reports.map { list -> list.count { it.status.lowercase() == "resolved" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)
        
    val pendingCount: StateFlow<Int> = _reports.map { list -> list.count { it.status.lowercase() == "pending" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    private var lastDocument: DocumentSnapshot? = null
    private var hasMoreData = true
    private val pageSize = 50L

    init {
        loadReports(reset = true)
    }

    fun applyFilters(newFilters: FilterState) {
        _filters.value = newFilters
        loadReports(reset = true)
    }

    fun loadMore() {
        if (!hasMoreData || _isLoading.value) return
        loadReports(reset = false)
    }

    private fun loadReports(reset: Boolean) {
        if (reset) {
            _reports.value = emptyList()
            lastDocument = null
            hasMoreData = true
        }

        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.getReports(_filters.value, pageSize, lastDocument)
            
            if (result.isSuccess) {
                val (newReports, nextDoc) = result.getOrNull()!!
                _reports.value = if (reset) newReports else _reports.value + newReports
                lastDocument = nextDoc
                hasMoreData = newReports.size.toLong() == pageSize
            } else {
                hasMoreData = false
            }
            _isLoading.value = false
        }
    }

    fun upvoteReport(reportId: String) {
        viewModelScope.launch {
            repository.upvoteReport(reportId)
            // Optimistic update locally
            val updatedList = _reports.value.map {
                if (it.id == reportId) it.copy(upvotes = it.upvotes + 1) else it
            }
            _reports.value = updatedList
        }
    }
}
