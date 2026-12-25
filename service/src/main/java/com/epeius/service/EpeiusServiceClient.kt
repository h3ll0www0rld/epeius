package com.epeius.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class EpeiusServiceClient(private val context: Context) {

    private val _service = MutableStateFlow<IEpeiusService?>(null)
    val service: StateFlow<IEpeiusService?> = _service.asStateFlow()

    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            _service.value = IEpeiusService.Stub.asInterface(binder)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            _service.value = null
        }

        override fun onBindingDied(name: ComponentName?) {
            _service.value = null
            if (bound) {
                unbind()
                bind()
            }
        }
    }

    fun bind() {
        if (bound) return
        val intent = Intent(context, EpeiusControlService::class.java)
        bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    fun unbind() {
        if (!bound) return
        runCatching { context.unbindService(connection) }
        bound = false
        _service.value = null
    }
}
