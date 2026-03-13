package com.mitch.template.data

interface CloudSyncService {
    suspend fun backupCallLogs(): Boolean
    suspend fun backupRecordings(): Boolean
    suspend fun restoreContacts(): Boolean
}

class DisabledCloudSyncService : CloudSyncService {
    override suspend fun backupCallLogs(): Boolean = false
    override suspend fun backupRecordings(): Boolean = false
    override suspend fun restoreContacts(): Boolean = false
}
