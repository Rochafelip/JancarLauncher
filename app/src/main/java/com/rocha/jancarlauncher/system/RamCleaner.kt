package com.rocha.jancarlauncher.system

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.delay

/** Resultado da limpeza: quantos apps foram encerrados e quanta RAM livre ganhou (pode ser 0 se o Android os reabrir). */
data class CleanResult(val apps: Int, val freedMb: Int)

/**
 * Limpa a RAM sem root: pede ao Android para encerrar o processo **em segundo plano** de apps instalados pelo usuário
 * (`killBackgroundProcesses`, permissão normal). Nunca mexe em apps do sistema (Música, Rádio, Bluetooth da central),
 * no próprio launcher, no app que está na frente nem no Android Auto/CarPlay.
 */
object RamCleaner {
    /** Regra pura: quais pacotes encerrar. [apps] = (pacote, é do sistema). */
    fun targets(apps: List<Pair<String, Boolean>>, self: String, foreground: String?): List<String> =
        apps.filter { (pkg, system) ->
            !system && pkg != self && pkg != foreground && projectionLabel(pkg) == null
        }.map { it.first }.distinct()

    suspend fun clean(ctx: Context, foreground: String?): CleanResult {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        fun availMb() = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem / (1024 * 1024)
        val before = availMb()
        val apps = ctx.packageManager.getInstalledApplications(0).map {
            it.packageName to ((it.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0)
        }
        val list = targets(apps, ctx.packageName, foreground)
        list.forEach { runCatching { am.killBackgroundProcesses(it) } }
        delay(1_500)
        return CleanResult(list.size, (availMb() - before).toInt().coerceAtLeast(0))
    }
}
