package com.example.map_kelompok_b_uts.ui.profile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.Gender
import com.example.map_kelompok_b_uts.data.model.HealthProfile
import com.example.map_kelompok_b_uts.data.repo.UserProfileRepository
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/*================================== Edit Health Profile ==================================*/

/** State data class and ViewModel for editing user health profile */
data class EditHealthProfileState(
    val username: String = "",
    val originalUsername: String = "",
    val usernameError: String? = null,
    val isUsernameValid: Boolean = false,
    val isUsernameAvailable: Boolean? = null,
    val isCheckingUsername: Boolean = false,
    val age: String = "",
    val gender: Gender? = null,
    val height: String = "",
    val weight: String = "",
    val bmi: Double? = null,
    val bmiCategory: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isDataLoaded: Boolean = false
)

class EditHealthProfileViewModel(private val repository: UserProfileRepository) : ViewModel() {

    private val _state = MutableStateFlow(EditHealthProfileState())
    val state: StateFlow<EditHealthProfileState> = _state.asStateFlow()

    @OptIn(FlowPreview::class)
    private val usernameInput = MutableStateFlow("")

    init {
        loadExistingProfile()

        usernameInput
            .debounce(500)
            .distinctUntilChanged()
            .onEach { username ->
                validateAndCheckUsername(username)
            }
            .launchIn(viewModelScope)
    }

    private fun loadExistingProfile() {
        viewModelScope.launch {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            _state.value = _state.value.copy(isLoading = true)

            try {
                val firestore = FirebaseFirestore.getInstance()
                val userDoc = firestore.collection("users").document(userId).get().await()
                val currentUsername = userDoc.getString("username") ?: ""

                _state.value = _state.value.copy(
                    username = currentUsername,
                    originalUsername = currentUsername,
                    isUsernameValid = currentUsername.length >= 3,
                    isUsernameAvailable = true
                )
                usernameInput.value = currentUsername
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    username = "",
                    originalUsername = "",
                    isUsernameValid = false
                )
            }

            val result = repository.getHealthProfile(userId)
            result.onSuccess { profile ->
                if (profile != null) {
                    _state.value = _state.value.copy(
                        age = profile.age?.toString() ?: "",
                        gender = profile.gender?.let { Gender.valueOf(it) },
                        height = profile.height?.toString() ?: "",
                        weight = profile.weight?.toString() ?: "",
                        bmi = profile.bmi,
                        bmiCategory = profile.bmiCategory,
                        isLoading = false,
                        isDataLoaded = true
                    )
                } else {
                    _state.value = _state.value.copy(isLoading = false, isDataLoaded = true)
                }
            }.onFailure { error ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to load profile: ${error.message}",
                    isDataLoaded = true
                )
            }
        }
    }

    fun updateUsername(newUsername: String) {
        if (newUsername.length <= 20) {
            _state.value = _state.value.copy(username = newUsername)
            usernameInput.value = newUsername
        }
    }

    private suspend fun validateAndCheckUsername(username: String) {
        if (username.isEmpty()) {
            _state.value = _state.value.copy(
                usernameError = null,
                isUsernameValid = false,
                isUsernameAvailable = null
            )
            return
        }

        val isValidFormat = username.matches(Regex("^[a-zA-Z0-9]+$"))
        val isValidLength = username.length in 3..20

        if (!isValidFormat) {
            _state.value = _state.value.copy(
                usernameError = "Only letters and numbers allowed",
                isUsernameValid = false,
                isUsernameAvailable = null
            )
            return
        }

        if (!isValidLength) {
            _state.value = _state.value.copy(
                usernameError = "Username must be 3-20 characters",
                isUsernameValid = false,
                isUsernameAvailable = null
            )
            return
        }

        if (username.lowercase() == _state.value.originalUsername.lowercase()) {
            _state.value = _state.value.copy(
                usernameError = null,
                isUsernameValid = true,
                isUsernameAvailable = true
            )
            return
        }

        _state.value = _state.value.copy(isCheckingUsername = true)

        val result = repository.checkUsernameAvailability(username)
        result.fold(
            onSuccess = { isAvailable ->
                _state.value = _state.value.copy(
                    isCheckingUsername = false,
                    isUsernameAvailable = isAvailable,
                    isUsernameValid = isAvailable,
                    usernameError = if (!isAvailable) "Username already taken" else null
                )
            },
            onFailure = { exception ->
                _state.value = _state.value.copy(
                    isCheckingUsername = false,
                    isUsernameAvailable = null,
                    isUsernameValid = false,
                    usernameError = "Error checking username: ${exception.message}"
                )
            }
        )
    }

    fun updateAge(age: String) {
        if (age.isEmpty() || (age.length <= 3 && age.toIntOrNull() != null)) {
            _state.value = _state.value.copy(age = age)
        }
    }

    fun updateGender(gender: Gender) {
        _state.value = _state.value.copy(gender = gender)
    }

    fun updateHeight(height: String) {
        if (height.isEmpty() || (height.length <= 5 && height.toDoubleOrNull() != null)) {
            _state.value = _state.value.copy(height = height)
            calculateBMI()
        }
    }

    fun updateWeight(weight: String) {
        if (weight.isEmpty() || (weight.length <= 5 && weight.toDoubleOrNull() != null)) {
            _state.value = _state.value.copy(weight = weight)
            calculateBMI()
        }
    }

    private fun calculateBMI() {
        val heightValue = _state.value.height.toDoubleOrNull()
        val weightValue = _state.value.weight.toDoubleOrNull()

        if (heightValue != null && weightValue != null && heightValue > 0) {
            val heightInMeters = heightValue / 100.0
            val bmi = weightValue / (heightInMeters * heightInMeters)
            val category = when {
                bmi < 18.5 -> "Underweight"
                bmi < 25.0 -> "Normal"
                bmi < 30.0 -> "Overweight"
                else -> "Obese"
            }
            _state.value = _state.value.copy(bmi = bmi, bmiCategory = category)
        } else {
            _state.value = _state.value.copy(bmi = null, bmiCategory = null)
        }
    }

    fun saveProfile(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)

            try {
                val currentState = _state.value
                val newUsername = currentState.username.lowercase()
                val oldUsername = currentState.originalUsername.lowercase()
                val usernameChanged = newUsername != oldUsername

                if (usernameChanged && newUsername.isNotEmpty()) {
                    val availabilityResult = repository.checkUsernameAvailability(currentState.username)
                    availabilityResult.onSuccess { isAvailable ->
                        if (!isAvailable) {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                usernameError = "Username already taken"
                            )
                            return@launch
                        }
                    }.onFailure { e ->
                        _state.value = _state.value.copy(
                            isLoading = false,
                            errorMessage = "Failed to verify username: ${e.message}"
                        )
                        return@launch
                    }

                    val firestore = FirebaseFirestore.getInstance()

                    if (oldUsername.isNotEmpty()) {
                        try {
                            firestore.collection("usernames")
                                .document(oldUsername)
                                .delete()
                                .await()
                        } catch (_: Exception) { }
                    }

                    val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""

                    firestore.collection("usernames")
                        .document(newUsername)
                        .set(mapOf(
                            "userId" to userId,
                            "email" to userEmail
                        ))
                        .await()

                    firestore.collection("users")
                        .document(userId)
                        .update("username", currentState.username)
                        .await()
                }

                val healthProfile = HealthProfile(
                    age = currentState.age.toIntOrNull(),
                    gender = currentState.gender?.name,
                    height = currentState.height.toDoubleOrNull(),
                    weight = currentState.weight.toDoubleOrNull(),
                    activityLevel = null
                )

                val result = repository.saveHealthProfile(userId, healthProfile)

                result.fold(
                    onSuccess = {
                        _state.value = _state.value.copy(isLoading = false)
                        onSuccess()
                    },
                    onFailure = { exception ->
                        _state.value = _state.value.copy(
                            isLoading = false,
                            errorMessage = "Failed to save profile: ${exception.message}"
                        )
                    }
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "An error occurred: ${e.localizedMessage}"
                )
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}

class EditHealthProfileViewModelFactory(private val repository: UserProfileRepository) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditHealthProfileViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EditHealthProfileViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class EditHealthProfileActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isDarkModeFromIntent = intent.getBooleanExtra("isDarkMode", false)

        setContent {
            val systemDarkMode = isSystemInDarkTheme()
            val isDarkMode = if (intent.hasExtra("isDarkMode")) isDarkModeFromIntent else systemDarkMode

            MAPUTSTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val repository = remember { UserProfileRepository() }
                    val viewModel: EditHealthProfileViewModel = viewModel(
                        factory = EditHealthProfileViewModelFactory(repository)
                    )

                    EditHealthProfileScreen(
                        viewModel = viewModel,
                        onBackClick = { finish() },
                        onSaveSuccess = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
fun EditHealthProfileScreen(
    viewModel: EditHealthProfileViewModel,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val profileGreen = Color(0xFF4CAF93)

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100)
        isVisible = true
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(tween(400)) + slideInVertically(
                    initialOffsetY = { -50 },
                    animationSpec = tween(400, easing = EaseOutCubic)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    profileGreen.copy(alpha = 0.15f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Edit Profile",
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
            }

            if (state.isLoading && !state.isDataLoaded) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = profileGreen)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 100)) + slideInVertically(
                            initialOffsetY = { 30 },
                            animationSpec = tween(500, delayMillis = 100, easing = EaseOutCubic)
                        )
                    ) {
                        ProfileInputCard(
                            title = "Account",
                            icon = Icons.Default.Person,
                            iconColor = profileGreen
                        ) {
                            OutlinedTextField(
                                value = state.username,
                                onValueChange = viewModel::updateUsername,
                                label = { Text("Username") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AlternateEmail,
                                        contentDescription = null,
                                        tint = profileGreen
                                    )
                                },
                                trailingIcon = {
                                    when {
                                        state.isCheckingUsername -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = profileGreen
                                            )
                                        }
                                        state.usernameError != null -> {
                                            Icon(
                                                Icons.Default.Error,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        state.isUsernameValid && state.isUsernameAvailable == true -> {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = profileGreen
                                            )
                                        }
                                    }
                                },
                                isError = state.usernameError != null,
                                supportingText = if (state.usernameError != null) {
                                    { Text(state.usernameError!!, color = MaterialTheme.colorScheme.error) }
                                } else null,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.isLoading,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = profileGreen,
                                    cursorColor = profileGreen
                                )
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 200)) + slideInVertically(
                            initialOffsetY = { 30 },
                            animationSpec = tween(500, delayMillis = 200, easing = EaseOutCubic)
                        )
                    ) {
                        ProfileInputCard(
                            title = "Personal Info",
                            icon = Icons.Default.Badge,
                            iconColor = Color(0xFF5C6BC0)
                        ) {
                            OutlinedTextField(
                                value = state.age,
                                onValueChange = viewModel::updateAge,
                                label = { Text("Age") },
                                leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null, tint = Color(0xFF5C6BC0)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.isLoading,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF5C6BC0),
                                    cursorColor = Color(0xFF5C6BC0)
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Gender",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GenderSelectableCard(
                                    text = "Male",
                                    icon = Icons.Default.Male,
                                    isSelected = state.gender == Gender.MALE,
                                    onClick = { viewModel.updateGender(Gender.MALE) },
                                    isEnabled = !state.isLoading,
                                    modifier = Modifier.weight(1f),
                                    selectedColor = Color(0xFF5C6BC0)
                                )
                                GenderSelectableCard(
                                    text = "Female",
                                    icon = Icons.Default.Female,
                                    isSelected = state.gender == Gender.FEMALE,
                                    onClick = { viewModel.updateGender(Gender.FEMALE) },
                                    isEnabled = !state.isLoading,
                                    modifier = Modifier.weight(1f),
                                    selectedColor = Color(0xFFE91E63)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 300)) + slideInVertically(
                            initialOffsetY = { 30 },
                            animationSpec = tween(500, delayMillis = 300, easing = EaseOutCubic)
                        )
                    ) {
                        ProfileInputCard(
                            title = "Body Metrics",
                            icon = Icons.Default.FitnessCenter,
                            iconColor = Color(0xFFFF9800)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.height,
                                    onValueChange = viewModel::updateHeight,
                                    label = { Text("Height (cm)") },
                                    leadingIcon = { Icon(Icons.Default.Height, contentDescription = null, tint = Color(0xFFFF9800)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    enabled = !state.isLoading,
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFFFF9800),
                                        cursorColor = Color(0xFFFF9800)
                                    )
                                )

                                OutlinedTextField(
                                    value = state.weight,
                                    onValueChange = viewModel::updateWeight,
                                    label = { Text("Weight (kg)") },
                                    leadingIcon = { Icon(Icons.Default.MonitorWeight, contentDescription = null, tint = Color(0xFFFF9800)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    enabled = !state.isLoading,
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFFFF9800),
                                        cursorColor = Color(0xFFFF9800)
                                    )
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isVisible && state.bmi != null,
                        enter = fadeIn(tween(500, delayMillis = 350)) + slideInVertically(
                            initialOffsetY = { 30 },
                            animationSpec = tween(500, delayMillis = 350, easing = EaseOutCubic)
                        )
                    ) {
                        state.bmi?.let { bmi ->
                            BMIResultCard(
                                bmi = bmi,
                                category = state.bmiCategory
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn(tween(500, delayMillis = 400)) + slideInVertically(
                            initialOffsetY = { 30 },
                            animationSpec = tween(500, delayMillis = 400, easing = EaseOutCubic)
                        )
                    ) {
                        val isFormValid = state.isUsernameValid &&
                                !state.isCheckingUsername &&
                                state.age.isNotEmpty() &&
                                state.gender != null &&
                                state.height.isNotEmpty() &&
                                state.weight.isNotEmpty()

                        Button(
                            onClick = { viewModel.saveProfile(onSaveSuccess) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            enabled = isFormValid && !state.isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = profileGreen,
                                contentColor = Color.White
                            )
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Save Changes",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfileInputCard(
    title: String,
    icon: ImageVector,
    iconColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun GenderSelectableCard(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    selectedColor: Color
) {
    val backgroundColor = if (isSelected) selectedColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier
            .height(80.dp)
            .clickable(enabled = isEnabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, selectedColor) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun BMIResultCard(bmi: Double, category: String?) {
    if (category == null) return

    val (color, range) = when (category) {
        "Underweight" -> Color(0xFF2196F3) to "< 18.5"
        "Normal" -> Color(0xFF4CAF93) to "18.5 - 24.9"
        "Overweight" -> Color(0xFFFF9800) to "25.0 - 29.9"
        "Obese" -> Color(0xFFEF5350) to "Ã¢â€°Â¥ 30.0"
        else -> MaterialTheme.colorScheme.onSurface to ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Your BMI",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    text = String.format("%.1f", bmi),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = category,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = "Range: $range",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}
