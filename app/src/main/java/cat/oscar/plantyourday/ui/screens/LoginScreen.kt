package cat.oscar.plantyourday.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.lifecycle.viewmodel.compose.viewModel
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.ui.viewmodel.LoginViewModel
import cat.oscar.plantyourday.ui.viewmodel.LoginViewModelFactory

// Pastel color palette
private val PastelGreen = Color(0xFFA8D5BA)
private val PastelGreenDark = Color(0xFF7BBF9E)
private val PastelGreenLight = Color(0xFFD4EDDA)
private val PastelBackground = Color(0xFFF5FAF7)
private val PastelCardBg = Color(0xFFFFFFFF)
private val PastelTextPrimary = Color(0xFF2D4A3E)
private val PastelTextSecondary = Color(0xFF6B8F7B)
private val PastelError = Color(0xFFE57373)

@Composable
fun LoginScreen(
    onLoginResult: (Int, String, String, String, String, Int) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val context = LocalContext.current
    val viewModel: LoginViewModel = viewModel(factory = LoginViewModelFactory(context))

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val loginResult by viewModel.loginResult.collectAsState()

    // Navegar cuando el login es exitoso
    LaunchedEffect(loginResult) {
        loginResult?.let { result ->
            onLoginResult(
                result.destinationScreen,
                result.token,
                result.userId,
                result.name,
                result.calendarId,
                result.roleId
            )
            viewModel.onLoginResultHandled()
        }
    }

    val isError = errorMessage != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PastelGreenLight, PastelBackground, Color.White)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Logo Plant Your Day ──
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = stringResource(R.string.logo_content_desc),
                    modifier = Modifier.size(80.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Company name ──
            Text(
                text = stringResource(R.string.app_title),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = PastelTextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.app_slogan),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = PastelTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // ── Card container ──
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PastelCardBg)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.welcome_back),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PastelTextPrimary
                    )

                    Text(
                        text = stringResource(R.string.sign_in_continue),
                        fontSize = 13.sp,
                        color = PastelTextSecondary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    // ── Username field ──
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(stringResource(R.string.username)) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = PastelGreenDark
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PastelGreenDark,
                            unfocusedBorderColor = PastelGreen.copy(alpha = 0.5f),
                            focusedLabelColor = PastelGreenDark,
                            cursorColor = PastelGreenDark
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // ── Password field ──
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.password)) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = PastelGreenDark
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PastelGreenDark,
                            unfocusedBorderColor = PastelGreen.copy(alpha = 0.5f),
                            focusedLabelColor = PastelGreenDark,
                            cursorColor = PastelGreenDark
                        )
                    )

                    // ── Error message ──
                    if (isError) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = PastelError.copy(alpha = 0.12f)
                            )
                        ) {
                            Text(
                                text = errorMessage ?: stringResource(R.string.connection_error),
                                color = PastelError,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ── Login button ──
                    Button(
                        onClick = { viewModel.login(username, password) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelGreenDark,
                            disabledContainerColor = PastelGreen.copy(alpha = 0.4f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 8.dp
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.login_button),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Footer ──
            Text(
                text = stringResource(R.string.copyright),
                fontSize = 12.sp,
                color = PastelTextSecondary.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}