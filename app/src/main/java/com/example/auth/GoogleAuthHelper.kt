package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.AppLanguage
import com.example.ui.components.launchDialer
import com.example.ui.components.launchEmail
import com.example.ui.theme.CallGreen
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun sendPhoneOtp(
    context: Context,
    phoneTenDigits: String,
    language: AppLanguage,
    resendToken: PhoneAuthProvider.ForceResendingToken?,
    onCodeSent: (String, PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: (PhoneAuthCredential) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to send OTP without an Activity context")
        return
    }
    val cleanDigits = phoneTenDigits.filter { it.isDigit() }
    if (cleanDigits.length != 10) {
        onError(
            if (language == AppLanguage.EN) "Please enter a valid 10-digit mobile number"
            else "कृपया 10 अंकों का सही मोबाइल नंबर डालें"
        )
        return
    }

    Firebase.auth.setLanguageCode(language.code)

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            onAutoVerified(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("Auth", "Phone verification failed", e)
            val errCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
            val msgText = e.message.orEmpty()
            val isNotEnabled = errCode == "ERROR_OPERATION_NOT_ALLOWED" ||
                msgText.contains("OPERATION_NOT_ALLOWED", ignoreCase = true)
            val isBilling = errCode == "ERROR_BILLING_NOT_ENABLED" ||
                msgText.contains("BILLING_NOT_ENABLED", ignoreCase = true)
            val isCaptchaOrApp = errCode in listOf(
                "ERROR_APP_NOT_AUTHORIZED",
                "ERROR_MISSING_CLIENT_IDENTIFIER",
                "ERROR_CAPTCHA_CHECK_FAILED",
                "ERROR_INVALID_APP_CREDENTIAL"
            ) || msgText.contains("play_integrity", ignoreCase = true) ||
                msgText.contains("recaptcha", ignoreCase = true) ||
                msgText.contains("APP_NOT_AUTHORIZED", ignoreCase = true)

            val msg = when {
                isNotEnabled -> when (language) {
                    AppLanguage.EN -> "Phone OTP requires enabling 'Phone' in Firebase Console -> Authentication -> Sign-in method. You can also sign in right away using Google above."
                    AppLanguage.TE -> "మొబైల్ OTP కోసం Firebase Console లో Phone Sign-In ఆన్ చేయాలి. లేదా పైనున్న Google తో వెంటనే లాగిన్ అవ్వండి."
                    AppLanguage.MR -> "मोबाईल OTP साठी Firebase Console मध्ये Phone Sign-In चालू करावे लागेल. किंवा वर Google ने लगेच लॉगिन करा."
                    AppLanguage.HI -> "मोबाइल OTP चालू करने के लिए Firebase Console में Authentication -> Phone Sign-In ऑन होना ज़रूरी है, या ऊपर 'Google से साइन इन करें' से तुरंत लॉगिन करें।"
                }
                isBilling -> when (language) {
                    AppLanguage.EN -> "Firebase requires the Blaze (Pay-as-you-go) plan for real SMS OTP, or add a Test Phone Number in Firebase Console -> Phone Sign-in. You can also sign in right away with Google above."
                    else -> "असली SMS OTP भेजने के लिए Firebase प्रोजेक्ट में Blaze प्लान चालू होना ज़रूरी है (या टेस्टिंग के लिए Firebase Console -> Phone में Test Number जोड़ें)। ऊपर Google से तुरंत लॉगिन भी कर सकते हैं।"
                }
                isCaptchaOrApp -> when (language) {
                    AppLanguage.EN -> "App verification (Play Integrity / reCAPTCHA) failed. Add a Test Phone Number in Firebase Console or check SHA-256, or sign in with Google above."
                    else -> "ऐप सुरक्षा जांच (Play Integrity / reCAPTCHA) पूरी नहीं हो पाई। एम्युलेटर/टेस्टिंग के लिए Firebase Console में Test Number जोड़ें या ऊपर Google से लॉगिन करें।"
                }
                e is FirebaseTooManyRequestsException -> when (language) {
                    AppLanguage.EN -> "Too many OTP attempts from this device. Please wait a few minutes or use Google Sign-In."
                    else -> "इस नंबर पर अभी कई प्रयास हो चुके हैं। कृपया कुछ मिनट बाद कोशिश करें या Google से लॉगिन करें।"
                }
                e is FirebaseAuthInvalidCredentialsException -> when (language) {
                    AppLanguage.EN -> "Invalid mobile number format. Please check your 10-digit number."
                    else -> "गलत मोबाइल नंबर। कृपया सही 10 अंकों का भारतीय नंबर डालें।"
                }
                else -> (e.localizedMessage ?: "OTP failed") + if (language == AppLanguage.EN) {
                    "\n(Tip: Check Firebase Console -> SMS region policy +91, Blaze plan, or Test Phone Numbers)"
                } else {
                    "\n(टिप: Firebase Console में India +91 SMS Region, Blaze प्लान या Test Phone Number जांचें)"
                }
            }
            onError(msg)
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }

        override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
            Log.d("Auth", "SMS auto-retrieval timed out for verificationId=$verificationId")
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber("+91$cleanDigits")
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

fun signInWithPhoneCredential(
    credential: PhoneAuthCredential,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    scope.launch {
        try {
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w("Auth", "Invalid OTP entered", e)
            onError("गलत OTP डाला गया है। कृपया SMS में आया सही 6 अंकों का कोड डालें।")
        } catch (e: Exception) {
            Log.e("Auth", "Phone credential sign-in failed", e)
            onError(e.localizedMessage ?: "OTP verification failed")
        }
    }
}

fun signOutWithCredentialManager(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun GoogleAuthScreen(
    language: AppLanguage,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    var isPhoneLoading by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSeconds by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(verificationId, resendSeconds) {
        if (verificationId != null && resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.ic_kisan_launcher_fg),
                    contentDescription = "Kisan Bazaar",
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (language == AppLanguage.EN) "Smart Kisan Bazaar" else "स्मार्ट किसान बाज़ार",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (language == AppLanguage.EN) {
                        "Sign in with Google or Mobile Number to sync listings and AI Doctor reports."
                    } else {
                        "अपने विज्ञापन और AI डॉक्टर रिपोर्ट सुरक्षित रखने के लिए Google या मोबाइल नंबर से लॉगिन करें।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Option 1: Google Sign-In (Credential Manager)
        Button(
            onClick = {
                isGoogleLoading = true
                errorMessage = null
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isGoogleLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isGoogleLoading = false
                        errorMessage = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isGoogleLoading = false
                    }
                )
            },
            enabled = !isGoogleLoading && !isPhoneLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            if (isGoogleLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.VerifiedUser, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (language == AppLanguage.EN) {
                        "Sign in with Google"
                    } else {
                        "Google से साइन इन करें (Sign in with Google)"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text = if (language == AppLanguage.EN) "  OR  " else "  या / OR  ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Option 2: Mobile Number + OTP Login (Firebase Phone Auth)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.EN) {
                            "Login with Mobile Number (OTP)"
                        } else {
                            "मोबाइल नंबर और OTP से लॉगिन"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { input ->
                        phoneInput = input.filter { it.isDigit() }.take(10)
                        errorMessage = null
                    },
                    label = {
                        Text(
                            if (language == AppLanguage.EN) "10-digit mobile number"
                            else "10 अंकों का मोबाइल नंबर"
                        )
                    },
                    prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = verificationId == null && !isPhoneLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_mobile_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (verificationId == null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            isPhoneLoading = true
                            errorMessage = null
                            sendPhoneOtp(
                                context = context,
                                phoneTenDigits = phoneInput,
                                language = language,
                                resendToken = resendToken,
                                onCodeSent = { verId, token ->
                                    verificationId = verId
                                    resendToken = token
                                    resendSeconds = 60
                                    isPhoneLoading = false
                                },
                                onAutoVerified = { cred ->
                                    signInWithPhoneCredential(
                                        credential = cred,
                                        scope = scope,
                                        onSuccess = {
                                            isPhoneLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isPhoneLoading = false
                                            errorMessage = msg
                                        }
                                    )
                                },
                                onError = { msg ->
                                    isPhoneLoading = false
                                    errorMessage = msg
                                }
                            )
                        },
                        enabled = !isGoogleLoading && !isPhoneLoading && phoneInput.length == 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_send_otp_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        if (isPhoneLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Sms, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.EN -> "Send 6-Digit SMS OTP"
                                    AppLanguage.TE -> "OTP పంపండి"
                                    AppLanguage.MR -> "OTP पाठवा"
                                    AppLanguage.HI -> "SMS पर OTP भेजें"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                } else {
                    val verifyOtpAction: () -> Unit = {
                        val verId = verificationId
                        if (verId != null && otpInput.length == 6 && !isPhoneLoading) {
                            isPhoneLoading = true
                            errorMessage = null
                            val cred = PhoneAuthProvider.getCredential(verId, otpInput)
                            signInWithPhoneCredential(
                                credential = cred,
                                scope = scope,
                                onSuccess = {
                                    isPhoneLoading = false
                                    onAuthSuccess()
                                },
                                onError = { msg ->
                                    isPhoneLoading = false
                                    errorMessage = msg
                                }
                            )
                        }
                    }

                    LaunchedEffect(otpInput) {
                        if (otpInput.length == 6 && !isPhoneLoading) {
                            verifyOtpAction()
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (language == AppLanguage.EN) {
                                "✓ 6-digit SMS OTP sent to +91 $phoneInput"
                            } else {
                                "✓ आपके नंबर +91 $phoneInput पर 6 अंकों का OTP भेजा गया है"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CallGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { input ->
                            otpInput = input.filter { it.isDigit() }.take(6)
                            errorMessage = null
                        },
                        label = {
                            Text(
                                if (language == AppLanguage.EN) "Enter 6-digit OTP"
                                else "6 अंकों का OTP डालें"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_otp_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (otpInput.length < 6) {
                                errorMessage = if (language == AppLanguage.EN) {
                                    "Please enter the 6-digit OTP"
                                } else {
                                    "कृपया पूरा 6 अंकों का OTP डालें"
                                }
                            } else {
                                verifyOtpAction()
                            }
                        },
                        enabled = !isPhoneLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_verify_otp_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isPhoneLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (language == AppLanguage.EN) "Verify OTP & Login" else "OTP सत्यापित करें",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = {
                                verificationId = null
                                otpInput = ""
                                resendSeconds = 0
                                errorMessage = null
                            }
                        ) {
                            Text(if (language == AppLanguage.EN) "Change Number" else "नंबर बदलें")
                        }
                        TextButton(
                            enabled = resendSeconds == 0 && !isPhoneLoading,
                            onClick = {
                                isPhoneLoading = true
                                errorMessage = null
                                sendPhoneOtp(
                                    context = context,
                                    phoneTenDigits = phoneInput,
                                    language = language,
                                    resendToken = resendToken,
                                    onCodeSent = { verId, token ->
                                        verificationId = verId
                                        resendToken = token
                                        resendSeconds = 60
                                        isPhoneLoading = false
                                    },
                                    onAutoVerified = { cred ->
                                        signInWithPhoneCredential(
                                            credential = cred,
                                            scope = scope,
                                            onSuccess = {
                                                isPhoneLoading = false
                                                onAuthSuccess()
                                            },
                                            onError = { msg ->
                                                isPhoneLoading = false
                                                errorMessage = msg
                                            }
                                        )
                                    },
                                    onError = { msg ->
                                        isPhoneLoading = false
                                        errorMessage = msg
                                    }
                                )
                            }
                        ) {
                            Text(
                                text = if (resendSeconds > 0) {
                                    if (language == AppLanguage.EN) "Resend (${resendSeconds}s)" else "दोबारा भेजें (${resendSeconds}s)"
                                } else {
                                    if (language == AppLanguage.EN) "Resend OTP" else "दोबारा OTP भेजें"
                                }
                            )
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Helpline Support Card (9572356537 & bahaigamarbhola@gmail.com)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (language == AppLanguage.EN) {
                        "Need Help? Contact Support"
                    } else {
                        "मदद के लिए संपर्क करें (Help Line)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { launchDialer(context, "9572356537") },
                        colors = ButtonDefaults.buttonColors(containerColor = CallGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_helpline_call")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Call Helpline", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("9572356537", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { launchEmail(context, "bahaigamarbhola@gmail.com") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("auth_helpline_email")
                    ) {
                        Icon(Icons.Default.Email, contentDescription = "Email Support", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Email Help", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "bahaigamarbhola@gmail.com",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
