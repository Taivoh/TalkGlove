package com.talkglove.app

import android.app.Application
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.ConversationLog
import com.talkglove.app.data.CustomSignStore
import com.talkglove.app.data.GloveRepository
import com.talkglove.app.data.SessionRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TalkGloveApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** One glove connection for the whole app, shared by every screen. */
    val repository: GloveRepository by lazy { GloveRepository(appScope) }

    /** The last 10 minutes of frames, whatever the source, for the Review timeline. */
    val sessionRecorder: SessionRecorder by lazy { SessionRecorder(repository, appScope) }

    val calibrationStore: CalibrationStore by lazy { CalibrationStore(this) }

    /** Hand shapes people recorded and named on Calibrate. */
    val customSigns: CustomSignStore by lazy { CustomSignStore(this) }

    /** Both sides of the conversation: signed sentences and what the hearing person said. */
    val conversation: ConversationLog by lazy { ConversationLog() }

    override fun onCreate() {
        super.onCreate()
        sessionRecorder
    }
}
