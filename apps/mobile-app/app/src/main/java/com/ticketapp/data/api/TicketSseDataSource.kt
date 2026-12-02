package com.ticketapp.data.api

import android.util.Log
import com.google.gson.Gson
import com.ticketapp.data.model.TicketCheckedInEventDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import kotlin.time.Duration.Companion.seconds

class TicketSseDataSource(
    private val eventSourceFactory: EventSource.Factory,
    private val gson: Gson
) {
    fun observeUserTicketEvents(userId: String): Flow<TicketCheckedInEventDto> = flow {
        while (true) {
            try {
                openSingleStream(userId).collect { event ->
                    emit(event)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "SSE stream interrupted for userId=$userId, reconnecting...", t)
            }
            delay(RECONNECT_DELAY)
        }
    }

    private fun openSingleStream(userId: String): Flow<TicketCheckedInEventDto> = callbackFlow {
        val request = Request.Builder()
            .url(RetrofitClient.ticketEventsUrl(userId))
            .header("Accept", "text/event-stream")
            .build()

        val listener = object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: Response) {
                Log.d(TAG, "SSE connected for userId=$userId")
            }

            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                if (type == EVENT_TICKET_CHECKED_IN) {
                    runCatching {
                        gson.fromJson(data, TicketCheckedInEventDto::class.java)
                    }.onSuccess { parsed ->
                        trySend(parsed)
                    }.onFailure { error ->
                        Log.e(TAG, "Failed to parse SSE payload: $data", error)
                    }
                }
            }

            override fun onClosed(eventSource: EventSource) {
                Log.d(TAG, "SSE closed for userId=$userId")
                close()
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                Log.w(TAG, "SSE failure for userId=$userId (code=${response?.code})", t)
                close(t ?: IllegalStateException("SSE connection failed (HTTP ${response?.code})"))
            }
        }

        val eventSource = eventSourceFactory.newEventSource(request, listener)
        awaitClose {
            eventSource.cancel()
        }
    }

    private companion object {
        const val TAG = "TicketSseDataSource"
        const val EVENT_TICKET_CHECKED_IN = "ticket-checked-in"
        val RECONNECT_DELAY = 3.seconds
    }
}
