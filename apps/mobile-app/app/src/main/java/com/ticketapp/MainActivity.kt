package com.ticketapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ticketapp.core.qrcode.QrCodeGenerator
import com.ticketapp.data.api.RetrofitClient
import com.ticketapp.data.api.TicketSseDataSource
import com.ticketapp.data.repository.GateRepositoryImpl
import com.ticketapp.data.repository.TicketRepositoryImpl
import com.ticketapp.ui.attendee.AttendeeTicketViewModel
import com.ticketapp.ui.navigation.MainAppNavigation
import com.ticketapp.ui.scanner.GateScannerViewModel
import com.ticketapp.ui.theme.TicketAppTheme

class MainActivity : ComponentActivity() {

    private val ticketSseDataSource by lazy {
        TicketSseDataSource(RetrofitClient.sseEventSourceFactory, RetrofitClient.gson)
    }

    private val ticketRepository by lazy {
        TicketRepositoryImpl(
            ticketApi = RetrofitClient.ticketApiService,
            ticketSseDataSource = ticketSseDataSource,
            gson = RetrofitClient.gson
        )
    }

    private val gateRepository by lazy {
        GateRepositoryImpl(RetrofitClient.gateApiService, RetrofitClient.gson)
    }

    private val qrCodeGenerator by lazy {
        QrCodeGenerator()
    }

    private val attendeeViewModel: AttendeeTicketViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AttendeeTicketViewModel(ticketRepository, qrCodeGenerator) as T
            }
        }
    }

    private val scannerViewModel: GateScannerViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GateScannerViewModel(gateRepository, ticketRepository) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TicketAppTheme {
                MainAppNavigation(
                    attendeeViewModel = attendeeViewModel,
                    scannerViewModel = scannerViewModel
                )
            }
        }
    }
}
