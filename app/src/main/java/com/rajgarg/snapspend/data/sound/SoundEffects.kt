package com.rajgarg.snapspend.data.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class Sound(@RawRes val resId: Int) {
    SAVED(R.raw.sound_saved),
    SCAN_DONE(R.raw.sound_scan_done),
    DELETED(R.raw.sound_deleted)
}

@Singleton
class SoundEffects @Inject constructor(
    @ApplicationContext context: Context,
    settingsRepository: SettingsRepository
) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    // load() is asynchronous; the ids are ready long before the first tap.
    private val soundIds: Map<Sound, Int> =
        Sound.entries.associateWith { sound -> soundPool.load(context, sound.resId, 1) }

    @Volatile
    private var enabled = false

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            settingsRepository.settings.collect { enabled = it.soundEnabled }
        }
    }

    /** Plays only if the user has turned sound effects on. */
    fun play(sound: Sound) {
        if (enabled) playNow(sound)
    }

    /** Plays regardless of the setting (used right after the user switches sounds on). */
    fun playNow(sound: Sound) {
        val id = soundIds[sound] ?: return
        soundPool.play(id, VOLUME, VOLUME, 1, 0, 1f)
    }

    private companion object {
        const val VOLUME = 0.7f
    }
}