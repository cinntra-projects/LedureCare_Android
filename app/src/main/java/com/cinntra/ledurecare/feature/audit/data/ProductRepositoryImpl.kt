package com.cinntra.ledurecare.feature.audit.data

import com.cinntra.ledurecare.BuildConfig
import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.BusinessPartnerServer
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.audit.domain.Product
import com.cinntra.ledurecare.feature.audit.domain.ProductRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/** One entry of `data` in the `item/bp_order_items` answer. */
@Serializable
data class BpItemDto(
    val ItemCode: String? = null,
    val ItemName: String? = null,
    val UnitPrice: String? = null,
    val Discount: String? = null,
    val HSN: String? = null,
    val UoS: String? = null,
    val U_GST: String? = null,
    val TaxCode: String? = null,
    /** Number or text on the wire. */
    val PriceType: JsonPrimitive? = null,
    val Status: String? = null,
    /** Warranty in months; empty or missing when the item has no fixed warranty. Number or text on the wire. */
    val U_UTL_WD: JsonPrimitive? = null,
    /** The discount of a flat-rate item. Number or text on the wire. */
    val U_CIS_AD: JsonPrimitive? = null,
    /** MRP-rate items: the special discount percent; 0 or less means there is none. Number or text on the wire. */
    val U_UTL_SPCL: JsonPrimitive? = null,
    /** MRP-rate items: the dealer discount percent. Number or text on the wire. */
    val U_UTL_DLRD: JsonPrimitive? = null,
)

/** `U_UTL_WD` as a whole number of months; null when it is empty or not a number. */
internal fun BpItemDto.warrantyMonths(): Int? =
    U_UTL_WD?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.toInt()?.takeIf { it >= 0 }

/** The price type says "flat rate" however it is spelled: FLATRATE, Flat Rate, flat_rate. */
internal fun String?.isFlatRate(): Boolean =
    this?.lowercase()?.filter(Char::isLetter)?.contains("flatrate") == true

/** The price type says "MRP rate" however it is spelled: MRPRATE, MRP Rate, mrp_rate. */
internal fun String?.isMrpRate(): Boolean =
    this?.lowercase()?.filter(Char::isLetter)?.contains("mrprate") == true

private fun JsonPrimitive?.number(): java.math.BigDecimal? = this?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.toBigDecimalOrNull()

/**
 * The discount percent of an MRP-rate item. With no special discount (`U_UTL_SPCL` 0 or less, or missing) it is the
 * dealer discount `U_UTL_DLRD` as it is. With one (even 0.1), both are applied one after the other on the MRP, the
 * special one on the already discounted price, and the result is the one percentage of the MRP that both together
 * take off: 100 - (100 - dealer) * (100 - special) / 100. They are not added. Null if `U_UTL_DLRD` is missing.
 */
internal fun BpItemDto.mrpDiscount(): String? {
    val dealer = U_UTL_DLRD.number() ?: return null
    val special = U_UTL_SPCL.number() ?: java.math.BigDecimal.ZERO
    if (special.signum() <= 0) return U_UTL_DLRD?.contentOrNull?.trim()
    val hundred = java.math.BigDecimal(100)
    // Divide with an explicit precision: plain `/` keeps the scale of the dividend and rounds 79.92 to 79.9.
    val left = ((hundred - dealer) * (hundred - special)).divide(hundred, 10, java.math.RoundingMode.HALF_UP)
    return (hundred - left).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}

/**
 * The discount of the item, by its price type. A flat-rate item carries it in `U_CIS_AD` (its `Discount` if that is
 * missing); an MRP-rate item works it out from `U_UTL_DLRD` and `U_UTL_SPCL` ([mrpDiscount]); any other item uses `Discount`.
 */
internal fun BpItemDto.itemDiscount(): String? {
    val plain = Discount?.takeIf { it.isNotBlank() }
    val type = PriceType?.contentOrNull
    return when {
        type.isFlatRate() -> U_CIS_AD?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: plain
        type.isMrpRate() -> mrpDiscount() ?: plain
        else -> plain
    }
}

/** Null for an entry without a code, or one the server marks inactive (`tNO`). */
internal fun BpItemDto.toProduct(): Product? {
    val code = ItemCode?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (Status.equals("tNO", ignoreCase = true)) return null
    return Product(
        code = code,
        name = ItemName?.trim().orEmpty().ifEmpty { code },
        unitPrice = UnitPrice?.takeIf { it.isNotBlank() },
        discount = itemDiscount(),
        hsn = HSN?.takeIf { it.isNotBlank() },
        uom = UoS?.takeIf { it.isNotBlank() },
        gst = U_GST?.takeIf { it.isNotBlank() },
        taxCode = TaxCode?.takeIf { it.isNotBlank() },
        priceType = PriceType?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
        warrantyMonths = warrantyMonths(),
    )
}

internal fun JsonElement.toProducts(json: Json): List<Product> = findArray().mapNotNull { element ->
    runCatching { json.decodeFromJsonElement(BpItemDto.serializer(), element) }.getOrNull()?.toProduct()
}

const val PRODUCT_PAGE_SIZE = 20

class ProductRepositoryImpl @Inject constructor(
    private val api: ProductApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ProductRepository {

    override suspend fun search(cardCode: String, text: String): AppResult<List<Product>> =
        safeCall(io) {
            api.searchItems(
                BpItemsRequest(CardCode = cardCode, SearchText = text.takeIf { it.isNotBlank() }, PageNo = 1, MaxSize = PRODUCT_PAGE_SIZE)
            ).toProducts(json)
        }
}

/** Sample items for when `USE_STATIC_PRODUCTS` is on. */
@Singleton
class FakeProductRepository @Inject constructor() : ProductRepository {
    override suspend fun search(cardCode: String, text: String): AppResult<List<Product>> =
        AppResult.Success(
            SampleAuditCatalog.products.filter {
                it.code.contains(text, ignoreCase = true) || it.name.contains(text, ignoreCase = true)
            }.take(PRODUCT_PAGE_SIZE)
        )
}

@Module
@InstallIn(SingletonComponent::class)
object ProductModule {

    @Provides
    @Singleton
    fun provideProductApi(@BusinessPartnerServer retrofit: Retrofit): ProductApi = retrofit.create(ProductApi::class.java)

    @Provides
    @Singleton
    fun provideProductRepository(
        real: Provider<ProductRepositoryImpl>,
        fake: Provider<FakeProductRepository>,
    ): ProductRepository = if (BuildConfig.USE_STATIC_PRODUCTS) fake.get() else real.get()
}
