package com.cinntra.ledurecare.feature.admin.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.common.IoDispatcher
import com.cinntra.ledurecare.core.common.safeCall
import com.cinntra.ledurecare.core.network.findArray
import com.cinntra.ledurecare.feature.admin.domain.Employee
import com.cinntra.ledurecare.feature.admin.domain.EmployeeFilter
import com.cinntra.ledurecare.feature.admin.domain.EmployeePage
import com.cinntra.ledurecare.feature.admin.domain.EmployeeRepository
import com.cinntra.ledurecare.feature.admin.domain.RoleOption
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton

interface EmployeesApi {
    /** The roles, for the role filter and the Add user form. */
    @GET("api/roles/")
    suspend fun getRoles(): JsonElement

    /** The employees, one page at a time, optionally for one role (its id) and/or only active or inactive ones. */
    @GET("api/employees/")
    suspend fun getEmployees(
        @Query("page") page: Int? = null,
        @Query("page_size") pageSize: Int? = null,
        @Query("role") role: Int? = null,
        @Query("is_active") isActive: Boolean? = null,
    ): JsonElement
}

@Serializable
data class EmployeeRoleDto(val id: Int? = null, val name: String? = null, val code: String? = null)

@Serializable
data class EmployeeBranchDto(val name: String? = null)

@Serializable
data class EmployeeDto(
    val id: Int = 0,
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val role: EmployeeRoleDto? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_self") val isSelf: Boolean = false,
    val zone: List<String> = emptyList(),
    val branchDetails: List<EmployeeBranchDto> = emptyList(),
)

internal fun EmployeeDto.toDomain() = Employee(
    id = id,
    name = name.orEmpty(),
    email = email.orEmpty(),
    phone = phone.orEmpty(),
    roleId = role?.id,
    roleName = role?.name.orEmpty(),
    roleCode = role?.code.orEmpty(),
    isActive = isActive,
    isSelf = isSelf,
    zones = zone,
    branches = branchDetails.mapNotNull { it.name?.takeIf(String::isNotBlank) },
)

internal fun JsonElement.toEmployees(json: Json): List<Employee> = findArray().mapNotNull {
    runCatching { json.decodeFromJsonElement(EmployeeDto.serializer(), it) }.getOrNull()?.toDomain()
}

private fun JsonElement.dataNumber(key: String): Int? =
    (((this as? JsonObject)?.get("data") as? JsonObject)?.get(key) as? JsonPrimitive)?.intOrNull

@Singleton
class EmployeeRepositoryImpl @Inject constructor(
    private val api: EmployeesApi,
    private val json: Json,
    @IoDispatcher private val io: CoroutineDispatcher,
) : EmployeeRepository {

    override suspend fun getEmployees(page: Int, pageSize: Int, filter: EmployeeFilter): AppResult<EmployeePage> = safeCall(io) {
        val body = api.getEmployees(page = page, pageSize = pageSize, role = filter.roleId, isActive = filter.isActive)
        val items = body.toEmployees(json)
        EmployeePage(
            items = items,
            page = body.dataNumber("current_page") ?: page,
            totalPages = body.dataNumber("total_pages") ?: 1,
            totalCount = body.dataNumber("count") ?: items.size,
        )
    }

    override suspend fun getRoles(): AppResult<List<RoleOption>> = safeCall(io) { api.getRoles().toRoles(json) }
}

@Serializable
data class RoleDto(
    val id: Int = 0,
    val name: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
)

/** The active roles of the `api/roles/` answer, in the order the server sent them. */
internal fun JsonElement.toRoles(json: Json): List<RoleOption> = findArray().mapNotNull { element ->
    val dto = runCatching { json.decodeFromJsonElement(RoleDto.serializer(), element) }.getOrNull() ?: return@mapNotNull null
    val name = dto.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
    if (dto.id <= 0 || !dto.isActive) null else RoleOption(dto.id, name)
}

@Module
@InstallIn(SingletonComponent::class)
object EmployeesProvidesModule {
    @Provides
    @Singleton
    fun provideEmployeesApi(retrofit: Retrofit): EmployeesApi = retrofit.create(EmployeesApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class EmployeesBindsModule {
    @Binds
    abstract fun bindEmployeeRepository(impl: EmployeeRepositoryImpl): EmployeeRepository
}
