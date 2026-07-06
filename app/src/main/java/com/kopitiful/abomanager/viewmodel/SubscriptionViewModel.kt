package com.kopitiful.abomanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kopitiful.abomanager.data.SubscriptionDatabase
import com.kopitiful.abomanager.data.SubscriptionEntity
import com.kopitiful.abomanager.notifications.cancelAlarms
import com.kopitiful.abomanager.notifications.scheduleAlarms
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SubscriptionViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = SubscriptionDatabase.getDatabase(app).subscriptionDao()

    val subscriptions = dao.getAllActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(sub: SubscriptionEntity) = viewModelScope.launch {
        val id = dao.insert(sub)
        scheduleAlarms(getApplication(), sub.copy(id = id))
    }

    fun update(sub: SubscriptionEntity) = viewModelScope.launch {
        val old = dao.getById(sub.id)
        val updated = if (old != null && old.price != sub.price) {
            // Preis hat sich geändert → alten Preis in Historie schreiben
            val history = JSONArray(old.priceHistoryJson)
            history.put(JSONObject().apply {
                put("ts", System.currentTimeMillis())
                put("price", old.price)
            })
            sub.copy(priceHistoryJson = history.toString())
        } else sub

        cancelAlarms(getApplication(), updated)
        dao.update(updated)
        scheduleAlarms(getApplication(), updated)
    }

    fun delete(sub: SubscriptionEntity) = viewModelScope.launch {
        cancelAlarms(getApplication(), sub)
        dao.delete(sub)
    }

    fun togglePause(sub: SubscriptionEntity) = viewModelScope.launch {
        if (sub.isPaused) {
            dao.update(sub.copy(isPaused = false))
            scheduleAlarms(getApplication(), sub.copy(isPaused = false))
        } else {
            cancelAlarms(getApplication(), sub)
            dao.update(sub.copy(isPaused = true))
        }
    }

    fun addAll(subs: List<SubscriptionEntity>) = viewModelScope.launch {
        subs.forEach { sub ->
            val id = dao.insert(sub)
            scheduleAlarms(getApplication(), sub.copy(id = id))
        }
    }
}
