package ru.ytkab0bp.slicebeam.iroh

import android.app.Service
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import android.util.Log

/**
 * Background Service for handling P2P connections to provisioned printers.
 */
class IrohP2PService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onBind(intent: Intent?): IBinder? {
        return null // Not bound, started as a background service
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pubKey = intent?.getStringExtra("PRINTER_PUB_KEY") ?: return START_NOT_STICKY

        serviceScope.launch {
            connectToPrinter(pubKey)
        }

        return START_STICKY
    }

    private suspend fun connectToPrinter(pubKey: String) {
        Log.i("IrohP2PService", "Initializing local node and dialing $pubKey")

        try {
            // [Pseudo-code] Initialize native Iroh node here
            // val node = IrohNode.start()
            // val connection = node.dial(pubKey)

            Log.i("IrohP2PService", "Encrypted QUIC tunnel established to $pubKey")

            // Initialize Concurrent Streams
            // Launch Stream Channel 0: TCP Forwarding (Port 8899/7125)
            launch {
                handleTcpForwardingStream()
            }

            // Launch Stream Channel 1: JSON Telemetry Logging
            launch {
                handleTelemetryStream()
            }
        } catch (e: Exception) {
            Log.e("IrohP2PService", "Failed to connect to printer $pubKey", e)
        }
    }

    private suspend fun handleTcpForwardingStream() {
        Log.i("IrohP2PService", "Starting Stream Channel 0: TCP Port Forwarding")
        // [Pseudo-code]
        // val stream0 = connection.openStream()
        // val localSocket = ServerSocket(8899).accept()
        // forwardData(localSocket, stream0)
    }

    private suspend fun handleTelemetryStream() {
        Log.i("IrohP2PService", "Starting Stream Channel 1: JSON Telemetry")
        // [Pseudo-code]
        // val stream1 = connection.openStream()
        // while (isActive) {
        //     val jsonString = stream1.readString()
        //     broadcastTelemetryUpdate(jsonString)
        // }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        Log.i("IrohP2PService", "P2P Service Destroyed")
    }
}
