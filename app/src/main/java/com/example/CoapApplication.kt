package com.example

import android.app.Application
import android.util.Log
import com.example.ai.FirebaseBootstrap
import com.example.ai.FirebaseInitStatus

private const val TAG = "CoapApplication"

/**
 * Application entry point for COAP | DA’AWATUL-RUSUL.
 *
 * Ensures FirebaseApp is initialized safely and idempotently before any Firebase
 * service is accessed. App Check stays in MainActivity.onCreate(savedInstanceState)
 * so launch Intent extras (debug token) are always inspected before configuring App Check.
 */
class CoapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        when (val status = FirebaseBootstrap.ensureInitialized(this)) {
            is FirebaseInitStatus.Initialized -> {
                Log.d(TAG, "Firebase initialized in Application lifecycle.")
            }
            else -> {
                Log.w(TAG, "Continuing in offline-first mode; Firebase status=$status")
            }
        }
    }
}
