package com.frostysys.studio

import android.app.Application
import com.frostysys.studio.ai.FreeAiReliabilityRouter

class StudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FreeAiReliabilityRouter.preWarmCatalogs(this)
    }
}
