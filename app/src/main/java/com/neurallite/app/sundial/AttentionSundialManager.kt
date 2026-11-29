package com.neurallite.app.sundial

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.neurallite.app.server.NeuralliteServerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Crash-safe coordinator for the Attention Sundial dynamic launcher icon.
 *
 * Guarantees:
 * 1. Never toggles `<activity-alias>` components while the app is in the foreground.
 * 2. Performs a no-op if the desired alias is already the sole enabled alias.
 * 3. Always enables the new alias before disabling old ones with [PackageManager.DONT_KILL_APP].
 */
object AttentionSundialManager {

    private const val TAG = "AttentionSundial"
    const val KEY_DYNAMIC_ICON_ENABLED = "dynamicIconEnabled"
    const val WORK_NAME = "attention_sundial_sync"

    private val initialized = AtomicBoolean(false)
    private val isAppInForeground = AtomicBoolean(false)
    private val syncMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(application: Application) {
        if (!initialized.compareAndSet(false, true)) return

        val registerObserver = Runnable {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    isAppInForeground.set(true)
                }

                override fun onStop(owner: LifecycleOwner) {
                    isAppInForeground.set(false)
                    scope.launch {
                        syncIconIfBackgrounded(application.applicationContext)
                    }
                }
            })
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            registerObserver.run()
        } else {
            Handler(Looper.getMainLooper()).post(registerObserver)
        }

        syncWorkSchedule(application.applicationContext, isDynamicIconEnabled(application.applicationContext))
    }

    fun isDynamicIconEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            NeuralliteServerService.CONFIG_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        return prefs.getBoolean(KEY_DYNAMIC_ICON_ENABLED, true)
    }

    fun setDynamicIconEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(
            NeuralliteServerService.CONFIG_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putBoolean(KEY_DYNAMIC_ICON_ENABLED, enabled).apply()
        syncWorkSchedule(context.applicationContext, enabled)
    }

    fun syncWorkSchedule(context: Context, enabled: Boolean) {
        runCatching {
            val workManager = WorkManager.getInstance(context)
            if (enabled) {
                val request = PeriodicWorkRequestBuilder<AttentionSundialWorker>(
                    1,
                    TimeUnit.HOURS
                ).build()
                workManager.enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } else {
                workManager.cancelUniqueWork(WORK_NAME)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to update WorkManager schedule", err)
        }
    }

    suspend fun syncIconIfBackgrounded(
        context: Context,
        nowProvider: () -> LocalTime = { LocalTime.now() },
    ): Boolean = syncMutex.withLock {
        if (isForegroundActive()) {
            Log.d(TAG, "Skipping icon switch while app is in foreground")
            return false
        }

        val targetPhase = if (isDynamicIconEnabled(context)) {
            SundialPhase.forTime(nowProvider())
        } else {
            SundialPhase.MIDDAY
        }

        applyPhase(context, targetPhase)
    }

    internal interface AliasGateway {
        fun isEnabled(phase: SundialPhase): Boolean
        fun setEnabled(phase: SundialPhase, enabled: Boolean)
    }

    internal fun applyPhaseWithGateway(targetPhase: SundialPhase, gateway: AliasGateway): Boolean {
        val targetAlreadyEnabled = gateway.isEnabled(targetPhase)
        val enabledOthers = SundialPhase.entries.filter { it != targetPhase && gateway.isEnabled(it) }

        if (targetAlreadyEnabled && enabledOthers.isEmpty()) {
            return false
        }

        // Safe order: always enable the new alias before disabling old ones.
        if (!targetAlreadyEnabled) {
            gateway.setEnabled(targetPhase, true)
        }
        enabledOthers.forEach { other ->
            gateway.setEnabled(other, false)
        }
        return true
    }

    private fun applyPhase(context: Context, targetPhase: SundialPhase): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        return runCatching {
            applyPhaseWithGateway(
                targetPhase = targetPhase,
                gateway = object : AliasGateway {
                    override fun isEnabled(phase: SundialPhase): Boolean {
                        val component = ComponentName(pkg, "$pkg${phase.aliasSimpleName}")
                        return when (pm.getComponentEnabledSetting(component)) {
                            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                            else -> phase.defaultEnabledInManifest
                        }
                    }

                    override fun setEnabled(phase: SundialPhase, enabled: Boolean) {
                        val component = ComponentName(pkg, "$pkg${phase.aliasSimpleName}")
                        val state = if (enabled) {
                            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        } else {
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                        }
                        pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
                    }
                }
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed to update activity-alias for phase=$targetPhase", err)
        }.getOrDefault(false)
    }

    private suspend fun isForegroundActive(): Boolean {
        if (isAppInForeground.get()) return true
        return runCatching {
            withContext(Dispatchers.Main.immediate) {
                ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            }
        }.getOrDefault(false)
    }
}
