package com.chahd.blocnotes

import android.app.Application
import com.chahd.blocnotes.di.AppContainer

class BlocNotesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
