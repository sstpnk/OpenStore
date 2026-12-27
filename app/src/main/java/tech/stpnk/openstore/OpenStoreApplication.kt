package tech.stpnk.openstore

import android.app.Application
import tech.stpnk.openstore.di.AppModule

class OpenStoreApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppModule.init(this)
    }
}
