package com.johnmanko.app.steamboat.data.db

/** One person in a group, with a contact photo when one is saved. */
data class MemberFace(
    val conversationId: Long,
    val matchKey: String,
    val address: String,
    val title: String,
    val photoUri: String?,
    /** True when this number is saved in contacts. */
    val linked: Boolean = false,
)
