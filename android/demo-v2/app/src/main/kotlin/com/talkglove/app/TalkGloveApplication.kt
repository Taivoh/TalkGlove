package com.talkglove.app

import android.app.Application
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.ConversationLog
import com.talkglove.app.data.GloveRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TalkGloveApplication : Application() {
    /** One glove connection for the whole app, shared by every screen. */
    val repository: GloveRepository by lazy {
        GloveRepository(CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }

    val calibrationStore: CalibrationStore by lazy { CalibrationStore(this) }

    /** Both sides of the conversation: signed sentences and what the hearing person said. */
    val conversation: ConversationLog by lazy { ConversationLog() }
}
