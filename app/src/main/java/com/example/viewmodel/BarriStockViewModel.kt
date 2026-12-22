package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BarriStockRepository
import com.example.data.VoiceSaleParser
import com.example.model.DailyStats
import com.example.model.DraftLineItem
import com.example.model.InventoryFilter
import com.example.model.Product
import com.example.model.PurchaseLineItem
import com.example.model.StockMovement
import com.example.model.UiState
import com.example.report.ReportCalculator
import com.example.report.ReportData
import com.example.report.ReportPeriod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.TimeZone

class BarriStockViewModel(
    private val repository: BarriStockRepository
) : ViewModel() {

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts()
        .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing products", error)
            emit(UiState.Error(error.message ?: "Error al cargar el inventario"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val movementsState: StateFlow<UiState<List<StockMovement>>> = repository.observeMovements()
        .map<List<StockMovement>, UiState<List<StockMovement>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing movements", error)
            emit(UiState.Error(error.message ?: "Error al cargar movimientos"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val dailyStatsState: StateFlow<UiState<DailyStats>> = repository.observeDailyStats()
        .map<DailyStats?, UiState<DailyStats>> { stats ->
            UiState.Success(stats ?: DailyStats())
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing daily stats", error)
            emit(UiState.Error(error.message ?: "Error al cargar el reporte diario"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Reports: everything is derived from the movement history (no extra tables).
    private val _reportPeriod = MutableStateFlow(ReportPeriod.WEEK)
    val reportPeriod: StateFlow<ReportPeriod> = _reportPeriod.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val reportState: StateFlow<UiState<ReportData>> = _reportPeriod
        .flatMapLatest { period ->
            val zone = TimeZone.getDefault()
            val since = ReportCalculator.queryStart(period, System.currentTimeMillis(), zone)
            combine(
                repository.observeMovementsSince(since),
                repository.observeProducts()
            ) { movements, products ->
                val data = ReportCalculator.build(
                    period = period,
                    movements = movements,
                    products = products,
                    now = System.currentTimeMillis(),
                    zone = zone
                )
                UiState.Success(data) as UiState<ReportData>
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error building reports", error)
            emit(UiState.Error(error.message ?: "Error al cargar los reportes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    // Login / lock state: fingerprint OR key "BarriStock"
    private val _isRegisterUnlocked = MutableStateFlow(false)
    val isRegisterUnlocked: StateFlow<Boolean> = _isRegisterUnlocked.asStateFlow()

    private val _keyError = MutableStateFlow<String?>(null)
    val keyError: StateFlow<String?> = _keyError.asStateFlow()

    // Inventory filter
    private val _inventoryFilter = MutableStateFlow(InventoryFilter.ALL)
    val inventoryFilter: StateFlow<InventoryFilter> = _inventoryFilter.asStateFlow()

    // Voice sale state
    private val samplePhrases = listOf(
        "Dos leches y un pan",
        "Una botella de aceite y dos kilos de arroz",
        "Tres leches enteras y dos panes"
    )
    private var phraseIndex = 0

    private val _voiceTranscript = MutableStateFlow(samplePhrases.first())
    val voiceTranscript: StateFlow<String> = _voiceTranscript.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    // Draft sale state
    private val _draftItems = MutableStateFlow<List<DraftLineItem>>(emptyList())
    val draftItems: StateFlow<List<DraftLineItem>> = _draftItems.asStateFlow()

    private val _saleConfirmed = MutableStateFlow(false)
    val saleConfirmed: StateFlow<Boolean> = _saleConfirmed.asStateFlow()

    // Purchase quantities state (all products start at 0)
    private val _purchaseQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val purchaseQuantities: StateFlow<Map<String, Int>> = _purchaseQuantities.asStateFlow()

    private val _purchaseConfirmed = MutableStateFlow(false)
    val purchaseConfirmed: StateFlow<Boolean> = _purchaseConfirmed.asStateFlow()

    // Submission & Error feedback
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded().onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo inicializar la tienda"
            }
        }
    }

    fun unlockWithFingerprint() {
        _keyError.value = null
        _isRegisterUnlocked.value = true
    }

    fun unlockWithKey(rawInput: String): Boolean {
        return if (rawInput.trim() == STORE_ACCESS_KEY) {
            _keyError.value = null
            _isRegisterUnlocked.value = true
            true
        } else {
            _keyError.value = "Clave incorrecta. Ingresa \"$STORE_ACCESS_KEY\"."
            false
        }
    }

    fun clearKeyError() {
        _keyError.value = null
    }

    fun lockRegister() {
        _keyError.value = null
        _isRegisterUnlocked.value = false
    }

    fun setInventoryFilter(filter: InventoryFilter) {
        _inventoryFilter.value = filter
    }

    fun setListening(listening: Boolean) {
        _isListening.value = listening
    }

    fun updateVoiceTranscript(transcript: String) {
        if (transcript.isNotBlank()) {
            _voiceTranscript.value = transcript.trim()
        }
    }

    fun cycleSampleVoicePhrase() {
        phraseIndex = (phraseIndex + 1) % samplePhrases.size
        _voiceTranscript.value = samplePhrases[phraseIndex]
    }

    fun prepareDraftFromTranscript(products: List<Product>) {
        _saleConfirmed.value = false
        _actionError.value = null
        _draftItems.value = VoiceSaleParser.parseTranscript(_voiceTranscript.value, products)
    }

    fun ensureDraftPopulated(products: List<Product>) {
        if (_draftItems.value.isEmpty() && products.isNotEmpty()) {
            _draftItems.value = VoiceSaleParser.parseTranscript(_voiceTranscript.value, products)
        }
    }

    fun updateDraftQuantity(productId: String, delta: Int) {
        _saleConfirmed.value = false
        _draftItems.value = _draftItems.value.map { item ->
            if (item.productId == productId) {
                val nextQty = (item.quantity + delta).coerceIn(0, item.maxAvailable.coerceAtLeast(item.quantity))
                item.copy(quantity = nextQty)
            } else {
                item
            }
        }
    }

    fun confirmSale(products: List<Product>, stats: DailyStats) {
        if (_isSubmitting.value) return
        val activeItems = _draftItems.value.filter { it.quantity > 0 }
        if (activeItems.isEmpty()) {
            _actionError.value = "Agrega al menos una unidad para confirmar la venta."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionError.value = null
            repository.confirmSale(
                items = activeItems,
                currentProducts = products,
                currentStats = stats,
                isVoice = true
            ).onSuccess {
                _saleConfirmed.value = true
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Error al registrar la venta"
            }
            _isSubmitting.value = false
        }
    }

    fun resetSaleConfirmation() {
        _saleConfirmed.value = false
    }

    fun updatePurchaseQuantity(productId: String, delta: Int) {
        _purchaseConfirmed.value = false
        val current = _purchaseQuantities.value.toMutableMap()
        val existing = current[productId] ?: 0
        current[productId] = (existing + delta).coerceIn(0, 9999)
        _purchaseQuantities.value = current
    }

    fun setPurchaseQuantity(productId: String, quantity: Int) {
        _purchaseConfirmed.value = false
        val current = _purchaseQuantities.value.toMutableMap()
        current[productId] = quantity.coerceIn(0, 9999)
        _purchaseQuantities.value = current
    }

    fun prefillRestockProduct(productId: String) {
        _purchaseConfirmed.value = false
        val current = _purchaseQuantities.value.toMutableMap()
        if ((current[productId] ?: 0) == 0) {
            current[productId] = 10
        }
        _purchaseQuantities.value = current
    }

    fun registerPurchase(products: List<Product>, stats: DailyStats) {
        if (_isSubmitting.value) return
        val qtyMap = _purchaseQuantities.value
        val items = products.mapNotNull { product ->
            val qty = qtyMap[product.id] ?: 0
            if (qty > 0) {
                PurchaseLineItem(
                    productId = product.id,
                    shortName = product.shortName,
                    iconKey = product.iconKey,
                    unitCost = product.costPrice,
                    quantity = qty
                )
            } else {
                null
            }
        }
        if (items.isEmpty()) {
            _actionError.value = "Selecciona al menos 1 unidad para registrar la compra."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionError.value = null
            repository.registerPurchase(
                items = items,
                currentProducts = products,
                currentStats = stats
            ).onSuccess {
                _purchaseQuantities.value = emptyMap()
                _purchaseConfirmed.value = true
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Error al registrar la compra"
            }
            _isSubmitting.value = false
        }
    }

    fun addProduct(
        name: String,
        category: String,
        iconKey: String,
        initialStock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.addProduct(
                name = name,
                category = category,
                iconKey = iconKey,
                initialStock = initialStock,
                minStock = minStock,
                salePrice = salePrice,
                costPrice = costPrice
            ).onSuccess {
                _isSubmitting.value = false
                onSuccess()
            }.onFailure { err ->
                _isSubmitting.value = false
                onError(err.localizedMessage ?: "No se pudo guardar el producto")
            }
        }
    }

    fun updateProduct(
        id: String,
        name: String,
        category: String,
        iconKey: String,
        stock: Long,
        minStock: Long,
        salePrice: Double,
        costPrice: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateProduct(
                id = id,
                name = name,
                category = category,
                iconKey = iconKey,
                stock = stock,
                minStock = minStock,
                salePrice = salePrice,
                costPrice = costPrice
            ).onSuccess {
                _isSubmitting.value = false
                // Draft lines keep a copy of price/cost/max stock; drop stale ones for this product.
                _draftItems.value = _draftItems.value.filterNot { it.productId == id }
                onSuccess()
            }.onFailure { err ->
                _isSubmitting.value = false
                onError(err.localizedMessage ?: "No se pudo actualizar el producto")
            }
        }
    }

    fun deleteProduct(
        id: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.deleteProduct(id).onSuccess {
                _isSubmitting.value = false
                _purchaseQuantities.value = _purchaseQuantities.value - id
                _draftItems.value = _draftItems.value.filterNot { it.productId == id }
                onSuccess()
            }.onFailure { err ->
                _isSubmitting.value = false
                onError(err.localizedMessage ?: "No se pudo eliminar el producto")
            }
        }
    }

    fun resetPurchaseConfirmation() {
        _purchaseConfirmed.value = false
    }

    fun clearError() {
        _actionError.value = null
    }

    companion object {
        private const val TAG = "BarriStockVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        const val STORE_ACCESS_KEY = "BarriStock"
    }
}
