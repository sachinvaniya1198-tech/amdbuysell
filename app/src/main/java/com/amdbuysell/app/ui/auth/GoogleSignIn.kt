package com.amdbuysell.app.ui.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.amdbuysell.app.BuildConfig
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions

@Composable
fun GoogleSignInButton(onToken: (String) -> Unit) {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) return
    val ctx = LocalContext.current
    val client = GoogleSignIn.getClient(
        ctx,
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(BuildConfig.GOOGLE_WEB_CLIENT_ID).requestEmail().build(),
    )
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        runCatching { GoogleSignIn.getSignedInAccountFromIntent(res.data).result.idToken }
            .getOrNull()?.let(onToken)
    }
    OutlinedButton({ launcher.launch(client.signInIntent) }, modifier = Modifier) { Text("Continue with Google") }
}
