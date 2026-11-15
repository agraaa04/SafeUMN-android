package org.umn.projectuts.data

object UserSession {
    var userId: Int? = null

    fun requireUserId(): Int =
        userId ?: throw IllegalStateException("Belum login")

    fun clear() {
        userId = null
    }
}
