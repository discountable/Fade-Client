package com.fade.client.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fade.client.ui.SessionViewModel
import com.fade.client.ui.components.FadeButton
import com.fade.client.ui.components.FadeCard
import com.fade.client.ui.components.fadeFieldColors
import com.fade.client.ui.theme.*

@Composable
fun AuthScreen(vm: SessionViewModel) {
    var register by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        FadeCard(Modifier.widthIn(max = 400.dp).padding(top = 12.dp)) {
            Text(if (register) "Create account" else "Sign in", style = MaterialTheme.typography.headlineSmall)
            Text(
                "With an account you can add friends and see who's online.",
                color = FadeDim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )
            OutlinedTextField(
                user, { user = it }, label = { Text("Username") }, singleLine = true,
                shape = RoundedCornerShape(12.dp), colors = fadeFieldColors(), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                pass, { pass = it }, label = { Text("Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(12.dp), colors = fadeFieldColors(), modifier = Modifier.fillMaxWidth()
            )
            vm.message?.let { Text(it, color = FadeRed, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
            Spacer(Modifier.height(14.dp))
            FadeButton(
                if (vm.loading) "One moment…" else if (register) "Create account" else "Sign in",
                { if (register) vm.register(user, pass) else vm.login(user, pass) },
                enabled = !vm.loading && user.isNotBlank() && pass.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { register = !register; vm.clearMessage() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (register) "I already have an account" else "I don't have an account yet", color = FadeDim)
            }
        }
    }
}
