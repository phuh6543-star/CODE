package com.example.lap_1

// --- KẾT THÚC IMPORT CỦA MATERIAL 3 ---


import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.lap_1.ui.theme.Lap_1Theme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random


import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

import androidx.compose.material3.CircularProgressIndicator // Cho vòng quay loading
import androidx.compose.runtime.collectAsState // Cho val uiState by ...
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor


// === UUIDs ĐỂ NHẬN DỮ LIỆU ===
// GHI CHÚ: Đây là "địa chỉ" của Dịch vụ và Characteristic chúng ta vừa tạo trên iPhone
val USER_DATA_SERVICE_UUID: UUID = UUID.fromString("0000181C-0000-1000-8000-00805f9b34fb") // Dịch vụ User Data
val FIRST_NAME_CHAR_UUID: UUID = UUID.fromString("00002A8A-0000-1000-8000-00805f9b34fb") // Đặc tính First Name
val CLIENT_CHAR_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb") // Descriptor chuẩn để bật/tắt Notify/Indicate

// =====================================================================
// 1. CÁC LỚP DỮ LIỆU, ENUM VÀ TRẠNG THÁI TOÀN CỤC
// =====================================================================

data class FogEvent(
    val id: UUID = UUID.randomUUID(),
    val severity: Float,
    val timestamp: Long = System.currentTimeMillis(),
) {
    fun getFormattedTimestamp(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}

enum class RealTimeStatus(val displayName: String, val color: Color) {
    NORMAL("Bình thường", Color(0xFF4CAF50)),
    PRE_FOG("Cảnh báo FoG", Color(0xFFFFC107)),
    FOG("Đang xảy ra FoG", Color(0xFFF44336)),
    NONE("Không có", Color.Gray) // Trạng thái cho cảnh báo
}

enum class ConnectionStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED
}


object AppState {
    var connectionStatus by mutableStateOf(ConnectionStatus.DISCONNECTED)
    var fogAlertStatus by mutableStateOf(RealTimeStatus.NONE)

    var currentSensorData by mutableStateOf<String>("Không có dữ liệu")
}

fun generateMockFogEvents(count: Int): List<FogEvent> {
    val events = mutableListOf<FogEvent>()
    val calendar = Calendar.getInstance()
    repeat(count) {
        calendar.add(Calendar.HOUR_OF_DAY, -Random.nextInt(1, 10))
        events.add(FogEvent(severity = Random.nextInt(3, 10).toFloat(), timestamp = calendar.timeInMillis))
    }
    return events.sortedByDescending { it.timestamp }
}

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Dashboard : BottomNavItem("dashboard", Icons.Default.Home, "Trang chủ")
    object Settings : BottomNavItem("settings", Icons.Default.Settings, "Cài đặt")
}

object ScreenRoutes {
    const val HISTORY_DETAIL = "history_detail"
    const val ONBOARDING = "onboarding"
    const val MAIN_APP = "main_app"
}

// === BẮT ĐẦU VIEWMODEL ===


data class OnboardingUiState(
    val isScanning: Boolean = false,
    val isConnecting: Boolean = false, // <-- ✅ THÊM DÒNG NÀY
    val foundDevices: List<BluetoothDevice> = emptyList(),
    val errorMessage: String? = null
)

@Suppress("ANNOTATIONS_ON_BLOCK_LEVEL_EXPRESSION_ON_THE_SAME_LINE")
@SuppressLint("MissingPermission") // Quyền đã được kiểm tra ở UI
class OnboardingViewModel(private val bluetoothAdapter: BluetoothAdapter?) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val bleScanner by lazy { bluetoothAdapter?.bluetoothLeScanner }

    private val scanCallback = object : ScanCallback() { /* Giữ nguyên từ Bước 2 */
        override fun onScanResult(callbackType: Int, result: ScanResult) { super.onScanResult(callbackType, result); if (result.device != null && result.device.name != null) { _uiState.update { currentState -> val newDevices = currentState.foundDevices.toMutableList(); if (result.device !in newDevices) { newDevices.add(result.device) }; currentState.copy(foundDevices = newDevices) } } }
        override fun onScanFailed(errorCode: Int) { super.onScanFailed(errorCode); _uiState.update { it.copy(errorMessage = "Quét thất bại - Mã lỗi: $errorCode") } }
    }


    private var bluetoothGatt: BluetoothGatt? = null
    private var onConnectionSuccess: (() -> Unit)? = null
    // ✅ 4.4: Thêm biến để lưu lại Characteristic mục tiêu
    private var dataCharacteristic: BluetoothGattCharacteristic? = null

    private val gattCallback = object : BluetoothGattCallback() {


        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            val deviceName = try { gatt.device.name } catch (e: SecurityException) { gatt.device.address } ?: gatt.device.address
            if (status == BluetoothGatt.GATT_SUCCESS) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    AppState.connectionStatus = ConnectionStatus.CONNECTING
                    _uiState.update { it.copy(isConnecting = true, errorMessage = "Đã kết nối với $deviceName. Đang tìm dịch vụ...")}
                    // Yêu cầu khám phá dịch vụ sau khi kết nối
                    viewModelScope.launch { bluetoothGatt?.discoverServices() }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    AppState.connectionStatus = ConnectionStatus.DISCONNECTED
                    _uiState.update { it.copy(isConnecting = false, errorMessage = "Đã ngắt kết nối khỏi $deviceName.")}
                    closeGatt() // Dọn dẹp tài nguyên
                }
            } else {
                AppState.connectionStatus = ConnectionStatus.DISCONNECTED
                _uiState.update { it.copy(isConnecting = false, errorMessage = "Kết nối thất bại (Status: $status)")}
                closeGatt() // Dọn dẹp tài nguyên
            }
        }


        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {

                _uiState.update { it.copy(errorMessage = "Đã tìm thấy dịch vụ. Đang đăng ký nhận dữ liệu...")}
                subscribeToUserData() // Gọi hàm mới để tìm Char và bật Notify
            } else {

                _uiState.update { it.copy(isConnecting = false, errorMessage = "Không tìm thấy dịch vụ (Status: $status)")}
                disconnect()
            }
        }


        override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
            @Suppress("DEPRECATION") super.onCharacteristicRead(gatt, characteristic, value, status)

            if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == FIRST_NAME_CHAR_UUID) {
                val data = value.toString(Charsets.UTF_8)
                AppState.currentSensorData = "Đọc: $data"
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION") super.onCharacteristicChanged(gatt, characteristic)

            if (characteristic.uuid == FIRST_NAME_CHAR_UUID) {
                handleCharacteristicValue(characteristic.value)
            }
        }

        @Deprecated("Used natively in Android 12 and lower")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            super.onCharacteristicChanged(gatt, characteristic, value)

            if (characteristic.uuid == FIRST_NAME_CHAR_UUID) {
                handleCharacteristicValue(value)
            }
        }


        private fun handleCharacteristicValue(value: ByteArray?) {
            if (value != null) {
                val data = value.toString(Charsets.UTF_8)
                AppState.currentSensorData = "Nhận: $data"

                if (data.contains("FOG_ALERT", ignoreCase = true)) { AppState.fogAlertStatus = RealTimeStatus.FOG }
                else if (data.contains("PRE_FOG", ignoreCase = true)) { AppState.fogAlertStatus = RealTimeStatus.PRE_FOG }
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            super.onDescriptorWrite(gatt, descriptor, status)
            if (descriptor.characteristic.uuid == FIRST_NAME_CHAR_UUID) {
                if (status == BluetoothGatt.GATT_SUCCESS) {

                    dataCharacteristic?.let { bluetoothGatt?.readCharacteristic(it) }

                    AppState.connectionStatus = ConnectionStatus.CONNECTED
                    _uiState.update { it.copy(isConnecting = false, errorMessage = null) }
                    onConnectionSuccess?.invoke() // Điều hướng sang màn hình Dashboard
                } else {

                    _uiState.update { it.copy(isConnecting = false, errorMessage = "Lỗi ghi Descriptor (Status: $status)")}
                    disconnect()
                }
            }
        }
    }

    private fun subscribeToUserData() {
        val service = bluetoothGatt?.getService(USER_DATA_SERVICE_UUID)
        val characteristic = service?.getCharacteristic(FIRST_NAME_CHAR_UUID)
        val descriptor = characteristic?.getDescriptor(CLIENT_CHAR_CONFIG_UUID)


        if (service == null || characteristic == null || descriptor == null) {
            val errorMsg = when {
                service == null -> "Không tìm thấy Dịch vụ Dữ liệu (181C)"
                characteristic == null -> "Không tìm thấy Đặc tính Tên (2A8A)"
                else -> "Không tìm thấy Descriptor (2902)"
            }
            _uiState.update { it.copy(isConnecting = false, errorMessage = errorMsg)}; disconnect(); return
        }

        dataCharacteristic = characteristic


        val notificationSet = bluetoothGatt?.setCharacteristicNotification(characteristic, true)
        if (notificationSet != true) {
            _uiState.update { it.copy(isConnecting = false, errorMessage = "Lỗi setCharacteristicNotification")}; disconnect(); return
        }


        val enableNotificationValue = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE // Giá trị chuẩn để bật Notify
        val writeResult: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            writeResult = bluetoothGatt?.writeDescriptor(descriptor, enableNotificationValue) ?: BluetoothGatt.GATT_FAILURE
        } else {

            @Suppress("DEPRECATION") descriptor.value = enableNotificationValue // Set giá trị cho descriptor
            @Suppress("DEPRECATION") val success = bluetoothGatt?.writeDescriptor(descriptor) // Gọi hàm ghi cũ
            writeResult = if (success == true) BluetoothGatt.GATT_SUCCESS else BluetoothGatt.GATT_FAILURE // Chuyển Boolean thành Int
        }


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && writeResult != BluetoothGatt.GATT_SUCCESS) {
            _uiState.update { it.copy(isConnecting = false, errorMessage = "Lỗi writeDescriptor API 33+ (Code: $writeResult)")}; disconnect()
        }

    }


    fun connectToDevice(device: BluetoothDevice, context: Context, onConnected: () -> Unit) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) { _uiState.update { it.copy(errorMessage = "Vui lòng bật Bluetooth") }; return }
        this.onConnectionSuccess = onConnected
        _uiState.update { it.copy(isConnecting = true, errorMessage = "Đang kết nối tới ${try { device.name } catch (e: SecurityException) { device.address } ?: device.address}...") }
        closeGatt()
        bluetoothGatt = device.connectGatt(context, false, gattCallback) // Mở kết nối mới
    }
    fun disconnect() { bluetoothGatt?.disconnect() } // Chỉ cần disconnect, close sẽ trong callback
    private fun closeGatt() { bluetoothGatt?.close(); bluetoothGatt = null; dataCharacteristic = null } // Hàm dọn dẹp
    fun startScan() { if (bluetoothAdapter == null || bleScanner == null) { _uiState.update { it.copy(errorMessage = "Không hỗ trợ Bluetooth") }; return }; if (!bluetoothAdapter.isEnabled) { _uiState.update { it.copy(errorMessage = "Vui lòng bật Bluetooth") }; return }; _uiState.update { it.copy(isScanning = true, foundDevices = emptyList(), errorMessage = null) }; try { bleScanner?.startScan(null, ScanSettings.Builder().build(), scanCallback); viewModelScope.launch { delay(10000); if (_uiState.value.isScanning) { stopScan() } } } catch (e: SecurityException) { _uiState.update { it.copy(isScanning = false, errorMessage = "Lỗi quyền khi quét: ${e.message}")} } }
    fun stopScan() { try { bleScanner?.stopScan(scanCallback) } catch (e: SecurityException) { _uiState.update { it.copy(errorMessage = "Lỗi quyền khi dừng quét: ${e.message}")} } finally { _uiState.update { it.copy(isScanning = false) } } }
    override fun onCleared() { super.onCleared(); stopScan(); closeGatt() } // Dọn dẹp khi ViewModel hủy

}


class OnboardingViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OnboardingViewModel::class.java)) {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val bluetoothAdapter = bluetoothManager.adapter
            @Suppress("UNCHECKED_CAST")
            return OnboardingViewModel(bluetoothAdapter) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}



@Composable
fun ParkinsonAppRoot() {
    val navController = rememberNavController()
    val currentFogStatus = AppState.fogAlertStatus


    if (currentFogStatus != RealTimeStatus.NONE) {
        FogAlertScreen(status = currentFogStatus) {
            AppState.fogAlertStatus = RealTimeStatus.NONE
        }
    }

    NavHost(navController = navController, startDestination = ScreenRoutes.ONBOARDING) {
        composable(ScreenRoutes.ONBOARDING) {
            OnboardingScreen(onConnected = {
                navController.navigate(ScreenRoutes.MAIN_APP) {
                    popUpTo(ScreenRoutes.ONBOARDING) { inclusive = true }
                }
            })
        }
        composable(ScreenRoutes.MAIN_APP) {
            MainApp()
        }
    }

    // Logic điều hướng ban đầu
    LaunchedEffect(key1 = AppState.connectionStatus) {
        if (AppState.connectionStatus == ConnectionStatus.CONNECTED) {
            if (navController.currentDestination?.route != ScreenRoutes.MAIN_APP) {
                navController.navigate(ScreenRoutes.MAIN_APP) {
                    popUpTo(ScreenRoutes.ONBOARDING) { inclusive = true }
                }
            }
        } else {
            if (navController.currentDestination?.route != ScreenRoutes.ONBOARDING) {
                navController.navigate(ScreenRoutes.ONBOARDING) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = { BottomNavigationBar(navController = navController) }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            MainNavigationGraph(navController = navController)
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(BottomNavItem.Dashboard, BottomNavItem.Settings)
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        items.forEach { item ->
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
fun MainNavigationGraph(navController: NavHostController) {
    NavHost(navController, startDestination = BottomNavItem.Dashboard.route) {
        composable(BottomNavItem.Dashboard.route) {
            DashboardScreen(navController = navController)
        }
        composable(BottomNavItem.Settings.route) {
            SettingsScreen()
        }
        composable(ScreenRoutes.HISTORY_DETAIL) {
            HistoryReportScreen(navController = navController)
        }
    }
}


@SuppressLint("MissingPermission") // Chúng ta đã check quyền với 'hasPermissions'
@Composable
fun OnboardingScreen(onConnected: () -> Unit) {

    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            android.Manifest.permission.BLUETOOTH_SCAN,
            android.Manifest.permission.BLUETOOTH_CONNECT
        )
    } else {
        arrayOf(
            android.Manifest.permission.BLUETOOTH, // Quyền cũ cần cho connectGatt
            android.Manifest.permission.BLUETOOTH_ADMIN, // Quyền cũ cần cho connectGatt
            android.Manifest.permission.ACCESS_FINE_LOCATION // Quyền cũ cần cho scan
        )
    }

    val context = LocalContext.current


    var hasPermissions by remember {
        mutableStateOf(
            permissionsToRequest.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }


    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissionsMap ->
            hasPermissions = permissionsMap.values.all { it }
        }
    )


    val viewModel: OnboardingViewModel = viewModel(
        factory = OnboardingViewModelFactory(context.applicationContext)
    )
    val uiState by viewModel.uiState.collectAsState()


    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top // (Giữ nguyên)
    ) {
        Spacer(modifier = Modifier.height(64.dp)) // (Giữ nguyên)

        Icon(
            Icons.AutoMirrored.Filled.BluetoothSearching, // (Giữ nguyên)
            contentDescription = "Bluetooth",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text("Thiết Lập Ban Đầu", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))


        if (hasPermissions) {

            if (uiState.isConnecting) {

                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    "Đang kết nối...",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator()


                uiState.errorMessage?.let {
                    Text(
                        text = it,
                        color = if (AppState.connectionStatus == ConnectionStatus.DISCONNECTED)
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }

            } else {

                Text(
                    "Đã cấp quyền! Hãy bật Bluetooth và bắt đầu quét.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(24.dp))


                Button(
                    onClick = {
                        if (uiState.isScanning) {
                            viewModel.stopScan()
                        } else {
                            viewModel.startScan()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (uiState.isScanning) "Dừng quét..." else "Bắt đầu quét")
                }


                if (uiState.isScanning) {
                    CircularProgressIndicator(modifier = Modifier.padding(top = 16.dp))
                }


                uiState.errorMessage?.let {
                    // Chỉ hiển thị lỗi quét khi không đang kết nối
                    if (!uiState.isConnecting) {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Danh sách thiết bị tìm thấy
                Text("Các thiết bị tìm thấy:", style = MaterialTheme.typography.titleMedium)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 8.dp)
                ) {
                    items(items = uiState.foundDevices, key = { it.address }) { device ->
                        DeviceItem(device = device, onClick = {
                            viewModel.stopScan()
                            viewModel.connectToDevice(device, context, onConnected)

                        })
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

        } else {

            Text(
                "Để bắt đầu, hãy cấp quyền Bluetooth để ứng dụng tìm thiết bị FoG Detector.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(40.dp))
            Button(
                onClick = { permissionsLauncher.launch(permissionsToRequest) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cấp quyền Bluetooth")
            }
            Text(
                "Ứng dụng cần quyền Bluetooth và Vị trí (trên Android cũ) để hoạt động.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun DeviceItem(device: BluetoothDevice, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Watch, contentDescription = "Thiết bị")
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(

                        text = device.name ?: "Thiết bị không rõ",
                        fontWeight = FontWeight.Bold
                    )
                    Text(

                        text = device.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Kết nối")
        }
    }
}



@Composable
fun FogAlertScreen(status: RealTimeStatus, onDismiss: () -> Unit) {
    val backgroundColor by animateColorAsState(
        targetValue = status.color.copy(alpha = 0.9f),
        label = "backgroundColorAnimation"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(100.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "CẢNH BÁO ĐÔNG CỨNG!",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Hãy bình tĩnh và thử nhịp chân theo âm thanh.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(48.dp))
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.size(120.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.8f))
                ) {
                    Text("ĐÃ HIỂU", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}


@Composable
fun DashboardScreen(navController: NavController) {
    var fogEvents by remember { mutableStateOf(generateMockFogEvents(3)) }
    var severity by remember { mutableFloatStateOf(5f) }
    val currentConnectedStatus = AppState.connectionStatus
    val currentSensorData = AppState.currentSensorData

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text("Bảng điều khiển", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))
        }
        item {
            SensorDataCard(sensorData = currentSensorData) // Gọi Composable mới
            Spacer(modifier = Modifier.height(16.dp))
        }
        item {
            RealTimeStatusCard(status = if(currentConnectedStatus == ConnectionStatus.CONNECTED) RealTimeStatus.NORMAL else RealTimeStatus.NONE)
            Spacer(modifier = Modifier.height(16.dp))
        }
        item {
            Button(onClick = { AppState.fogAlertStatus = RealTimeStatus.FOG }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text("Giả lập Cảnh Báo FOG")
            }
            Spacer(modifier = Modifier.height(8.dp)) // Sửa lại khoảng cách
        }
        item {
            Button(onClick = { AppState.fogAlertStatus = RealTimeStatus.PRE_FOG }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC107))) {
                Text("Giả lập Cảnh Báo Sớm (PRE-FOG)")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        item {
            DailyStatsCard(eventCount = fogEvents.size)
            Spacer(modifier = Modifier.height(16.dp))
        }
        item {
            RecordEventCard(
                severity = severity,
                onSeverityChange = { severity = it },
                onRecordEvent = {
                    val newFogEvent = FogEvent(severity = severity)
                    fogEvents = listOf(newFogEvent) + fogEvents
                    severity = 5f
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Lịch sử sự kiện gần đây", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = { navController.navigate(ScreenRoutes.HISTORY_DETAIL) }) {
                    Text("Xem tất cả")
                }
            }
            HorizontalDivider()
        }
        items(items = fogEvents.take(5), key = { it.id }) { event ->
            FogEventItem(event)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryReportScreen(navController: NavController) {
    var selectedTimeFilter by remember { mutableStateOf("Tuần") }
    val mockFogEvents = remember { generateMockFogEvents(20) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lịch Sử & Báo Cáo") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        // ✅ SỬA: Sử dụng icon AutoMirrored
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { /* TODO: Handle export report */ }) {
                Icon(Icons.Filled.Share, contentDescription = "Xuất báo cáo")
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                TimeFilterSegmentedControl(
                    selectedFilter = selectedTimeFilter,
                    onFilterSelected = { selectedTimeFilter = it }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
            item {
                Text("Biểu Đồ Thống Kê ($selectedTimeFilter)", style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                MockBarChartCard(selectedTimeFilter)
                Spacer(modifier = Modifier.height(16.dp))
                MockPieChartCard()
                Spacer(modifier = Modifier.height(24.dp))
            }
            item {
                Text("Danh Sách Sự Kiện", style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
            }
            // ✅ SỬA: Dùng tham số có tên `items` và `key`
            items(items = mockFogEvents, key = { it.id }) { event ->
                FogEventItem(event)
                Spacer(modifier = Modifier.height(8.dp))
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun SettingsScreen() {
    var soundAlerts by remember { mutableStateOf(true) }
    var vibrationAlerts by remember { mutableStateOf(true) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Cài đặt", style = MaterialTheme.typography.headlineLarge)
            Spacer(modifier = Modifier.height(24.dp))
        }
        item {
            SettingsGroup(title = "Quản lý thiết bị") {
                DeviceStatusItem()
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { AppState.connectionStatus = ConnectionStatus.DISCONNECTED },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ngắt kết nối / Quên thiết bị")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
        item {
            SettingsGroup(title = "Cài đặt cảnh báo") {
                SettingsSwitchItem(
                    title = "Âm thanh cảnh báo",
                    // ✅ SỬA: Sử dụng icon chuẩn
                    icon = Icons.Default.VolumeUp,
                    checked = soundAlerts,
                    onCheckedChange = { soundAlerts = it }
                )
                HorizontalDivider()
                SettingsSwitchItem(
                    title = "Rung khi cảnh báo",
                    icon = Icons.Default.Vibration,
                    checked = vibrationAlerts,
                    onCheckedChange = { vibrationAlerts = it }
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
        item {
            SettingsGroup(title = "Trợ giúp & Thông tin") {
                // ✅ SỬA: Sử dụng icon AutoMirrored
                SettingsClickableItem(title = "Hướng dẫn sử dụng", icon = Icons.AutoMirrored.Filled.HelpOutline, onClick = {})
                HorizontalDivider()
                SettingsClickableItem(title = "Về ứng dụng", icon = Icons.Default.Info, onClick = {})
            }
        }
    }
}
@Composable
fun SensorDataCard(sensorData: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Dữ liệu cảm biến thời gian thực",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(16.dp)) // Tăng khoảng cách
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center, // Căn giữa
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Watch, // Hoặc một icon phù hợp hơn
                    contentDescription = "Sensor Data",
                    modifier = Modifier.size(40.dp) // Kích thước icon
                )
                Spacer(modifier = Modifier.width(16.dp))
                // Hiển thị dữ liệu nhận được
                Text(
                    text = sensorData,
                    style = MaterialTheme.typography.headlineMedium, // Kích thước lớn hơn
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun RealTimeStatusCard(status: RealTimeStatus) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().background(status.color).padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = status.displayName.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
fun DailyStatsCard(eventCount: Int) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Thống kê trong ngày", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Số lần xảy ra FoG: $eventCount")
        }
    }
}

@Composable
fun RecordEventCard(severity: Float, onSeverityChange: (Float) -> Unit, onRecordEvent: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Ghi lại sự kiện FoG mới", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Mức độ: ${severity.toInt()}/10")
            Slider(value = severity, onValueChange = onSeverityChange, valueRange = 0f..10f, steps = 9)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRecordEvent, modifier = Modifier.fillMaxWidth()) {
                Text("Ghi lại")
            }
        }
    }
}

@Composable
fun FogEventItem(event: FogEvent) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Sự kiện FoG", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Mức độ: ${event.severity.toInt()}/10", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Thời gian: ${event.getFormattedTimestamp()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TimeFilterSegmentedControl(selectedFilter: String, onFilterSelected: (String) -> Unit) {
    val filters = listOf("Ngày", "Tuần", "Tháng")
    Card(shape = RoundedCornerShape(8.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            filters.forEach { filter ->
                val isSelected = filter == selectedFilter
                TextButton(
                    onClick = { onFilterSelected(filter) },
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(filter, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun MockBarChartCard(timeFilter: String) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Số Lần FoG theo $timeFilter", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.Bottom
            ) {
                val mockData = remember(timeFilter) { (1..7).map { Random.nextInt(1, 8) } }
                val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
                mockData.forEachIndexed { index, value ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(0.6f).height((value * 15).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                        )
                        Text(text = labels.getOrElse(index) { "" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MockPieChartCard() {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Phân Bổ Hoạt Động", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(100.dp)) {
                        drawArc(Color(0xFFF44336), 0f, 360f * 0.2f, true)
                        drawArc(Color(0xFF4CAF50), 360f * 0.2f, 360f * 0.8f, true)
                    }
                }
                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFF4CAF50)))
                        Text(" Bình thường (80%)", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFFF44336)))
                        Text(" Đông cứng (20%)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun DeviceStatusItem() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Watch, contentDescription = "Thiết bị", modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text("FoG Detector v1.2", fontWeight = FontWeight.Bold)
                Text("Pin: 87%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Đã kết nối", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingsSwitchItem(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
            Text(title)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SettingsClickableItem(title: String, icon: ImageVector, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    Lap_1Theme {
        ParkinsonAppRoot()
    }
}