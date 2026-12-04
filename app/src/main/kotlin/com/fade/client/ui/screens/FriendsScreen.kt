package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.*
import com.fade.client.ui.theme.*

/** Account page: sign-in when logged out, otherwise the friends list. */
@Composable
fun FriendsScreen(vm: SessionViewModel) {
    val user = vm.username
    if (user == null) { AuthScreen(vm); return }

    var name by remember { mutableStateOf("") }
    val data = vm.friends

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "header") {
            ScreenHeader("Account", "Signed in as $user") {
                FadeGhostButton("Sign out", { vm.logout() })
            }
        }
        item(key = "add") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Add a friend", Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FadeField(name, { name = it }, "Username", Modifier.weight(1f))
                    FadeButton("Send request", { vm.addFriend(name); name = "" }, enabled = name.isNotBlank() && !vm.loading)
                }
                vm.message?.let { Text(it, color = FadeDim, fontSize = 13.sp) }
            }
        }

        if (data.incoming.isNotEmpty()) {
            item(key = "inHeader") { SectionLabel("Incoming requests", Modifier.padding(top = 8.dp)) }
            item(key = "in") {
                PeopleGroup(data.incoming) { n ->
                    PersonRow(n, "Wants to be your friend", null) {
                        TextButton(onClick = { vm.removeFriend(n) }) { Text("Decline", color = FadeDim) }
                        FadeButton("Accept", { vm.acceptFriend(n) })
                    }
                }
            }
        }

        item(key = "friendsHeader") {
            SectionLabel("Friends · ${data.friends.count { it.online }} online", Modifier.padding(top = 8.dp))
        }
        item(key = "friends") {
            if (data.friends.isEmpty()) {
                FadeGroup {
                    Text(
                        "No friends yet. Send a request using their username.", color = FadeDim, fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                PeopleGroup(data.friends) { f ->
                    PersonRow(f.username, if (f.online) "Online" else "Offline", f.online) {
                        TextButton(onClick = { vm.removeFriend(f.username) }) { Text("Remove", color = FadeDim) }
                    }
                }
            }
        }

        if (data.outgoing.isNotEmpty()) {
            item(key = "outHeader") { SectionLabel("Sent requests", Modifier.padding(top = 8.dp)) }
            item(key = "out") {
                PeopleGroup(data.outgoing) { n ->
                    PersonRow(n, "Pending", null) {
                        TextButton(onClick = { vm.removeFriend(n) }) { Text("Cancel", color = FadeDim) }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> PeopleGroup(people: List<T>, row: @Composable (T) -> Unit) {
    FadeGroup {
        people.forEachIndexed { i, p ->
            if (i > 0) FadeGroupDivider()
            row(p)
        }
    }
}

@Composable
private fun PersonRow(name: String, status: String, online: Boolean?, actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(FadePanel2),
            contentAlignment = Alignment.Center
        ) { Text(name.take(1).uppercase(), fontWeight = FontWeight.SemiBold, color = Color.White) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.SemiBold, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (online != null) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (online) FadeGreen else FadeMuted))
                    Spacer(Modifier.width(6.dp))
                }
                Text(status, color = FadeDim, fontSize = 12.sp)
            }
        }
        actions()
    }
}
