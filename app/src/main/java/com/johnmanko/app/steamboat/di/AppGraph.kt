package com.johnmanko.app.steamboat.di

import android.content.Context
import com.johnmanko.app.steamboat.data.contacts.ContactSync
import com.johnmanko.app.steamboat.data.db.SteamboatDatabase
import com.johnmanko.app.steamboat.data.links.LinkPreviewClient
import com.johnmanko.app.steamboat.data.links.LinkPreviewStore
import kotlinx.coroutines.flow.first
import com.johnmanko.app.steamboat.data.prefs.LinkPreviewPreferences
import com.johnmanko.app.steamboat.data.prefs.GlassLookPreferences
import com.johnmanko.app.steamboat.data.prefs.MenuBarPreferences
import com.johnmanko.app.steamboat.data.prefs.LocationPreferences
import com.johnmanko.app.steamboat.data.prefs.NotificationPreferences
import com.johnmanko.app.steamboat.data.prefs.QuickReplies
import com.johnmanko.app.steamboat.data.prefs.ThemePreferences
import com.johnmanko.app.steamboat.data.prefs.WatermarkPreferences
import com.johnmanko.app.steamboat.data.themes.ThemeDatabase
import com.johnmanko.app.steamboat.data.themes.ThemeLibrary
import com.johnmanko.app.steamboat.data.repo.MessageStore
import com.johnmanko.app.steamboat.data.repo.MessagingRepository
import com.johnmanko.app.steamboat.data.sample.SampleInbox
import com.johnmanko.app.steamboat.data.sms.AttachmentStore
import com.johnmanko.app.steamboat.data.sms.MmsSender
import com.johnmanko.app.steamboat.data.sms.RcsAvailability
import com.johnmanko.app.steamboat.data.sms.SmsImporter
import com.johnmanko.app.steamboat.data.sms.SmsSender
import com.johnmanko.app.steamboat.notify.NotificationCenter

class AppGraph(context: Context) {
    private val appContext = context.applicationContext
    private val database = SteamboatDatabase.create(appContext)
    val watermark = WatermarkPreferences(appContext)
    val themes = ThemeLibrary(
        appContext,
        ThemeDatabase.create(appContext),
        ThemePreferences(appContext),
        watermark,
    )
    val quickReplies = QuickReplies(appContext)
    val location = LocationPreferences(appContext)
    val linkPreviews = LinkPreviewPreferences(appContext)
    val linkPreviewStore = LinkPreviewStore(
        records = database.linkPreviews(),
        fetch = LinkPreviewClient()::fetch,
        age = { linkPreviews.retention.first().ageOrNull() },
    )
    val notificationSettings = NotificationPreferences(appContext)
    val menuBar = MenuBarPreferences(appContext)
    val glassLook = GlassLookPreferences(appContext)
    val navigator = OpenRequestBus()
    val notifications = NotificationCenter(appContext, notificationSettings)
    val repository: MessagingRepository

    init {
        val store = MessageStore(database)
        repository = MessagingRepository(
            context = appContext,
            store = store,
            contactSync = ContactSync(appContext),
            smsImporter = SmsImporter(appContext),
            smsSender = SmsSender(appContext),
            mmsSender = MmsSender(appContext),
            attachments = AttachmentStore(appContext),
            rcs = RcsAvailability(appContext),
            notifications = notifications,
            quickReplies = quickReplies,
            sampleInbox = SampleInbox(appContext, store),
        )
    }
}
