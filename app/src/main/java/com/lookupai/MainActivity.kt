package com.lookupai

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: ChatViewModel by viewModels()

    companion object {
        private const val GOOGLE_WEB_CLIENT_ID =
            "221027867375-rjbep5bfv4208ercuacb2htgrvdifvkf.apps.googleusercontent.com"
    }

    private lateinit var credentialManager: CredentialManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashDiagnostics.install(applicationContext)
        AIClient.initialize(applicationContext)
        credentialManager = CredentialManager.create(this)

        window.statusBarColor = Color.rgb(0, 0, 0)
        window.navigationBarColor = Color.rgb(0, 0, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0

        setContent {
            val clipboard = LocalClipboardManager.current
            var crashReport by remember {
                mutableStateOf(CrashDiagnostics.read(applicationContext))
            }
            FennTheme {
                Box {
                    ChatScreen(
                        viewModel = viewModel,
                        onGoogleSignIn = { signInWithGoogle() },
                        onSignOut = {
                            lifecycleScope.launch {
                                try {
                                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                } catch (_: Exception) {
                                    // Local sign-out must still complete.
                                }
                                viewModel.signOut()
                            }
                        }
                    )
                    if (!crashReport.isNullOrBlank()) {
                        AlertDialog(
                            onDismissRequest = {
                                CrashDiagnostics.clear(applicationContext)
                                crashReport = null
                            },
                            title = { Text("Fenn crash report") },
                            text = {
                                Text(crashReport.orEmpty(), maxLines = 12, overflow = TextOverflow.Ellipsis)
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(crashReport.orEmpty()))
                                    CrashDiagnostics.clear(applicationContext)
                                    crashReport = null
                                }) { Text("Copy report") }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    CrashDiagnostics.clear(applicationContext)
                                    crashReport = null
                                }) { Text("Close") }
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * The user explicitly tapped the Google button. Use the dedicated
     * Google sign-in flow rather than the passive authorized-account lookup,
     * which is the path currently returning account reauthentication error 16.
     */
    private suspend fun signInWithGoogle() {
        val signInOption = GetSignInWithGoogleOption.Builder(
            serverClientId = GOOGLE_WEB_CLIENT_ID
        ).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val result = try {
            credentialManager.getCredential(context = this, request = request)
        } catch (error: GetCredentialException) {
            val detail = error.message?.takeIf { it.isNotBlank() }
                ?: error.javaClass.simpleName
            throw IllegalStateException("Google sign-in failed: $detail", error)
        }

        val credential = result.credential
        if (
            credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Google did not return a valid ID token.")
        }

        val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
        AIClient.signInWithGoogle(googleCredential.idToken)
        viewModel.onGoogleSignedIn()
    }
}
