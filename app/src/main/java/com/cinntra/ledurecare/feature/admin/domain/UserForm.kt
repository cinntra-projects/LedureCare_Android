package com.cinntra.ledurecare.feature.admin.domain

import com.cinntra.ledurecare.core.common.AppResult
import javax.inject.Inject

/** A branch a user can be assigned to; [sapCode] is the branch id on the SAP side (`BPLId`). */
data class Branch(val sapCode: String, val name: String)

/** A business-partner zone a user can be assigned to. */
data class Zone(val name: String)

interface LookupRepository {
    suspend fun getBranches(): AppResult<List<Branch>>
    suspend fun getZones(): AppResult<List<Zone>>
}

class GetBranchesUseCase @Inject constructor(private val repository: LookupRepository) {
    suspend operator fun invoke(): AppResult<List<Branch>> = repository.getBranches()
}

class GetZonesUseCase @Inject constructor(private val repository: LookupRepository) {
    suspend operator fun invoke(): AppResult<List<Zone>> = repository.getZones()
}

/** What the Add user form collects. */
data class UserForm(
    val name: String = "",
    val email: String = "",
    val role: RoleOption? = null,
    val phone: String = "",
    val employeeCode: String = "",
    val password: String = "",
    val zones: Set<String> = emptySet(),
    val branches: Set<String> = emptySet(),
) {
    /** The required fields that are empty or wrong; empty when the form can be saved. */
    fun missing(): Set<UserField> = buildSet {
        if (name.isBlank()) add(UserField.Name)
        if (!email.trim().matches(EMAIL)) add(UserField.Email)
        if (role == null) add(UserField.Role)
        if (phone.isBlank()) add(UserField.Phone)
        if (password.isBlank()) add(UserField.Password)
        if (zones.isEmpty()) add(UserField.Zones)
        if (branches.isEmpty()) add(UserField.Branches)
    }

    private companion object {
        val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
    }
}

enum class UserField { Name, Email, Role, Phone, Password, Zones, Branches }
