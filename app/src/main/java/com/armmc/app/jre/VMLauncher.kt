package com.armmc.app.jre

import android.util.Log

class VMLauncher {
    companion object {
        init {
            try {
                System.loadLibrary("jrelauncher")
                Log.d("VMLauncher", "libjrelauncher.so loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                Log.e("VMLauncher", "Failed to load libjrelauncher.so", e)
            }
        }
    }

    external fun nativeLaunchJvm(args: Array<String>, jreDir: String, workingDir: String): Int
    external fun nativeSetBigCoreAffinity(): Int
    external fun nativeSetExecutable(path: String): Boolean
    external fun nativeSetupPipes(): Int
    external fun nativeWriteStdin(command: String)
}
