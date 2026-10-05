package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.OnlineGreen
import com.fade.client.ui.theme.*

@Composable
fun FriendsScreen(vm: SessionViewModel) {
    if (vm.username == null) { AuthScreen(vm); return }

    var name by remember { mutableStateOf("") }
    val data = vm.friends

    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(FadePanel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                name, { name = it }, label = { Text("Nombre de usuario") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { vm.addFriend(name); name = "" },
                enabled = name.isNotBlank() && !vm.loading,
                colors = ButtonDefaults.buttonColors(containerColor = FadeAccent, contentColor = FadeBg)
            ) { Text("Agregar amigo") }
        }
        vm.message?.let { Text(it, color = FadeDim, fontSize = 13.sp) }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (data.incoming.isNotEmpty()) {
                item { Header("Solicitudes recibidas") }
                items(data.incoming) { n ->
                    PersonRow(n, "Quiere ser tu amigo", null) {
                        TextButton(onClick = { vm.acceptFriend(n) }) { Text("Aceptar", color = FadeAccent) }
                        TextButton(onClick = { vm.removeFriend(n) }) { Text("Rechazar", color = FadeDim) }
                    }
                }
            }
            item { Header("Amigos (${data.friends.count { it.online }} en línea)") }
            if (data.friends.isEmpty()) {
                item { Text("Aún no tienes amigos. Envía una solicitud con su nombre de usuario.", color = FadeDim, fontSize = 13.sp) }
            }
            items(data.friends) { f ->
                PersonRow(f.username, if (f.online) "En línea" else "Desconectado", f.online) {
                    TextButton(onClick = { vm.removeFriend(f.username) }) { Text("Eliminar", color = FadeDim) }
                }
            }
            if (data.outgoing.isNotEmpty()) {
                item { Header("Solicitudes enviadas") }
                items(data.outgoing) { n ->
                    PersonRow(n, "Pendiente", null) {
                        TextButton(onClick = { vm.removeFriend(n) }) { Text("Cancelar", color = FadeDim) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
}

@Composable
private fun PersonRow(name: String, status: String, online: Boolean?, actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FadePanel2).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (online != null) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(if (online) OnlineGreen else FadeDim))
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(name)
            Text(status, color = FadeDim, fontSize = 12.sp)
        }
        actions()
    }
}
