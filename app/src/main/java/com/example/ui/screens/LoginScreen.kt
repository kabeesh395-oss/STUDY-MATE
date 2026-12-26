package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val LoginPaper = Color(0xFFF6F5ED)
private val LoginInk = Color(0xFF10372B)
private val LoginAccent = Color(0xFFD0EE55)
private val LoginMuted = Color(0xFFD9E2DA)

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    studyViewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // Never persist a password in saved-instance state.
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailExpanded by remember { mutableStateOf(false) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var googleRequestInFlight by remember { mutableStateOf(false) }

    val isLoading by authViewModel.isLoading.collectAsState()
    val errorMessage by authViewModel.errorMessage.collectAsState()
    val busy = isLoading || googleRequestInFlight

    fun launchGoogleSignIn() {
        if (busy) return
        val clientId = googleWebClientId(context)
        if (clientId == null) {
            Toast.makeText(context, "Google sign-in isn’t configured for this build. Use email or continue as guest.", Toast.LENGTH_LONG).show()
            return
        }
        googleRequestInFlight = true
        coroutineScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
                val credential = credentialManager.getCredential(request = request, context = context).credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data)
                    val authCredential = GoogleAuthProvider.getCredential(token.idToken, null)
                    authViewModel.handleGoogleCredential(authCredential) { studyViewModel.navigateTo("HOME") }
                } else {
                    Toast.makeText(context, "No Google sign-in credential was returned.", Toast.LENGTH_SHORT).show()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: GetCredentialException) {
                Toast.makeText(context, "Google sign-in wasn’t completed. Try again or use email.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Google sign-in is unavailable. Try email or guest mode.", Toast.LENGTH_SHORT).show()
            } finally {
                googleRequestInFlight = false
            }
        }
    }

    Box(modifier.fillMaxSize().background(LoginInk)) {
        Image(
            painterResource(R.drawable.studymate_login_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.22f),
                    0.32f to Color.Black.copy(alpha = 0.10f),
                    0.42f to Color(0xFF081B14).copy(alpha = 0.22f),
                    0.48f to Color(0xFF081B14).copy(alpha = 0.60f),
                    0.66f to Color(0xFF081B14).copy(alpha = 0.75f),
                    0.82f to Color(0xFF07140F).copy(alpha = 0.88f),
                    1f to Color(0xFF07140F).copy(alpha = 0.96f)
                )
            )
        )

        // The photograph covers system insets. Only readable and interactive content is inset.
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val availableHeight = maxHeight
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = availableHeight)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LoginAccent, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("StudyMate", color = LoginPaper, fontSize = 40.sp, lineHeight = 44.sp,
                        fontWeight = FontWeight.Black, letterSpacing = (-1).sp,
                        modifier = Modifier.testTag("login_brand"))
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = if (emailExpanded) 20.dp else 58.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("One page closer.", color = LoginPaper, style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text("Your notes, practice and study time.\nMake today count.",
                        color = LoginMuted, style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))

                    AnimatedVisibility(errorMessage != null) {
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFF542E2A), RoundedCornerShape(14.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFFFC1A9), modifier = Modifier.size(20.dp))
                            Text(errorMessage.orEmpty(), color = LoginPaper, style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f))
                        }
                    }
                    LoginAction(
                        text = "Continue with email",
                        onClick = { emailExpanded = !emailExpanded },
                        enabled = !busy,
                        modifier = Modifier.semantics { stateDescription = if (emailExpanded) "Expanded" else "Collapsed" }.testTag("login_email_action"),
                        leading = { Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(21.dp)) },
                        trailing = { Icon(if (emailExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(19.dp)) }
                    )
                    AnimatedVisibility(emailExpanded) {
                        Column(
                            Modifier.fillMaxWidth().background(Color(0xFF0B2018).copy(alpha = 0.94f), RoundedCornerShape(20.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; authViewModel.clearErrorMessage() },
                                label = { Text("Email address") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = LoginMuted) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = loginFieldColors(),
                                enabled = !busy
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; authViewModel.clearErrorMessage() },
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = LoginMuted) },
                                trailingIcon = {
                                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                        Icon(if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle password", tint = LoginMuted)
                                    }
                                },
                                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = loginFieldColors(),
                                enabled = !busy
                            )
                            TextButton(
                                onClick = {
                                    authViewModel.clearErrorMessage()
                                    showForgotPasswordDialog = true
                                },
                                enabled = !busy,
                                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp).testTag("forgot_password_btn")
                            ) { Text("Forgot Password?", color = LoginAccent) }
                            LoginAction(
                                text = "Sign in with email",
                                onClick = { authViewModel.loginWithEmail(email, password) { studyViewModel.navigateTo("HOME") } },
                                enabled = !busy,
                                solid = true,
                                loading = isLoading,
                                modifier = Modifier.testTag("sign_in_btn")
                            )
                        }
                    }
                    LoginAction(
                        text = "Continue with Google",
                        onClick = { launchGoogleSignIn() },
                        enabled = !busy,
                        loading = googleRequestInFlight,
                        modifier = Modifier.testTag("google_sign_in_btn"),
                        leading = {
                            Box(Modifier.size(25.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                                Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Black, fontSize = 16.sp)
                            }
                        }
                    )
                    LoginAction(
                        text = "Continue as guest (offline mode)",
                        onClick = { authViewModel.loginAsGuest { studyViewModel.navigateTo("HOME") } },
                        enabled = !busy,
                        solid = true,
                        modifier = Modifier.testTag("guest_sign_in_btn"),
                        leading = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(21.dp)) }
                    )
                    TextButton(
                        onClick = { studyViewModel.navigateTo("SIGNUP") },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("go_to_signup_btn")
                    ) {
                        Text("New here?  Create an account", color = LoginPaper,
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (showForgotPasswordDialog) {
            ForgotPasswordDialog(authViewModel, onDismiss = { showForgotPasswordDialog = false })
        }
    }
}

@Composable
private fun LoginAction(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    solid: Boolean = false,
    loading: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = RoundedCornerShape(32.dp),
        border = BorderStroke(1.dp, if (solid) LoginPaper else Color.White.copy(alpha = 0.55f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (solid) LoginPaper else Color.White.copy(alpha = 0.17f),
            contentColor = if (solid) LoginInk else LoginPaper,
            disabledContainerColor = if (solid) LoginPaper.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.10f),
            disabledContentColor = if (solid) LoginInk else LoginMuted
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(22.dp).semantics { contentDescription = "Signing in" },
                color = if (solid) LoginInk else LoginPaper, strokeWidth = 2.dp
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                leading?.let { it(); Spacer(Modifier.width(8.dp)) }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (solid) LoginInk else if (enabled) LoginPaper else LoginMuted,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                trailing?.let { Spacer(Modifier.width(6.dp)); it() }
            }
        }
    }
}

@Composable
private fun loginFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LoginPaper,
    unfocusedTextColor = LoginPaper,
    disabledTextColor = LoginMuted,
    focusedBorderColor = LoginAccent,
    unfocusedBorderColor = LoginMuted.copy(alpha = 0.6f),
    focusedContainerColor = Color(0xFF102A20),
    unfocusedContainerColor = Color(0xFF102A20),
    cursorColor = LoginAccent,
    focusedLabelColor = LoginAccent,
    unfocusedLabelColor = LoginMuted
)

/** Generated from the active build variant's Google Services configuration. */
internal fun googleWebClientId(context: android.content.Context): String? {
    val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (id == 0) return null
    return context.getString(id).trim().takeIf { it.endsWith(".apps.googleusercontent.com") }
}
