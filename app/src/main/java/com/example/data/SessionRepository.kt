package com.example.data

import kotlinx.coroutines.flow.Flow

class SessionRepository(private val sessionDao: SessionDao) {
    val allSessions: Flow<List<SessionEntity>> = sessionDao.getAllSessions()

    fun getSessionById(id: Int): Flow<SessionEntity?> {
        return sessionDao.getSessionById(id)
    }

    suspend fun insertSession(session: SessionEntity): Long {
        return sessionDao.insertSession(session)
    }

    suspend fun deleteSessionById(id: Int) {
        sessionDao.deleteSessionById(id)
    }

    suspend fun clearAll() {
        sessionDao.clearAll()
    }
}
