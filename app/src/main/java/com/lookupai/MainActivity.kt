
package com.lookupai

import android.os.Build
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        private const val GOOGLE_WEB_CLIENT_ID =
            "221027867375-rjbep5bfv4208ercuacb2htgrvdifvkf.apps.googleusercontent.com"
    }

    private lateinit var credentialManager: CredentialManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AIClient.initialize(applicationContext)
        credentialManager = CredentialManager.create(this)

        window.statusBarColor = Color.rgb(11, 10, 9)
        window.navigationBarColor = Color.rgb(11, 10, 9)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0

        setContent {
            // viewModel() keeps the chat when the activity is recreated,
            // for example on a rotation or a theme change.
            val viewModel: ChatViewModel = viewModel()

            FennTheme {
                ChatScreen(
                    viewModel = viewModel,
                    onGoogleSignIn = {
                        signInWithGoogle(viewModel)
                    },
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

        val result = try {
            credentialManager.getCredential(
                context = this,
                request = normalRequest
            )
        } catch (_: NoCredentialException) {

            // Fallback: explicitly display Google's sign-in flow.
            val signInOption = GetSignInWithGoogleOption.Builder(
                serverClientId = GOOGLE_WEB_CLIENT_ID
            ).build()

            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            credentialManager.getCredential(
                context = this,
                request = fallbackRequest
            )
        }

        val credential = result.credential

        if (
            credential is CustomCredential &&
            credential.type ==
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCredential =
                GoogleIdTokenCredential.createFrom(credential.data)

            AIClient.signInWithGoogle(googleCredential.idToken)

            viewModel.onGoogleSignedIn()
        } else {
            throw Exception("Google did not return a valid ID token.")
        }
    }
}
