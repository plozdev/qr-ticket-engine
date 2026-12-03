package com.ticketapp.ui.screen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ticketapp.core.camera.startCameraX
import com.ticketapp.core.util.HapticUtils
import com.ticketapp.data.model.GateDto
import com.ticketapp.ui.components.CheckInStatusBanner
import com.ticketapp.ui.components.ScannerOverlay
import com.ticketapp.ui.scanner.GateListUiState
import com.ticketapp.ui.scanner.GateScannerViewModel
import com.ticketapp.ui.scanner.ScanUiState
import com.ticketapp.ui.theme.DarkBackground
import com.ticketapp.ui.theme.DarkBorder
import com.ticketapp.ui.theme.DarkSurface
import com.ticketapp.ui.theme.MomoPrimary
import com.ticketapp.ui.theme.SuccessGreen
import com.ticketapp.ui.theme.WarningAmber

@Composable
fun GateScannerScreen(
    viewModel: GateScannerViewModel,
    modifier: Modifier = Modifier
) {
    val scanState by viewModel.scanState.collectAsState()
    val gateListState by viewModel.gateListState.collectAsState()
    val selectedGate by viewModel.selectedGate.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Tự động hỏi quyền Camera ngay khi mở màn hình máy quét nếu chưa được cấp
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Cập nhật lại trạng thái quyền & làm mới danh sách cổng mỗi khi quay lại màn hình
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.loadActiveGates(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Rung phản hồi 1 lần cho mỗi kết quả soát vé mới
    LaunchedEffect(scanState) {
        when (scanState) {
            is ScanUiState.ScanSuccess -> HapticUtils.triggerSuccess(context, view)
            is ScanUiState.ScanFailed -> HapticUtils.triggerError(context, view)
            else -> Unit
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        if (hasCameraPermission) {
            // Tầng 1: Camera PreviewView
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    startCameraX(ctx, previewView, lifecycleOwner) { rawQr ->
                        viewModel.onQrScanned(rawQr)
                    }
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Tầng 2: Khung ngắm Finder Overlay công nghệ cao
            ScannerOverlay(modifier = Modifier.fillMaxSize())
        } else {
            // Màn hình yêu cầu cấp quyền Camera
            CameraPermissionFallback(
                onRequestPermission = {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Tầng 3: Header chọn Cổng soát vé nổi (Floating Gate Selector Bar)
        GateSelectorHeader(
            gateListState = gateListState,
            selectedGate = selectedGate,
            onSelectGate = { viewModel.selectGate(it) },
            onRefresh = { viewModel.loadActiveGates(silent = false) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        )

        // Tầng 4: Modal kết quả soát vé (Xanh = Success, Đỏ = Conflict/Error)
        when (val state = scanState) {
            is ScanUiState.ReadyToScan -> {}
            is ScanUiState.CheckingIn -> {
                Card(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MomoPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Đang xác thực vé...",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            is ScanUiState.ScanSuccess -> {
                CheckInStatusBanner(
                    isSuccess = true,
                    title = "HỢP LỆ - CỔNG ĐÃ MỞ",
                    detail = "Khán giả: ${state.result.ticketOwnerName}\nVé: ${state.result.ticketCode}\nCổng: ${selectedGate?.name ?: state.result.gateId}\nThời gian: ${state.result.scanTime}",
                    onDismiss = { viewModel.resetScanner() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            is ScanUiState.ScanFailed -> {
                CheckInStatusBanner(
                    isSuccess = false,
                    title = "TỪ CHỐI QUA CỔNG!",
                    detail = state.message,
                    onDismiss = { viewModel.resetScanner() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun CameraPermissionFallback(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, DarkBorder, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "📷",
                fontSize = 40.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Cần quyền truy cập Camera",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Máy quét cổng cần sử dụng camera để đọc mã Dynamic QR từ điện thoại khán giả.",
                fontSize = 13.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MomoPrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "CẤP QUYỀN CAMERA",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Text(
                    text = "Mở Cài đặt ứng dụng",
                    fontSize = 13.sp,
                    color = Color.LightGray
                )
            }
        }
    }
}

@Composable
private fun GateSelectorHeader(
    gateListState: GateListUiState,
    selectedGate: GateDto?,
    onSelectGate: (GateDto) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0F0E14).copy(alpha = 0.88f)
        ),
        elevation = CardDefaults.cardElevation(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VỊ TRÍ SOÁT VÉ:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.LightGray,
                        letterSpacing = 0.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedGate != null) {
                        Text(
                            text = selectedGate.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WarningAmber
                        )
                    }
                    Text(
                        text = "↻",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { onRefresh() }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (gateListState) {
                is GateListUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MomoPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Đang tải danh sách cổng hoạt động...",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                is GateListUiState.Success -> {
                    if (gateListState.gates.isEmpty()) {
                        Text(
                            text = "Chưa có cổng nào đang mở. Bấm ↻ để tải lại.",
                            fontSize = 12.sp,
                            color = WarningAmber
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(gateListState.gates) { gate ->
                                val isSelected = gate.id == selectedGate?.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectGate(gate) },
                                    label = {
                                        Text(
                                            text = gate.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MomoPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.12f),
                                        labelColor = Color.White.copy(alpha = 0.85f)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }
                is GateListUiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = gateListState.message,
                            fontSize = 12.sp,
                            color = Color(0xFFFF5252),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Thử lại ↻",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MomoPrimary)
                                .clickable { onRefresh() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

