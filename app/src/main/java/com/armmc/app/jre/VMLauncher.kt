package com.armmc.app.jre

import android.util.Log

class VMLauncher {
    fun nativeLaunchJvm(args: Array<String>, jreDir: String, workingDir: String): Int {
        Log.d("VMLauncher", "Mock nativeLaunchJvm")
        return 0
    }
    
    fun nativeSetBigCoreAffinity(): Int {
        return 0
    }
    
    fun nativeSetExecutable(path: String): Boolean {
        return true
    }
    
    fun nativeSetupPipes(): Int {
        return 0
    }
    
    fun nativeWriteStdin(command: String) {
        Log.d("VMLauncher", "Mock write stdin: $command")
    }
}
