package com.armmc.app

import android.util.Log

class PumpkinServer {
    companion object {
        var isLibraryLoaded = false
        init {
            try {
                System.loadLibrary("pumpkin")
                isLibraryLoaded = true
                Log.d("PumpkinServer", "libpumpkin.so loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                Log.e("PumpkinServer", "Failed to load libpumpkin.so", e)
            }
        }
    }

    external fun executeCommand(command: String): Boolean
    
    external fun startServer(
        path: String, ip: String, port: Int, viewDistance: Int,
        simulationDistance: Int, maxPlayers: Int, seed: String, motd: String,
        defaultDifficulty: String, defaultGamemode: String, onlineMode: Boolean,
        hardcore: Boolean, whiteList: Boolean, enforceWhitelist: Boolean, whitelistEntries: String
    )
    
    external fun stopServer()
}
