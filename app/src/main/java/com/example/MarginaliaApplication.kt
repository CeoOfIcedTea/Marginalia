package com.example

import android.app.Application
import com.example.audio.AmbientAudioEngine
import com.example.audio.MediaSessionMonitor
import com.example.data.local.MarginaliaDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.scanner.LibraryRepository

class MarginaliaApplication : Application() {

    lateinit var database: MarginaliaDatabase
        private set

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var libraryRepository: LibraryRepository
        private set

    lateinit var ambientAudioEngine: AmbientAudioEngine
        private set

    lateinit var mediaSessionMonitor: MediaSessionMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        database = MarginaliaDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        libraryRepository = LibraryRepository(
            context = this,
            bookDao = database.bookDao(),
            categoryDao = database.categoryDao(),
            noteDao = database.noteDao()
        )
        ambientAudioEngine = AmbientAudioEngine(this)
        mediaSessionMonitor = MediaSessionMonitor(this)
    }
}
