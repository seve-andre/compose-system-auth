package com.mitch.systemauth

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mitch.systemauth.ui.theme.BiometricTheme

class MainActivity : AppCompatActivity() {

    private val authManager by lazy {
        SystemAuthenticationManagerCompat(
            activity = this,
            biometricManager = BiometricManager.from(this.applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            BiometricTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    var authResult by remember { mutableStateOf<SystemAuthenticationResult?>(null) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(visible = authResult != null) {
                            when (val result = authResult) {
                                SystemAuthenticationResult.Error.Canceled -> Text("Authentication canceled")
                                is SystemAuthenticationResult.Error.GenericError -> Text("Authentication error: ${result.errorMessage}")
                                is SystemAuthenticationResult.Error.AuthenticationFailed -> Text("Authentication failed: ${result.errorMessage}")
                                SystemAuthenticationResult.Error.AuthenticationNotSet -> Text("No security set")
                                SystemAuthenticationResult.Success -> Text("Authentication successful")
                                null -> Unit
                            }
                        }

                        Button(
                            onClick = {
                                authManager.authenticate(
                                    onResult = { result ->
                                        Log.d("MainActivity", "Auth result: $result")
                                        authResult = result
                                    },
                                    title = "Authentication Required",
                                    description = "Please confirm your identity to proceed"
                                )
                            }
                        ) {
                            Text(text = "Authenticate")
                        }
                    }
                }
            }
        }
    }
}
