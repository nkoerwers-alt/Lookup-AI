
package com.lookupai

import android.os.Build
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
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
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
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

            LucidMaterialTheme {
                androidx.compose.foundation.layout.Box {
                    ChatScreen(
                        viewModel = viewModel,
                        onGoogleSignIn = { signInWithGoogle(viewModel) },
                        onSignOut = {
                            lifecycleScope.launch {
                                try {
                                    credentialManager.clearCredentialState(
                                        androidx.credentials.ClearCredentialStateRequest()
                                    )
                                } catch (_: Exception) {
                                    // Continue with local sign-out.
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

    private suspend fun signInWithGoogle(viewModel: ChatViewModel) {

        val googleOption = GetGoogleIdOption.Builder()
            .setServerClientId(GOOGLE_WEB_CLIENT_ID)
            .setFilterByAuthorizedAccounts(false)
            .build()

        val normalRequest = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        suspend fun explicitGoogleSignIn(): androidx.credentials.Credential {
            val signInOption = GetSignInWithGoogleOption.Builder(
                serverClientId = GOOGLE_WEB_CLIENT_ID
            ).build()

            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            return credentialManager.getCredential(
                context = this@MainActivity,
                request = fallbackRequest
            ).credential
        }

        val credential = try {
            credentialManager.getCredential(
                context = this,
                request = normalRequest
            ).credential
        } catch (_: NoCredentialException) {
            // No saved/authorized credential: show Google's explicit sign-in flow.
            explicitGoogleSignIn()
        } catch (error: GetCredentialCancellationException) {
            // Google Play services can report a failed account re-authentication
            // as status 16. Clear the provider session only for that specific
            // failure, then offer the explicit Google sign-in flow once.
            if (!error.message.orEmpty().contains("Account reauth failed", ignoreCase = true)) {
                throw error
            }

            try {
                credentialManager.clearCredentialState(
                    androidx.credentials.ClearCredentialStateRequest()
                )
            } catch (_: Exception) {
                // The explicit sign-in attempt below is still worth trying.
            }

            explicitGoogleSignIn()
        }

        if (
            credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
            AIClient.signInWithGoogle(googleCredential.idToken)
            viewModel.onGoogleSignedIn()
        } else {
            throw Exception("Google did not return a valid ID token.")
        }
    }}
