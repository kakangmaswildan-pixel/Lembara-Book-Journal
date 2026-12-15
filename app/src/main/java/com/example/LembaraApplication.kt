package com.example

import android.app.Application
import com.example.data.local.database.LembaraDatabase
import com.example.data.local.datastore.SessionPreferences
import com.example.data.remote.AuthGateway
import com.example.data.remote.CredentialManagerGoogleSignInClient
import com.example.data.remote.FirebaseAuthGateway
import com.example.data.remote.GoogleSignInClient
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.ReadingSessionRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.UserRepository
import com.example.notifications.ReadingReminderScheduler
import com.example.notifications.WorkManagerReadingReminderScheduler

open class LembaraApplication : Application() {

    val database: LembaraDatabase by lazy {
        LembaraDatabase.getInstance(this)
    }

    val sessionPreferences: SessionPreferences by lazy {
        SessionPreferences(this)
    }

    open val authGateway: AuthGateway by lazy {
        FirebaseAuthGateway(this)
    }

    open val googleSignInClient: GoogleSignInClient by lazy {
        CredentialManagerGoogleSignInClient()
    }

    open val readingReminderScheduler: ReadingReminderScheduler by lazy {
        WorkManagerReadingReminderScheduler(this)
    }

    val userRepository: UserRepository by lazy {
        UserRepository(
            userProfileDao = database.userProfileDao(),
            userSettingsDao = database.userSettingsDao(),
            categoryDao = database.categoryDao()
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            authGateway = authGateway,
            sessionPreferences = sessionPreferences,
            userRepository = userRepository,
            onClearCredentials = { googleSignInClient.clearCredentialState(this) }
        )
    }

    val bookRepository: BookRepository by lazy {
        BookRepository(database.bookDao())
    }

    val journalRepository: JournalRepository by lazy {
        JournalRepository(database.journalEntryDao())
    }

    val readingSessionRepository: ReadingSessionRepository by lazy {
        ReadingSessionRepository(
            database = database,
            readingSessionDao = database.readingSessionDao(),
            bookDao = database.bookDao()
        )
    }

    val reminderRepository: ReminderRepository by lazy {
        ReminderRepository(database.reminderDao())
    }
}
