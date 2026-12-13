package com.johnmanko.app.steamboat

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.StrictMode
import android.provider.Telephony
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.johnmanko.app.steamboat.di.AppGraph
import com.johnmanko.app.steamboat.notify.Notify
import com.johnmanko.app.steamboat.sms.ShareIntents
import com.johnmanko.app.steamboat.sms.SmsIntents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Pastel SMS client. Threads are stored in Room and paged, so opening a long
 * conversation does not load every message. Contacts are matched to threads by
 * phone number. Notification replies and the system RESPOND_VIA_MESSAGE action
 * both write through [com.johnmanko.app.steamboat.data.repo.MessagingRepository].
 * Texts written by another system surface are copied in when the SMS provider changes.
 */
class SteamboatApp : Application() {
    lateinit var graph: AppGraph
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var providerImport: Job? = null
    private val smsChanges = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            scheduleProviderImport()
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .penaltyLog()
                    .build(),
            )
        }
        graph = AppGraph(this)
        Log.i(TAG, "Steamboat started")
        runBlocking(Dispatchers.IO) {
            graph.themes.ensureBundledInstalled()
        }
        appScope.launch(Dispatchers.IO) {
            graph.themes.watch()
        }
        graph.notifications.ensureChannel()
        appScope.launch(Dispatchers.IO) {
            graph.linkPreviews.retention.collect { retention ->
                graph.linkPreviewStore.deleteExpired(retention.ageOrNull())
            }
        }
        appScope.launch {
            val wroteSampleContacts = graph.repository.installSampleInbox()
            val canReadContacts = ContextCompat.checkSelfPermission(
                this@SteamboatApp,
                Manifest.permission.READ_CONTACTS,
            ) == PackageManager.PERMISSION_GRANTED
            if (wroteSampleContacts || canReadContacts) {
                graph.repository.syncContacts()
            }
            graph.repository.importSms()
        }
        contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, smsChanges)
        appScope.launch(Dispatchers.IO) {
            graph.repository.restoreScheduledSends()
        }
    }

    /** Copies texts that arrived while the process was alive, including replies sent outside the app. */
    fun syncExternalMessages() {
        scheduleProviderImport()
    }

    private fun scheduleProviderImport() {
        providerImport?.cancel()
        providerImport = appScope.launch {
            delay(PROVIDER_IMPORT_DELAY_MS)
            graph.repository.importSms()
        }
    }

    private companion object {
        const val TAG = "Steamboat"
        const val PROVIDER_IMPORT_DELAY_MS = 400L
    }

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val requested = intent.getLongExtra(Notify.EXTRA_CONVERSATION_ID, -1L)
        if (requested > 0L) {
            graph.navigator.open(requested, null)
            return
        }
        val address = SmsIntents.recipient(intent)
        if (address != null) {
            val draft = SmsIntents.body(intent)
            appScope.launch {
                val id = graph.repository.openConversation(address)
                graph.navigator.open(id, draft, compose = true)
            }
            return
        }
        if (!ShareIntents.isShare(intent)) return
        appScope.launch {
            val staged = graph.repository.stageShared(intent)
            if (staged == null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SteamboatApp, R.string.file_not_supported, Toast.LENGTH_LONG).show()
                }
                return@launch
            }
            graph.navigator.stageShare(listOf(staged))
        }
    }
}
