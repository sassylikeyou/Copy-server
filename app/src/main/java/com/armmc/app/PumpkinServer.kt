package com.armmc.app

import android.util.Log

class PumpkinServer {
    companion object {
        var isLibraryLoaded = false
        init {
            try {
                // Load dependencies in order
                System.loadLibrary("c++_shared")
                System.loadLibrary("crashguard")
                System.loadLibrary("statx_shim")
                System.loadLibrary("jrelauncher")
                System.loadLibrary("pumpkin")
                isLibraryLoaded = true
                Log.d("PumpkinServer", "Native libraries loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                Log.e("PumpkinServer", "Failed to load native libraries", e)
            }
        }
    }

    external fun executeCommand(command: String): Boolean
    
    external fun startServer(
        path: String,
        ip: String,
        port: Int,
        viewDistance: Int,
        simulationDistance: Int,
        maxPlayers: Int,
        compressionThreshold: Int,
        seed: String,
        motd: String,
        difficulty: String,
        gamemode: String,
        onlineMode: Boolean,
        hardcore: Boolean,
        whiteList: Boolean,
        enforceWhitelist: Boolean,
        whitelistEntries: String
    )
    
    external fun stopServer()
}
