package com.fade.client.data

data class Friend(val username: String, val online: Boolean)

data class FriendsData(
    val friends: List<Friend> = emptyList(),
    val incoming: List<String> = emptyList(),
    val outgoing: List<String> = emptyList()
)
