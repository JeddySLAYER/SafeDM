package com.safedm.monitoring

import android.content.Context
import android.os.Build
import com.safedm.core.domain.CrashReports
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AndroidCrashReports @Inject constructor(@ApplicationContext private val context: Context) : CrashReports {
    private val file get() = File(context.filesDir, "last_crash.txt")

    override fun install() {
        val system = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { file.writeText(format(error, version(), Instant.now().toString())) }
            system?.uncaughtException(thread, error)
        }
    }

    override fun last(): String? = runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull()

    override fun clear() {
        file.delete()
    }

    private fun version() = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"

    companion object {
        private const val MAX_FRAMES = 40

        fun format(error: Throwable, version: String, at: String): String = buildString {
            appendLine("SafeDM $version, Android ${Build.VERSION.SDK_INT}, ${Build.MANUFACTURER} ${Build.MODEL}, $at")
            generateSequence(error) { it.cause }.take(4).forEach { e ->
                appendLine(e.javaClass.name)
                e.stackTrace.take(MAX_FRAMES).forEach { appendLine("  at $it") }
            }
        }
    }
}
