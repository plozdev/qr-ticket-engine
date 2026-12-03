package com.ticketapp.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ticketapp.core.security.EnableScreenSecurityAndBrightness
import com.ticketapp.data.model.TicketDto
import com.ticketapp.ui.attendee.AttendeeTicketViewModel
import com.ticketapp.ui.attendee.QrUiState
import com.ticketapp.ui.attendee.TicketListUiState
import com.ticketapp.ui.theme.AlertDark
import com.ticketapp.ui.theme.AlertRed
import com.ticketapp.ui.theme.DarkBackground
import com.ticketapp.ui.theme.DarkBorder
import com.ticketapp.ui.theme.DarkSurface
import com.ticketapp.ui.theme.DarkSurfaceVariant
import com.ticketapp.ui.theme.MomoDark
import com.ticketapp.ui.theme.MomoLight
import com.ticketapp.ui.theme.MomoPrimary
import com.ticketapp.ui.theme.SuccessDark
import com.ticketapp.ui.theme.SuccessGreen
import com.ticketapp.ui.theme.WarningAmber

@Composable
fun AttendeeQrScreen(
    viewModel: AttendeeTicketViewModel,
    onRefreshAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qrState by viewModel.uiState.collectAsState()
    val ticketListState by viewModel.ticketListState.collectAsState()
    val selectedTicket by viewModel.selectedTicket.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()

    if (selectedTicket == null) {
        // VIEW 1: DANH SÁCH TẤT CẢ CÁC VÉ CỦA USER
        TicketListView(
            currentUserId = currentUserId,
            availableUsers = viewModel.availableDemoUsers,
            ticketListState = ticketListState,
            onSwitchUser = { userId -> viewModel.switchUser(userId) },
            onSelectTicket = { ticket -> viewModel.selectTicket(ticket) },
            onRefresh = onRefreshAll,
            modifier = modifier
        )
    } else {
        // Xử lý nút Back của hệ thống Android: Quay lại danh sách vé
        BackHandler {
            viewModel.clearSelectedTicket()
        }

        // VIEW 2: CHI TIẾT VÉ / MÃ DYNAMIC QR (NẾU HỢP LỆ)
        TicketDetailView(
            ticket = selectedTicket!!,
            qrState = qrState,
            onBack = { viewModel.clearSelectedTicket() },
            modifier = modifier
        )
    }
}

/**
 * Màn hình danh sách vé: Hiển thị sơ lược thông tin từng vé.
 */
@Composable
private fun TicketListView(
    currentUserId: String,
    availableUsers: List<String>,
    ticketListState: TicketListUiState,
    onSwitchUser: (String) -> Unit,
    onSelectTicket: (TicketDto) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "VÉ CỦA TÔI",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Tài khoản: $currentUserId • Live Concert 2026",
                    fontSize = 12.sp,
                    color = Color.LightGray.copy(alpha = 0.8f)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkSurfaceVariant)
                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                    .clickable { onRefresh() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Làm mới ↻",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MomoLight
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Demo User Switcher
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(availableUsers) { userId ->
                val isSelected = userId == currentUserId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) MomoPrimary else DarkSurfaceVariant)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MomoLight else DarkBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSwitchUser(userId) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = userId,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else Color.LightGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Content
        when (ticketListState) {
            is TicketListUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MomoPrimary,
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Đang tải danh sách vé...",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            is TicketListUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AlertDark)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Lỗi tải vé",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AlertRed
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = ticketListState.message,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = MomoPrimary)
                            ) {
                                Text("Thử lại ↻", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            is TicketListUiState.Success -> {
                if (ticketListState.tickets.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Bạn chưa có vé nào trong hệ thống.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ticketListState.tickets) { ticket ->
                            TicketSummaryCard(
                                ticket = ticket,
                                onClick = { onSelectTicket(ticket) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Thẻ hiển thị tóm tắt vé trong danh sách.
 */
@Composable
private fun TicketSummaryCard(
    ticket: TicketDto,
    onClick: () -> Unit
) {
    val isIssued = ticket.status == "ISSUED"
    val isCheckedIn = ticket.status == "CHECKED_IN"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (isIssued) MomoPrimary.copy(alpha = 0.5f) else DarkBorder,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(18.dp)
        ) {
            // Header hàng trên: Tên sự kiện & Huy hiệu trạng thái
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LỄ HỘI ÂM NHẠC 2026",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MomoLight,
                    letterSpacing = 0.5.sp
                )

                // Huy hiệu trạng thái
                val badgeBg = when {
                    isIssued -> SuccessDark.copy(alpha = 0.25f)
                    isCheckedIn -> AlertDark.copy(alpha = 0.25f)
                    else -> Color.Gray.copy(alpha = 0.2f)
                }
                val badgeColor = when {
                    isIssued -> SuccessGreen
                    isCheckedIn -> AlertRed
                    else -> Color.LightGray
                }
                val badgeText = when {
                    isIssued -> "CÒN HIỆU LỰC"
                    isCheckedIn -> "ĐÃ QUA CỔNG"
                    else -> "ĐÃ HỦY / HẾT HẠN"
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tên khán giả
            Text(
                text = ticket.ownerName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Mã vé rút gọn
            Text(
                text = "Mã vé: ${ticket.ticketCode.toString().take(18)}...",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Thông tin cổng & thời gian nếu đã soát vé
            if (isCheckedIn) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.3f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Đã check-in: ${ticket.checkedInGateId?.let { "Cổng #$it" } ?: "Cổng soát vé"}${if (ticket.checkedInAt != null) " lúc " + ticket.checkedInAt else ""}",
                        fontSize = 11.sp,
                        color = Color(0xFFFFAB91)
                    )
                }
            } else {
                Text(
                    text = "Cổng vào: Tự do mọi cổng (GATE_A1, A2, B1, VIP)",
                    fontSize = 11.sp,
                    color = Color.LightGray.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Button Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isIssued) MomoPrimary else DarkSurfaceVariant)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isIssued) "CHẠM ĐỂ MỞ MÃ QR VÀO CỔNG ➔" else "XEM THÔNG TIN CHI TIẾT VÉ ➔",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isIssued) Color.White else Color.LightGray,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

/**
 * Màn hình chi tiết vé:
 * - Nếu vé ISSUED: Bật chế độ chống chụp màn hình, tăng sáng 100%, render Dynamic QR đếm ngược 30s.
 * - Nếu vé hết hạn / CHECKED_IN: Chỉ hiển thị đầy đủ thông tin vé (không hiện mã QR).
 */
@Composable
private fun TicketDetailView(
    ticket: TicketDto,
    qrState: QrUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isIssued = ticket.status == "ISSUED"

    // Chỉ bật bảo mật màn hình & tăng sáng tối đa khi vé còn hiệu lực để quét QR
    if (isIssued) {
        EnableScreenSecurityAndBrightness()
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Navigation Bar với nút Quay lại
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "← Danh sách vé",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = if (isIssued) "MÃ VÉ VÀO CỔNG" else "CHI TIẾT VÉ",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isIssued) {
            // TRƯỜNG HỢP 1: VÉ HỢP LỆ -> HIỂN THỊ DYNAMIC QR CONCERT PASS
            ConcertPassCard(
                ticket = ticket,
                qrState = qrState,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Security Badge Footer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SuccessGreen)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Bảo mật Dynamic TOTP • Chống chụp màn hình",
                    fontSize = 11.sp,
                    color = Color.LightGray
                )
            }
        } else {
            // TRƯỜNG HỢP 2: VÉ HẾT HẠN / ĐÃ QUA CỔNG -> CHỈ SHOW THÔNG TIN VÉ (KHÔNG SHOW QR)
            ExpiredTicketDetailCard(
                ticket = ticket,
                onBack = onBack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Thẻ hiển thị mã Dynamic QR cho vé hợp lệ.
 */
@Composable
private fun ConcertPassCard(
    ticket: TicketDto,
    qrState: QrUiState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, DarkBorder, RoundedCornerShape(24.dp))
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ticket Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1A29))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VÉ VÀO CỔNG CHÍNH THỨC",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = MomoLight,
                        letterSpacing = 0.5.sp
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SuccessDark.copy(alpha = 0.25f))
                            .border(1.dp, SuccessGreen, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "HỢP LỆ",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Khán giả: ${ticket.ownerName}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Mã vé: ${ticket.ticketCode}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Gray
                )
                Text(
                    text = "Cổng vào: Tự do mọi cổng (GATE_A1, A2, B1, VIP)",
                    fontSize = 11.sp,
                    color = Color.LightGray.copy(alpha = 0.8f)
                )
            }

            // Perforation Dashed Divider
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f), 0f)
                drawLine(
                    color = DarkBorder,
                    start = Offset(0f, size.height / 2),
                    end = Offset(size.width, size.height / 2),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = pathEffect
                )
            }

            // QR Content Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (qrState) {
                    is QrUiState.Idle -> {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "Đang chuẩn bị mã vé...", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                    is QrUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(48.dp),
                                color = MomoPrimary,
                                strokeWidth = 3.dp
                            )
                        }
                    }
                    is QrUiState.Success -> {
                        // High-contrast QR Container (Pure white background)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrState.qrBitmap.asImageBitmap(),
                                contentDescription = "Mã QR Vé",
                                modifier = Modifier.size(230.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Spaced TOTP Monospace Code
                        Text(
                            text = formatTotpCode(qrState.totpCode),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            letterSpacing = 4.sp
                        )
                        Text(
                            text = "MÃ XÁC THỰC TOTP (RFC 6238)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.LightGray.copy(alpha = 0.8f),
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Smooth Countdown Progress Bar
                        val progress = qrState.remainingSeconds.toFloat() / 30f
                        val progressColor = when {
                            qrState.remainingSeconds <= 5 -> AlertRed
                            qrState.remainingSeconds <= 10 -> WarningAmber
                            else -> MomoLight
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = progressColor,
                            trackColor = Color.White.copy(alpha = 0.1f)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Tự động đổi mới sau ${qrState.remainingSeconds} giây",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.LightGray
                        )
                    }
                    is QrUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF2B0C13))
                                .border(1.dp, AlertDark, RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Không thể tải mã QR",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AlertRed
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = qrState.message,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Thẻ hiển thị thông tin cho vé hết hạn / đã qua cổng:
 * Không hiển thị mã QR, chỉ hiện chi tiết thông tin vé và nhật ký soát vé.
 */
@Composable
private fun ExpiredTicketDetailCard(
    ticket: TicketDto,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCheckedIn = ticket.status == "CHECKED_IN"

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, AlertDark.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon trạng thái đã dùng / hết hạn
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AlertDark.copy(alpha = 0.2f))
                    .border(2.dp, AlertRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isCheckedIn) "✓" else "✕",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = AlertRed
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isCheckedIn) "VÉ ĐÃ SỬ DỤNG QUA CỔNG" else "VÉ ĐÃ HẾT HẠN / ĐÃ HỦY",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AlertRed,
                letterSpacing = 0.5.sp
            )

            Text(
                text = "Mã QR vào cổng không còn khả dụng cho vé này",
                fontSize = 12.sp,
                color = Color.LightGray.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Bảng chi tiết thông tin vé
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TicketInfoRow(label = "Sự kiện", value = "LỄ HỘI ÂM NHẠC 2026")
                TicketInfoRow(label = "Khán giả", value = ticket.ownerName)
                TicketInfoRow(label = "ID vé", value = "#${ticket.id}")
                TicketInfoRow(label = "Mã vé (UUID)", value = ticket.ticketCode.toString(), isMonospace = true)
                TicketInfoRow(
                    label = "Trạng thái",
                    value = if (isCheckedIn) "ĐÃ QUA CỔNG (CHECKED_IN)" else ticket.status,
                    valueColor = AlertRed
                )
                if (ticket.checkedInGateId != null) {
                    TicketInfoRow(label = "Cổng đã vào", value = "Cổng #${ticket.checkedInGateId}")
                }
                if (ticket.checkedInAt != null) {
                    TicketInfoRow(label = "Thời gian quét", value = ticket.checkedInAt)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Notice giải thích
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkSurfaceVariant)
                    .padding(12.dp)
            ) {
                Text(
                    text = "ℹ️ Hệ thống áp dụng cơ chế Atomic Update Concurrency: Mỗi vé chỉ được qua cổng duy nhất 1 lần. Vé đã quét sẽ được ghi nhận vào nhật ký kiểm soát và không thể tái tạo mã QR.",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
            ) {
                Text("QUAY LẠI DANH SÁCH VÉ", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TicketInfoRow(
    label: String,
    value: String,
    isMonospace: Boolean = false,
    valueColor: Color = Color.White
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.6f)
        )
    }
}

private fun formatTotpCode(code: String): String {
    return if (code.length == 6) {
        "${code.substring(0, 3)}  ${code.substring(3, 6)}"
    } else {
        code
    }
}
