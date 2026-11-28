package com.originislandmimic

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = IslandPublisher.controls ?: return
        when (intent.action) {
            IslandPublisher.A_PREV -> c.prev()
            IslandPublisher.A_NEXT -> c.next()
            IslandPublisher.A_TOGGLE -> MimicListenerService.instance?.toggle()
        }
    }
}
