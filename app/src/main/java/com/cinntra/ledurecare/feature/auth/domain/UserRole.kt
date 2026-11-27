package com.cinntra.ledurecare.feature.auth.domain

/** The roles the app lays its screens out for. Anything else is treated as [Other] and gets the full layout. */
enum class UserRole {
    ServiceEngineer,
    ServiceCoordinator,
    Warehouse,
    Admin,
    Accounts,
    Other,
    ;

    companion object {
        /**
         * The role of [user], from the login answer's `role.code` (the role name is the fallback).
         * Codes are compared without case, spaces or dashes, so `service_coordinator` and `Service Coordinator` match.
         */
        fun of(user: User?): UserRole {
            val key = listOf(user?.roleCode, user?.roleName)
                .map { it.orEmpty().lowercase().replace(Regex("[^a-z]"), "") }
                .filter { it.isNotEmpty() }
            fun has(vararg names: String) = key.any { k -> names.any { k == it } }
            return when {
                has("serviceengineer") -> ServiceEngineer
                has("servicecoordinator", "coordinator", "coord") -> ServiceCoordinator
                has("warehouse", "warehouseteam") -> Warehouse
                has("admin", "administrator") -> Admin
                has("accounts", "accountsteam", "account", "accountteam") -> Accounts
                else -> Other
            }
        }
    }
}
