package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BullionInvoice
import com.example.data.model.ClientProfile
import com.example.data.model.ShopProfile
import com.example.data.model.TaxPreset
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GoldLedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeShopProfile(userId: String): Flow<ShopProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = userRoot(userId).collection("shopProfiles").document(DEFAULT_SHOP_DOC_ID)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(ShopProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, docRef.path, userId)
                }
        )
    }

    fun observeClients(userId: String): Flow<List<ClientProfile>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = userRoot(userId).collection("clients")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ClientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }

    fun observeTaxPresets(userId: String): Flow<List<TaxPreset>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = userRoot(userId).collection("taxPresets")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TaxPreset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<TaxPreset> { it.defaultPreset }.thenBy { it.name.lowercase() })
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }

    fun observeInvoices(userId: String): Flow<List<BullionInvoice>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = userRoot(userId).collection("invoices")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BullionInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.invoiceDateEpochMs }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }

    private fun rethrowOrLog(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureInitialSetup(userEmail: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shopProfiles/$DEFAULT_SHOP_DOC_ID"
        return try {
            val uid = requireUserId()
            val shopDoc = userRoot(uid).collection("shopProfiles").document(DEFAULT_SHOP_DOC_ID)
            path = shopDoc.path
            val existingShop = shopDoc.get().await()
            if (!existingShop.exists()) {
                val initialShop = ShopProfile(
                    userId = uid,
                    shopName = "My Gold & Bullion House",
                    tagline = "Gold | Silver",
                    email = userEmail.orEmpty(),
                    invoicePrefix = "SB-",
                    nextInvoiceNumber = 1001L,
                    defaultCgstRate = 1.5,
                    defaultSgstRate = 1.5,
                    defaultIgstRate = 0.0,
                    defaultGold24kRate = 8200.0,
                    defaultGold22kRate = 7550.0,
                    defaultSilverRate = 96.0,
                )
                shopDoc.set(initialShop.toCreateMap(uid)).await()
            }

            val presetsCol = userRoot(uid).collection("taxPresets")
            val existingPresets = presetsCol.get().await()
            if (existingPresets.isEmpty) {
                val defaults = listOf(
                    TaxPreset(
                        userId = uid,
                        name = "Intra-State Bullion / Jewellery (3% GST)",
                        cgstRate = 1.5,
                        sgstRate = 1.5,
                        igstRate = 0.0,
                        defaultPreset = true,
                    ),
                    TaxPreset(
                        userId = uid,
                        name = "Inter-State IGST (3%)",
                        cgstRate = 0.0,
                        sgstRate = 0.0,
                        igstRate = 3.0,
                        defaultPreset = false,
                    ),
                    TaxPreset(
                        userId = uid,
                        name = "Making Charges / Job Work (5% GST)",
                        cgstRate = 2.5,
                        sgstRate = 2.5,
                        igstRate = 0.0,
                        defaultPreset = false,
                    ),
                    TaxPreset(
                        userId = uid,
                        name = "URD / Tax-Exempt (0%)",
                        cgstRate = 0.0,
                        sgstRate = 0.0,
                        igstRate = 0.0,
                        defaultPreset = false,
                    ),
                )
                defaults.forEach { preset ->
                    presetsCol.document().set(preset.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveShopProfile(profile: ShopProfile): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shopProfiles/$DEFAULT_SHOP_DOC_ID"
        return try {
            val uid = requireUserId()
            require(profile.shopName.isNotBlank()) { "Shop name cannot be empty" }
            val docRef = userRoot(uid).collection("shopProfiles").document(DEFAULT_SHOP_DOC_ID)
            path = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(profile.toUpdateMap()).await()
            } else {
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveClient(client: ClientProfile): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/clients"
        return try {
            val uid = requireUserId()
            require(client.name.isNotBlank()) { "Client name is required" }
            val clientsCol = userRoot(uid).collection("clients")
            val docRef = if (client.id.isBlank()) clientsCol.document() else clientsCol.document(client.id)
            path = docRef.path
            if (client.id.isBlank()) {
                docRef.set(client.toCreateMap(uid)).await()
            } else {
                docRef.update(client.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteClient(clientId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/clients/$clientId"
        return try {
            val uid = requireUserId()
            require(clientId.isNotBlank()) { "Client ID must not be blank" }
            val docRef = userRoot(uid).collection("clients").document(clientId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTaxPreset(preset: TaxPreset): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/taxPresets"
        return try {
            val uid = requireUserId()
            require(preset.name.isNotBlank()) { "Tax preset name is required" }
            val presetsCol = userRoot(uid).collection("taxPresets")
            val docRef = if (preset.id.isBlank()) presetsCol.document() else presetsCol.document(preset.id)
            path = docRef.path

            if (preset.defaultPreset) {
                val existing = presetsCol.get().await()
                for (doc in existing.documents) {
                    if (doc.id != docRef.id && doc.getBoolean("defaultPreset") == true) {
                        doc.reference.update(
                            mapOf(
                                "defaultPreset" to false,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                }
            }

            if (preset.id.isBlank()) {
                docRef.set(preset.toCreateMap(uid)).await()
            } else {
                docRef.update(preset.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTaxPreset(presetId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/taxPresets/$presetId"
        return try {
            val uid = requireUserId()
            require(presetId.isNotBlank()) { "Tax preset ID must not be blank" }
            val docRef = userRoot(uid).collection("taxPresets").document(presetId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveInvoice(
        invoice: BullionInvoice,
        incrementShopCounterTo: Long? = null,
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/invoices"
        return try {
            val uid = requireUserId()
            require(invoice.client.name.isNotBlank()) { "Client name is required" }
            require(invoice.invoiceNumber.isNotBlank()) { "Invoice number is required" }
            require(invoice.items.isNotEmpty()) { "At least one bullion line item is required" }

            val invoicesCol = userRoot(uid).collection("invoices")
            val isNew = invoice.id.isBlank()
            val docRef = if (isNew) invoicesCol.document() else invoicesCol.document(invoice.id)
            path = docRef.path

            if (isNew) {
                docRef.set(invoice.toCreateMap(uid)).await()
                if (incrementShopCounterTo != null && incrementShopCounterTo >= 1L) {
                    val shopRef = userRoot(uid).collection("shopProfiles").document(DEFAULT_SHOP_DOC_ID)
                    val shopSnap = shopRef.get().await()
                    if (shopSnap.exists()) {
                        shopRef.update(
                            mapOf(
                                "nextInvoiceNumber" to incrementShopCounterTo.coerceIn(1L, 9999999L),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                }
            } else {
                docRef.update(invoice.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInvoicePayment(
        invoice: BullionInvoice,
        newAmountReceived: Double,
        paymentMode: String,
        electronicRefNo: String,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/invoices/${invoice.id}"
        return try {
            val uid = requireUserId()
            require(invoice.id.isNotBlank()) { "Invoice ID must not be blank" }
            val docRef = userRoot(uid).collection("invoices").document(invoice.id)
            path = docRef.path
            val safeReceived = newAmountReceived.coerceAtLeast(0.0)
            val newDue = (invoice.totals.netPayable - safeReceived).coerceAtLeast(0.0)
            val updatedTotals = invoice.totals.copy(
                amountReceived = com.example.data.model.InvoiceCalculator.round2(safeReceived),
                amountDue = com.example.data.model.InvoiceCalculator.round2(newDue),
            )
            docRef.update(
                mapOf(
                    "totals" to updatedTotals.toMap(),
                    "paymentMode" to paymentMode.trim().take(60),
                    "electronicRefNo" to electronicRefNo.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInvoice(invoiceId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/invoices/$invoiceId"
        return try {
            val uid = requireUserId()
            require(invoiceId.isNotBlank()) { "Invoice ID must not be blank" }
            val docRef = userRoot(uid).collection("invoices").document(invoiceId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_SHOP_DOC_ID = "default"
    }
}
