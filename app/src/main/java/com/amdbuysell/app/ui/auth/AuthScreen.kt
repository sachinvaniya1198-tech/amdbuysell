package com.amdbuysell.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amdbuysell.app.core.Validators
import com.amdbuysell.app.data.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUi(val loading: Boolean = false, val error: String? = null, val info: String? = null)

@HiltViewModel
class AuthViewModel @Inject constructor(private val repo: AuthRepository) : ViewModel() {
    private val _ui = MutableStateFlow(AuthUi())
    val ui = _ui.asStateFlow()

    fun submit(register: Boolean, name: String, email: String, pass: String, onDone: () -> Unit) {
        val err = when {
            register && name.trim().length < 2 -> "Enter your name"
            !Validators.isValidEmail(email) -> "Enter a valid email"
            register && !Validators.isValidPassword(pass) -> "Password: 8+ characters with letters and digits"
            !register && pass.isEmpty() -> "Enter your password"
            else -> null
        }
        if (err != null) { _ui.value = AuthUi(error = err); return }
        viewModelScope.launch {
            _ui.value = AuthUi(loading = true)
            val r = if (register) repo.signUp(name, email, pass) else repo.signIn(email, pass)
            r.onSuccess { _ui.value = AuthUi(); onDone() }
                .onFailure { _ui.value = AuthUi(error = it.message ?: "Authentication failed") }
        }
    }

    fun google(idToken: String, onDone: () -> Unit) = viewModelScope.launch {
        _ui.update { it.copy(loading = true, error = null) }
        repo.signInWithGoogle(idToken).onSuccess { _ui.value = AuthUi(); onDone() }
            .onFailure { e -> _ui.value = AuthUi(error = e.message) }
    }

    fun reset(email: String) {
        if (!Validators.isValidEmail(email)) { _ui.value = AuthUi(error = "Enter your email first"); return }
        viewModelScope.launch {
            repo.resetPassword(email).onSuccess { _ui.value = AuthUi(info = "Password reset email sent") }
                .onFailure { _ui.value = AuthUi(error = it.message) }
        }
    }
}

@Composable
fun AuthScreen(onAuthenticated: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsState()
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Text("AmdBuySell", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text("Buy & sell in Ahmedabad", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        if (register) OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        ui.info?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Button({ vm.submit(register, name, email, pass, onAuthenticated) }, enabled = !ui.loading, modifier = Modifier.fillMaxWidth()) {
            if (ui.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(if (register) "Create account" else "Log in")
        }
        TextButton({ register = !register }) { Text(if (register) "Have an account? Log in" else "New here? Create account") }
        if (!register) TextButton({ vm.reset(email) }) { Text("Forgot password?") }
        // Google sign-in: wired in GoogleSignInButton once GOOGLE_WEB_CLIENT_ID is configured (docs/SETUP.md).
        GoogleSignInButton(onToken = { vm.google(it, onAuthenticated) })
    }
}
