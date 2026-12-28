package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.domain.data.entities.NotificationEntity
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val commonRepository: CommonRepository,
    private val dataStoreManager: DataStoreManager,
) : BaseViewModel() {
    companion object {
        private const val LAST_SEEN_NOTIFICATION_ID = "earix_last_seen_notification_id"
    }

    private val _listNotification = MutableStateFlow<List<NotificationEntity>?>(null)
    val listNotification: StateFlow<List<NotificationEntity>?> = _listNotification

    private val _hasUnreadNotifications = MutableStateFlow(false)
    val hasUnreadNotifications: StateFlow<Boolean> = _hasUnreadNotifications

    init {
        viewModelScope.launch {
            combine(
                commonRepository.getAllNotifications(),
                dataStoreManager.getString(LAST_SEEN_NOTIFICATION_ID),
            ) { notificationEntities, lastSeenValue ->
                val sorted = notificationEntities?.sortedByDescending { it.time }
                sorted to (lastSeenValue?.toLongOrNull() ?: 0L)
            }.collect { (sorted, lastSeenId) ->
                _listNotification.value = sorted
                _hasUnreadNotifications.value =
                    sorted?.any { it.id > lastSeenId } == true
            }
        }
    }

    /** Marks the notifications currently stored as read when the user opens the inbox. */
    suspend fun markNotificationsRead() {
        val notifications = listNotification.value ?: listNotification.first { it != null }.orEmpty()
        val newestId = notifications.maxOfOrNull { it.id } ?: return
        dataStoreManager.putString(LAST_SEEN_NOTIFICATION_ID, newestId.toString())
        _hasUnreadNotifications.value = false
    }
}
