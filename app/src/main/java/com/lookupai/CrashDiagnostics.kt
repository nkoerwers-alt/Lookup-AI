package com.lookupai

import android.content.Context
import android.os.Process
import java.io.File
import kotlin.system.exitProcess

/** Stores uncaught exception details locally. Reports are never uploaded. */
object CrashDiagnostics {
    private const val FILE_NAME = "lucid-crash-report.txt"
    @Volatile private var installed = false

    @Synchronized
    fun install(context: Context) {
        if (installed) return
        installed = true
        val reportFile = File(context.applicationContext.filesDir, FILE_NAME)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val writer = java.io.StringWriter()
                throwable.printStackTrace(java.io.PrintWriter(writer))
                reportFile.writeText(
                    "LUCID AI crash report\nThread: " + thread.name +
                        "\nException: " + throwable.javaClass.name +
                        "\nMessage: " + (throwable.message ?: "") +
                        "\n\n" + writer.toString()
                )
            } catch (_: Exception) {
                // Preserve the original crash handling if storage fails.
            }

            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    fun read(context: Context): String? {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        return try { if (file.exists()) file.readText().take(12000) else null }
        catch (_: Exception) { null }
    }

    fun clear(context: Context) {
        try { File(context.applicationContext.filesDir, FILE_NAME).delete() }
        catch (_: Exception) { }
    }
}
