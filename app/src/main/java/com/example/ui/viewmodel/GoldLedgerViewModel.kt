package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BullionInvoice
import com.example.data.model.ClientProfile
import com.example.data.model.InvoiceCalculator
import com.example.data.model.InvoiceClient
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoiceTotals
import com.example.data.model.ShopProfile
import com.example.data.model.TaxPreset
import com.example.data.model.TransactionType
import com.example.data.repository.GoldLedgerRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DailyLedgerSummary(
    val transactionCount: Int = 0,
    val totalNetWeightGrams: Double = 0.0,
    val totalSalesAmount: Double = 0.0,
    val totalGstCollected: Double = 0.0,
    val totalPendingDue: Double = 0.0,
)

data class InvoiceDraft(
    val editingInvoiceId: String = "",
    val invoiceNumber: String = "SB-1001",
    val invoiceDateEpochMs: Long = System.currentTimeMillis(),
    val transactionType: TransactionType = TransactionType.SALE,
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val clientEmail: String = "",
    val clientAddress: String = "",
    val clientCityPin: String = "",
    val clientGstin: String = "NA",
    val clientPan: String = "",
    val clientAadhar: String = "",
    val saveNewClientProfile: Boolean = true,
    val items: List<InvoiceLineItem> = listOf(
        InvoiceLineItem(
            pcs = 1L,
            particulars = "24K Gold Bullion",
            purity = "24K",
            grossWeightGrams = 10.0,
            netWeightGrams = 10.0,
            ratePerGram = 8200.0,
            makingCharges = 0.0,
            lineTotal = 82000.0,
        )
    ),
    val cgstRate: Double = 1.5,
    val sgstRate: Double = 1.5,
    val igstRate: Double = 0.0,
    val lessUrd: Double = 0.0,
    val lessDiscount: Double = 0.0,
    val lessAdvance: Double = 0.0,
    val autoRoundOff: Boolean = true,
    val amountReceived: Double = 0.0,
    val paymentMode: String = "By Cash/Online",
    val narration: String = "",
    val urdDocNo: String = "",
    val electronicRefNo: String = "",
) {
    val totals: InvoiceTotals
        get() = InvoiceCalculator.computeTotals(
            items = items,
            cgstRate = cgstRate,
            sgstRate = sgstRate,
            igstRate = igstRate,
            lessUrd = lessUrd,
            lessDiscount = lessDiscount,
            lessAdvance = lessAdvance,
            amountReceived = amountReceived,
            autoRoundOff = autoRoundOff,
        )
}

class GoldLedgerViewModel(
    private val repository: GoldLedgerRepository,
    private val currentUserId: String,
    private val currentUserEmail: String?,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // Ledger filtering state
    private val _selectedDateEpochMs = MutableStateFlow<Long?>(todayStartEpochMs())
    val selectedDateEpochMs: StateFlow<Long?> = _selectedDateEpochMs.asStateFlow()

    private val _ledgerSearchQuery = MutableStateFlow("")
    val ledgerSearchQuery: StateFlow<String> = _ledgerSearchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow<TransactionType?>(null)
    val selectedTypeFilter: StateFlow<TransactionType?> = _selectedTypeFilter.asStateFlow()

    val shopProfileState: StateFlow<UiState<ShopProfile?>> = repository.observeShopProfile(currentUserId)
        .map<ShopProfile?, UiState<ShopProfile?>> { UiState.Success(it) }
        .catch { error -> emit(handleStreamError(error, "shop profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val clientsState: StateFlow<UiState<List<ClientProfile>>> = repository.observeClients(currentUserId)
        .map<List<ClientProfile>, UiState<List<ClientProfile>>> { UiState.Success(it) }
        .catch { error -> emit(handleStreamError(error, "clients")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val taxPresetsState: StateFlow<UiState<List<TaxPreset>>> = repository.observeTaxPresets(currentUserId)
        .map<List<TaxPreset>, UiState<List<TaxPreset>>> { UiState.Success(it) }
        .catch { error -> emit(handleStreamError(error, "tax presets")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val invoicesState: StateFlow<UiState<List<BullionInvoice>>> = repository.observeInvoices(currentUserId)
        .map<List<BullionInvoice>, UiState<List<BullionInvoice>>> { UiState.Success(it) }
        .catch { error -> emit(handleStreamError(error, "invoices")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val filteredInvoices: StateFlow<List<BullionInvoice>> = combine(
        invoicesState,
        selectedDateEpochMs,
        ledgerSearchQuery,
        selectedTypeFilter,
    ) { invState, dateFilter, query, typeFilter ->
        val all = (invState as? UiState.Success)?.data ?: emptyList()
        all.filter { inv ->
            val matchesDate = dateFilter == null || isSameDay(inv.invoiceDateEpochMs, dateFilter)
            val matchesType = typeFilter == null || inv.parsedTransactionType == typeFilter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.client.name.lowercase().contains(q) ||
                inv.client.phone.lowercase().contains(q) ||
                inv.items.any { it.particulars.lowercase().contains(q) || it.huid.lowercase().contains(q) }
            matchesDate && matchesType && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val dailySummary: StateFlow<DailyLedgerSummary> = filteredInvoices
        .map { list ->
            DailyLedgerSummary(
                transactionCount = list.size,
                totalNetWeightGrams = InvoiceCalculator.round3(list.sumOf { it.totals.totalNetWeightGrams }),
                totalSalesAmount = InvoiceCalculator.round2(list.sumOf { it.totals.netPayable }),
                totalGstCollected = InvoiceCalculator.round2(list.sumOf { it.totals.totalGstAmount }),
                totalPendingDue = InvoiceCalculator.round2(list.sumOf { it.totals.amountDue }),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DailyLedgerSummary())

    private val _draft = MutableStateFlow(InvoiceDraft())
    val draft: StateFlow<InvoiceDraft> = _draft.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialSetup(currentUserEmail)
        }
    }

    private fun <T> handleStreamError(error: Throwable, label: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return UiState.Error(rootError.localizedMessage ?: "Failed to load $label")
    }

    fun setLedgerDateFilter(epochMs: Long?) {
        _selectedDateEpochMs.value = epochMs
    }

    fun setLedgerSearchQuery(query: String) {
        _ledgerSearchQuery.value = query
    }

    fun setTransactionTypeFilter(type: TransactionType?) {
        _selectedTypeFilter.value = type
    }

    fun prepareNewInvoice(preselectedClient: ClientProfile? = null) {
        val shop = (shopProfileState.value as? UiState.Success)?.data ?: ShopProfile()
        val presets = (taxPresetsState.value as? UiState.Success)?.data ?: emptyList()
        val defaultPreset = presets.firstOrNull { it.defaultPreset }
        val cgst = defaultPreset?.cgstRate ?: shop.defaultCgstRate
        val sgst = defaultPreset?.sgstRate ?: shop.defaultSgstRate
        val igst = defaultPreset?.igstRate ?: shop.defaultIgstRate
        val defaultRate = if (shop.defaultGold22kRate > 0.0) shop.defaultGold22kRate else 7550.0

        val initialItem = InvoiceLineItem(
            pcs = 1L,
            particulars = "22K Gold Jewellery",
            purity = "22K",
            grossWeightGrams = 1.0,
            netWeightGrams = 1.0,
            ratePerGram = defaultRate,
            makingCharges = 0.0,
            lineTotal = InvoiceCalculator.computeLineTotal(1.0, defaultRate, 0.0),
        )

        _draft.value = InvoiceDraft(
            editingInvoiceId = "",
            invoiceNumber = "${shop.invoicePrefix}${shop.nextInvoiceNumber}",
            invoiceDateEpochMs = System.currentTimeMillis(),
            transactionType = TransactionType.SALE,
            clientId = preselectedClient?.id.orEmpty(),
            clientName = preselectedClient?.name.orEmpty(),
            clientPhone = preselectedClient?.phone.orEmpty(),
            clientEmail = preselectedClient?.email.orEmpty(),
            clientAddress = preselectedClient?.address.orEmpty(),
            clientCityPin = preselectedClient?.cityPin.orEmpty(),
            clientGstin = preselectedClient?.gstin?.ifBlank { "NA" } ?: "NA",
            clientPan = preselectedClient?.pan.orEmpty(),
            clientAadhar = preselectedClient?.aadhar.orEmpty(),
            saveNewClientProfile = preselectedClient == null,
            items = listOf(initialItem),
            cgstRate = cgst,
            sgstRate = sgst,
            igstRate = igst,
        )
    }

    fun loadInvoiceIntoDraft(invoice: BullionInvoice) {
        _draft.value = InvoiceDraft(
            editingInvoiceId = invoice.id,
            invoiceNumber = invoice.invoiceNumber,
            invoiceDateEpochMs = invoice.invoiceDateEpochMs,
            transactionType = invoice.parsedTransactionType,
            clientId = invoice.client.clientId,
            clientName = invoice.client.name,
            clientPhone = invoice.client.phone,
            clientEmail = invoice.client.email,
            clientAddress = invoice.client.address,
            clientCityPin = invoice.client.cityPin,
            clientGstin = invoice.client.gstin,
            clientPan = invoice.client.pan,
            clientAadhar = invoice.client.aadhar,
            saveNewClientProfile = false,
            items = invoice.items,
            cgstRate = invoice.totals.cgstRate,
            sgstRate = invoice.totals.sgstRate,
            igstRate = invoice.totals.igstRate,
            lessUrd = invoice.totals.lessUrd,
            lessDiscount = invoice.totals.lessDiscount,
            lessAdvance = invoice.totals.lessAdvance,
            autoRoundOff = true,
            amountReceived = invoice.totals.amountReceived,
            paymentMode = invoice.paymentMode,
            narration = invoice.narration,
            urdDocNo = invoice.urdDocNo,
            electronicRefNo = invoice.electronicRefNo,
        )
    }

    fun updateDraft(transform: (InvoiceDraft) -> InvoiceDraft) {
        _draft.value = transform(_draft.value)
    }

    fun selectClientForDraft(client: ClientProfile) {
        _draft.value = _draft.value.copy(
            clientId = client.id,
            clientName = client.name,
            clientPhone = client.phone,
            clientEmail = client.email,
            clientAddress = client.address,
            clientCityPin = client.cityPin,
            clientGstin = client.gstin.ifBlank { "NA" },
            clientPan = client.pan,
            clientAadhar = client.aadhar,
            saveNewClientProfile = false,
        )
    }

    fun applyTaxPresetToDraft(preset: TaxPreset) {
        _draft.value = _draft.value.copy(
            cgstRate = preset.cgstRate,
            sgstRate = preset.sgstRate,
            igstRate = preset.igstRate,
        )
    }

    fun saveDraftInvoice(onSaved: (String) -> Unit) {
        val currentDraft = _draft.value
        if (currentDraft.clientName.isBlank()) {
            _events.tryEmit("Please enter client name")
            return
        }
        val validItems = currentDraft.items.filter { it.particulars.isNotBlank() }
        if (validItems.isEmpty()) {
            _events.tryEmit("Please add at least one bullion or jewellery item")
            return
        }
        if (currentDraft.invoiceNumber.isBlank()) {
            _events.tryEmit("Invoice number cannot be empty")
            return
        }

        val shop = (shopProfileState.value as? UiState.Success)?.data ?: ShopProfile()
        val totals = InvoiceCalculator.computeTotals(
            items = validItems,
            cgstRate = currentDraft.cgstRate,
            sgstRate = currentDraft.sgstRate,
            igstRate = currentDraft.igstRate,
            lessUrd = currentDraft.lessUrd,
            lessDiscount = currentDraft.lessDiscount,
            lessAdvance = currentDraft.lessAdvance,
            amountReceived = currentDraft.amountReceived,
            autoRoundOff = currentDraft.autoRoundOff,
        )

        viewModelScope.launch {
            _isSaving.value = true
            try {
                var resolvedClientId = currentDraft.clientId
                if (resolvedClientId.isBlank() && currentDraft.saveNewClientProfile) {
                    val newClient = ClientProfile(
                        name = currentDraft.clientName,
                        phone = currentDraft.clientPhone,
                        email = currentDraft.clientEmail,
                        address = currentDraft.clientAddress,
                        cityPin = currentDraft.clientCityPin,
                        gstin = currentDraft.clientGstin,
                        pan = currentDraft.clientPan,
                        aadhar = currentDraft.clientAadhar,
                    )
                    repository.saveClient(newClient).onSuccess { savedId ->
                        resolvedClientId = savedId
                    }
                }

                val invoice = BullionInvoice(
                    id = currentDraft.editingInvoiceId,
                    userId = currentUserId,
                    invoiceNumber = currentDraft.invoiceNumber.trim(),
                    invoiceDateEpochMs = currentDraft.invoiceDateEpochMs,
                    invoiceDateDisplay = InvoiceCalculator.formatDateDisplay(currentDraft.invoiceDateEpochMs),
                    transactionType = currentDraft.transactionType.name,
                    client = InvoiceClient(
                        clientId = resolvedClientId,
                        name = currentDraft.clientName.trim(),
                        phone = currentDraft.clientPhone.trim(),
                        email = currentDraft.clientEmail.trim(),
                        address = currentDraft.clientAddress.trim(),
                        cityPin = currentDraft.clientCityPin.trim(),
                        gstin = currentDraft.clientGstin.trim().ifBlank { "NA" },
                        pan = currentDraft.clientPan.trim().uppercase(),
                        aadhar = currentDraft.clientAadhar.trim(),
                    ),
                    shop = shop.toInvoiceShop(),
                    items = validItems,
                    totals = totals,
                    paymentMode = currentDraft.paymentMode,
                    narration = currentDraft.narration,
                    urdDocNo = currentDraft.urdDocNo,
                    electronicRefNo = currentDraft.electronicRefNo,
                    amountInWords = InvoiceCalculator.amountToIndianWords(totals.netPayable),
                )

                val nextCounter = if (currentDraft.editingInvoiceId.isBlank()) {
                    shop.nextInvoiceNumber + 1L
                } else {
                    null
                }

                repository.saveInvoice(invoice, nextCounter)
                    .onSuccess { invoiceId ->
                        _events.tryEmit("Invoice ${invoice.invoiceNumber} saved")
                        onSaved(invoiceId)
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to save invoice")
                    }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateInvoicePayment(
        invoice: BullionInvoice,
        newAmountReceived: Double,
        paymentMode: String,
        electronicRefNo: String,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.updateInvoicePayment(invoice, newAmountReceived, paymentMode, electronicRefNo)
                    .onSuccess { _events.tryEmit("Payment updated for ${invoice.invoiceNumber}") }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update payment") }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deleteInvoice(invoiceId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.deleteInvoice(invoiceId)
                    .onSuccess {
                        _events.tryEmit("Invoice deleted")
                        onDeleted()
                    }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete invoice") }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun saveClient(client: ClientProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.saveClient(client)
                    .onSuccess { _events.tryEmit("Client profile saved") }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save client") }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deleteClient(clientId: String) {
        viewModelScope.launch {
            repository.deleteClient(clientId)
                .onSuccess { _events.tryEmit("Client removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete client") }
        }
    }

    fun saveTaxPreset(preset: TaxPreset) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.saveTaxPreset(preset)
                    .onSuccess { _events.tryEmit("Tax rate preset saved") }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save tax preset") }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deleteTaxPreset(presetId: String) {
        viewModelScope.launch {
            repository.deleteTaxPreset(presetId)
                .onSuccess { _events.tryEmit("Tax preset removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete tax preset") }
        }
    }

    fun saveShopProfile(profile: ShopProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.saveShopProfile(profile)
                    .onSuccess { _events.tryEmit("Shop profile & bullion rates updated") }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save shop profile") }
            } finally {
                _isSaving.value = false
            }
        }
    }

    companion object {
        private const val TAG = "GoldLedgerVM"
        private const val STOP_TIMEOUT_MS = 5000L

        fun todayStartEpochMs(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        fun isSameDay(aEpochMs: Long, bEpochMs: Long): Boolean {
            val c1 = Calendar.getInstance().apply { timeInMillis = aEpochMs }
            val c2 = Calendar.getInstance().apply { timeInMillis = bEpochMs }
            return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
        }
    }
}
