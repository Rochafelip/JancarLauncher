package com.rocha.jancarlauncher.boot

import android.app.Application
import android.content.Intent
import android.util.Log
import com.rocha.jancarlauncher.BuildConfig
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.MainActivity
import com.rocha.jancarlauncher.overlay.AaGuard

/**
 * Se o launcher cair, registra e reabre a Home (no máximo 3 vezes por minuto, ver [RestartPolicy]).
 * O handler anterior continua sendo chamado para o processo terminar normalmente.
 */
object CrashRestarter {
    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        val policy = RestartPolicy(SharedPrefsRestartLog(app))
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                Log.e("JancarCrash", "crash em ${thread.name}", error)
                // Grava antes de reabrir: o ADB sem fio cai muito, então o relatório fica no aparelho (Ajustes).
                (app as? JancarApp)?.let {
                    runCatching { it.crashes.write(System.currentTimeMillis(), BuildConfig.VERSION_NAME, error, it.log.lines()) }
                }
                val front = (app as? JancarApp)?.autoOverlay?.foregroundPackage
                if (AaGuard.isProjection(front)) {
                    Log.w("JancarCrash", "crash com o Android Auto na frente: Home não reaberta")
                    (app as? JancarApp)?.log?.add("aa", "crash com o AA na frente: Home não reaberta")
                } else if (AaGuard.shouldReopenAfterCrash(front, policy, System.currentTimeMillis())) {
                    Log.w("JancarCrash", "reinício automático autorizado")
                    app.startActivity(
                        Intent(app, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                    )
                } else {
                    Log.w("JancarCrash", "reinício automático NEGADO (limite de 3 por minuto)")
                }
            } catch (e: RuntimeException) {
                // nunca deixar o tratamento do crash gerar outro crash
            } finally {
                previous?.uncaughtException(thread, error)
            }
        }
    }
}
