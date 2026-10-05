package com.fade.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.theme.*

@Composable
fun AuthScreen(vm: SessionViewModel) {
    var register by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(FadePanel),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (register) "Create account" else "Sign in", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("With an account you can add friends and see who's online.", color = FadeDim, fontSize = 13.sp)
            OutlinedTextField(user, { user = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                pass, { pass = it }, label = { Text("Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
            )
            vm.message?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            Button(
                onClick = { if (register) vm.register(user, pass) else vm.login(user, pass) },
                enabled = !vm.loading && user.isNotBlank() && pass.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = FadeAccent, contentColor = FadeBg)
            ) { Text(if (vm.loading) "One moment…" else if (register) "Create account" else "Sign in") }
            TextButton(onClick = { register = !register; vm.clearMessage() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (register) "I already have an account" else "I don't have an account yet", color = FadeAccent)
            }
        }
    }
}

    }
}
