package com.example.dorm.data.server

internal fun canChangeAdminRole(actorId: Int, actorRole: String, targetId: Int): Boolean =
    actorRole == "ROOT_ADMIN" && actorId != targetId
