package com.google.android.datatransport.runtime

import android.content.Context
import com.google.android.datatransport.Encoding
import com.google.android.datatransport.Event
import com.google.android.datatransport.Transformer
import com.google.android.datatransport.Transport
import com.google.android.datatransport.TransportFactory
import com.google.android.datatransport.TransportScheduleCallback

/**
 * MediaPipe reports how the app uses it to Google, through a library with these names.
 * Rep Raid promises that nothing is sent, so build.gradle.kts leaves that library out.
 * MediaPipe still calls it, and would crash without it. This copy takes the reports and drops them.
 */
object TransportRuntime {
    @JvmStatic
    fun initialize(context: Context) = Unit

    @JvmStatic
    fun getInstance(): TransportRuntime = this

    fun newFactory(destination: Destination): TransportFactory = NoTransportFactory
}

/** Where a report would go. */
interface Destination

private object NoTransportFactory : TransportFactory {
    @Deprecated("Part of the interface, but MediaPipe uses the other one.")
    override fun <T> getTransport(
        name: String,
        payloadType: Class<T>,
        payloadTransformer: Transformer<T, ByteArray>,
    ): Transport<T> = NoTransport()

    override fun <T> getTransport(
        name: String,
        payloadType: Class<T>,
        payloadEncoding: Encoding,
        payloadTransformer: Transformer<T, ByteArray>,
    ): Transport<T> = NoTransport()
}

private class NoTransport<T> : Transport<T> {
    override fun send(event: Event<T>) = Unit
    override fun schedule(event: Event<T>, callback: TransportScheduleCallback) = Unit
}
