package com.rocha.jancarlauncher.system

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothProfile
import android.content.Context

/** Nome amigável do app de projeção que está na frente (null = nenhum). Regra pura. */
fun projectionLabel(pkg: String?): String? = when {
    pkg == null -> null
    "carplay" in pkg -> "CarPlay"
    "projection" in pkg -> "Android Auto"
    else -> null
}

/**
 * Celulares com o Bluetooth ligado agora (perfil de viva-voz). Sem permissão, sem adaptador ou sem resposta → lista
 * vazia, nunca exceção. O Android só entrega o nome do aparelho: bateria e sinal do celular não passam para a central.
 */
@SuppressLint("MissingPermission")
fun readConnectedPhones(context: Context, onResult: (List<String>) -> Unit) {
    val adapter = runCatching { BluetoothAdapter.getDefaultAdapter() }.getOrNull()
    if (adapter == null || !adapter.isEnabled) { onResult(emptyList()); return }
    val ok = runCatching {
        adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                val names = runCatching { proxy.connectedDevices.map { it.name ?: it.address } }.getOrDefault(emptyList())
                runCatching { adapter.closeProfileProxy(profile, proxy) }
                onResult(names)
            }
            override fun onServiceDisconnected(profile: Int) {}
        }, BluetoothProfile.HEADSET)
    }.getOrDefault(false)
    if (!ok) onResult(emptyList())
}
