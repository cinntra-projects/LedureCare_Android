package com.cinntra.ledurecare.feature.admin.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.feature.admin.domain.AdminRepository
import com.cinntra.ledurecare.feature.admin.domain.UserForm
import com.cinntra.ledurecare.feature.admin.domain.WarehouseForm
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.POST
import javax.inject.Inject
import javax.inject.Singleton

interface AdminApi {
    @POST("api/warehouses/create/")
    suspend fun createWarehouse(@Body body: CreateWarehouseRequest): JsonElement

    @POST("api/employees/create/")
    suspend fun createEmployee(@Body body: CreateEmployeeRequest): JsonElement
}

/** Body of `POST api/warehouses/create/`. Every field is sent, empty ones as empty text. */
@Serializable
data class CreateWarehouseRequest(
    val name: String,
    @SerialName("corporate_address") val corporateAddress: String,
    @SerialName("corporate_city") val corporateCity: String,
    @SerialName("corporate_state") val corporateState: String,
    @SerialName("corporate_pincode") val corporatePincode: String,
    @SerialName("corporate_country") val corporateCountry: String,
    @SerialName("dispatch_address") val dispatchAddress: String,
    @SerialName("dispatch_city") val dispatchCity: String,
    @SerialName("dispatch_state") val dispatchState: String,
    @SerialName("dispatch_pincode") val dispatchPincode: String,
    @SerialName("dispatch_country") val dispatchCountry: String,
    val email: String,
    val phone: String,
    val pan: String,
    val gstin: String,
    val cin: String,
)

/** Body of `POST api/employees/create/`. `zone` holds zone names and `branch` the SAP branch ids (`BPLId`). */
@Serializable
data class CreateEmployeeRequest(
    val name: String,
    val email: String,
    val phone: String,
    @SerialName("employee_code") val employeeCode: String? = null,
    @SerialName("role_id") val roleId: Int,
    val password: String,
    val zone: List<String>,
    val branch: List<String>,
)

internal fun WarehouseForm.toRequest() = CreateWarehouseRequest(
    name = name.trim(),
    corporateAddress = corporateAddress.trim(),
    corporateCity = corporateCity.trim(),
    corporateState = corporateState,
    corporatePincode = corporatePincode.trim(),
    corporateCountry = corporateCountry.trim(),
    dispatchAddress = dispatchAddress.trim(),
    dispatchCity = dispatchCity.trim(),
    dispatchState = dispatchState,
    dispatchPincode = dispatchPincode.trim(),
    dispatchCountry = dispatchCountry.trim(),
    email = email.trim(),
    phone = phone.trim(),
    pan = pan.trim(),
    gstin = gstin.trim(),
    cin = cin.trim(),
)

/** [branchCodes] are the SAP ids of the chosen branches, in the order of the choice. */
internal fun UserForm.toRequest(branchCodes: List<String>) = CreateEmployeeRequest(
    name = name.trim(),
    email = email.trim(),
    phone = phone.trim(),
    employeeCode = employeeCode.trim().takeIf { it.isNotEmpty() },
    roleId = checkNotNull(role).id,
    password = password,
    zone = zones.sorted(),
    branch = branchCodes,
)

@Singleton
class AdminRepositoryImpl @Inject constructor(
    private val api: AdminApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) : AdminRepository {

    override suspend fun createWarehouse(form: WarehouseForm): AppResult<Unit> = safeCall(io) {
        api.createWarehouse(form.toRequest())
        Unit
    }

    override suspend fun createEmployee(form: UserForm, branchCodes: List<String>): AppResult<Unit> = safeCall(io) {
        api.createEmployee(form.toRequest(branchCodes))
        Unit
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AdminProvidesModule {
    @Provides
    @Singleton
    fun provideAdminApi(retrofit: Retrofit): AdminApi = retrofit.create(AdminApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AdminBindsModule {
    @Binds
    abstract fun bindAdminRepository(impl: AdminRepositoryImpl): AdminRepository
}
