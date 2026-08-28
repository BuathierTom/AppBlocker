package com.example.appblocker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appblocker.data.BlockRule
import com.example.appblocker.data.InstalledApp
import com.example.appblocker.data.InstalledApps
import com.example.appblocker.data.RulesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppBlockerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RulesRepository.get(application)

    val rules: StateFlow<List<BlockRule>> = repository.rules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _appsLoading = MutableStateFlow(true)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            _apps.value = InstalledApps.load(getApplication())
            _appsLoading.value = false
        }
    }

    fun createRule(
        packageName: String,
        appLabel: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            onCreated(repository.createRule(packageName, appLabel, startMinuteOfDay, endMinuteOfDay))
        }
    }

    fun updateSchedule(id: String, startMinuteOfDay: Int, endMinuteOfDay: Int) {
        viewModelScope.launch { repository.updateSchedule(id, startMinuteOfDay, endMinuteOfDay) }
    }

    fun setEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(id, enabled) }
    }

    fun unblock(id: String) {
        viewModelScope.launch { repository.unblockUntilEndOfWindow(id) }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch { repository.deleteRule(id) }
    }

    fun ruleFor(packageName: String): BlockRule? =
        rules.value.firstOrNull { it.packageName == packageName }
}
