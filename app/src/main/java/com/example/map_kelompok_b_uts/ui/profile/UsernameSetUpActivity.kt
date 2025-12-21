package com.example.map_kelompok_b_uts.ui.profile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.repo.UserProfileRepository
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/*================================== Username Setup Activity ==================================*/

/** Activity for new users to choose and validate a unique username */
data class UsernameState(
    val username: String = "",
    val isLoading: Boolean = false,
    val isChecking: Boolean = false,
    val isAvailable: Boolean? = null,
    val errorMessage: String? = null,
    val isValid: Boolean = false
)

class UsernameViewModel(private val repository: UserProfileRepository) : ViewModel() {

    private val _state = MutableStateFlow(UsernameState())
    val state: StateFlow<UsernameState> = _state.asStateFlow()

    @OptIn(FlowPreview::class)
    val usernameInput = MutableStateFlow("")

    init {
        usernameInput
            .debounce(500)
            .distinctUntilChanged()
            .onEach { username ->
                validateAndCheckUsername(username)
            }
            .launchIn(viewModelScope)
    }

    private suspend fun validateAndCheckUsername(username: String) {
        if (username.isEmpty()) {
            _state.value = _state.value.copy(
                username = username,
                isAvailable = null,
                isValid = false,
                errorMessage = null
            )
            return
        }

        val isValidFormat = username.matches(Regex("^[a-zA-Z0-9]+$"))
        val isValidLength = username.length in 3..20

        if (!isValidFormat) {
            _state.value = _state.value.copy(
                username = username,
                isAvailable = null,
                isValid = false,
                errorMessage = "Only letters and numbers allowed"
            )
            return
        }

        if (!isValidLength) {
            _state.value = _state.value.copy(
                username = username,
                isAvailable = null,
                isValid = false,
                errorMessage = "Username must be 3-20 characters"
            )
            return
        }

        _state.value = _state.value.copy(
            username = username,
            isChecking = true,
            errorMessage = null
        )

        val result = repository.checkUsernameAvailability(username)
        result.fold(
            onSuccess = { isAvailable ->
                _state.value = _state.value.copy(
                    isChecking = false,
                    isAvailable = isAvailable,
                    isValid = isAvailable,
                    errorMessage = if (!isAvailable) "Username already taken" else null
                )
            },
            onFailure = { exception ->
                _state.value = _state.value.copy(
                    isChecking = false,
                    isAvailable = null,
                    isValid = false,
                    errorMessage = "Error checking username: ${exception.message}"
                )
            }
        )
    }

    fun saveUsername(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            val email = FirebaseAuth.getInstance().currentUser?.email ?: return@launch

            _state.value = _state.value.copy(isLoading = true, errorMessage = null)

            val result = repository.createUserProfile(userId, email, _state.value.username)
            result.fold(
                onSuccess = {
                    _state.value = _state.value.copy(isLoading = false)
                    onSuccess()
                },
                onFailure = { exception ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Failed to save username: ${exception.message}"
                    )
                }
            )
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}

class UsernameViewModelFactory(private val repository: UserProfileRepository) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(UsernameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return UsernameViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class UsernameSetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseAuth.getInstance().currentUser == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val repository = remember { UserProfileRepository() }
                    val viewModel: UsernameViewModel = viewModel(
                        factory = UsernameViewModelFactory(repository)
                    )
                    UsernameSetupScreen(
                        viewModel = viewModel,
                        onComplete = {
                            val intent = Intent(this, HealthProfileActivity::class.java)
                            startActivity(intent)
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun UsernameSetupScreen(
    viewModel: UsernameViewModel,
    onComplete: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val usernameInput by viewModel.usernameInput.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            if (message.contains("Failed to save")) {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
    }

    UsernameSetupContent(
        state = state,
        currentInput = usernameInput,
        onUsernameChange = { viewModel.usernameInput.value = it },
        onContinue = {
            viewModel.saveUsername(onComplete)
        }
    )
}

@Composable
fun UsernameSetupContent(
    state: UsernameState,
    currentInput: String,
    onUsernameChange: (String) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(80.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Choose Your Username",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Pick a unique username that will be used to identify your account. You can change it later.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        UsernameInputField(
            username = currentInput,
            onUsernameChange = onUsernameChange,
            isChecking = state.isChecking,
            isAvailable = state.isAvailable,
            isValid = state.isValid,
            errorMessage = state.errorMessage,
            isEnabled = !state.isLoading
        )

        Spacer(modifier = Modifier.height(8.dp))

        UsernameRequirements()

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        ContinueButton(
            isEnabled = state.isValid && !state.isLoading && !state.isChecking,
            isLoading = state.isLoading,
            onClick = onContinue
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun UsernameInputField(
    username: String,
    onUsernameChange: (String) -> Unit,
    isChecking: Boolean,
    isAvailable: Boolean?,
    isValid: Boolean,
    errorMessage: String?,
    isEnabled: Boolean
) {
    Column {
        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text("Username") },
            leadingIcon = {
                Icon(
                    Icons.Default.AlternateEmail,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                when {
                    isChecking -> CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    isAvailable == true -> Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Available",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    isAvailable == false -> Icon(
                        Icons.Default.Cancel,
                        contentDescription = "Not available",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = isEnabled,
            singleLine = true,
            isError = errorMessage != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        )

        AnimatedVisibility(
            visible = errorMessage != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = errorMessage ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun UsernameRequirements() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Username Requirements:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            RequirementItem("3-20 characters long")
            RequirementItem("Only letters and numbers")
            RequirementItem("Must be unique")
        }
    }
}

@Composable
fun RequirementItem(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.FiberManualRecord,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(8.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ContinueButton(
    isEnabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isEnabled) 1f else 0.95f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "button_scale"
    )

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = isEnabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = "Continue",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}