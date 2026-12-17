package id.antasari.p06.wargahub.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun WelcomeScreen(start: () -> Unit) {
    var privacy by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Page {
            Spacer(Modifier.height(20.dp))
            Icon(
                Icons.Default.Shield,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                "WargaHub",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.testTag("welcome")
            )
            Text(
                "Catat masalah lingkungan. Kelola dengan lebih tertata.",
                style = MaterialTheme.typography.titleLarge
            )
            InfoCard(
                "Satu tempat untuk laporan",
                "Buat, baca, dan perbarui laporan lokal Anda."
            )
            InfoCard(
                "Peran yang jelas",
                "Warga mengelola laporan sendiri; petugas mengubah status simulasi."
            )
            Text("Demo praktikum lokal — belum terhubung ke kelurahan.")
            Action("Mulai", "mulai", click = start)
            TextButton(onClick = { privacy = true }) { Text("Baca privasi aplikasi") }
        }
    }
    if (privacy) PrivacyDialog { privacy = false }
}

@Composable
fun LoginScreen(
    busy: Boolean,
    error: String?,
    submit: (String, String) -> Unit,
    back: () -> Unit
) {
    BackHandler(enabled = busy) { }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    Page {
        Text("Masuk ke WargaHub", style = MaterialTheme.typography.headlineLarge)
        Text("Gunakan akun demo yang disediakan dosen.")
        OutlinedTextField(
            email,
            { email = it },
            label = { Text("Email demo") },
            singleLine = true,
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("email")
        )
        OutlinedTextField(
            password,
            { password = it },
            label = { Text("Kata sandi") },
            singleLine = true,
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (visible) "Sembunyikan kata sandi" else "Tampilkan kata sandi"
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("password")
        )
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error != null) ErrorText(error, "login_error")
        Action(if (busy) "Memeriksa akun…" else "Masuk", "masuk", !busy) {
            submit(email, password)
        }
        TextButton(onClick = back, enabled = !busy) { Text("Kembali") }
        InfoCard(
            "Akun latihan",
            "nadia@demo.local, raka@demo.local, atau petugas@demo.local. " +
                "Kata sandi latihan: Warga#062026. Jangan gunakan akun/data pribadi."
        )
    }
}
