package com.example.map_kelompok_b_uts.ui.profile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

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

                    firestore.collection("usernames")
                        .document(newUsername)
                        .set(mapOf("userId" to userId))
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

        setContent {
            MAPUTSTheme {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditHealthProfileScreen(
    viewModel: EditHealthProfileViewModel,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Edit Profile",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        if (state.isLoading && !state.isDataLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.username,
                    onValueChange = viewModel::updateUsername,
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
                            state.isCheckingUsername -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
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
                                    tint = MaterialTheme.colorScheme.primary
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
                    shape = RoundedCornerShape(12.dp)
                )

                EditUsernameRequirements()

                OutlinedTextField(
                    value = state.age,
                    onValueChange = viewModel::updateAge,
                    label = { Text("Age") },
                    leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Text(
                    text = "Gender",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )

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
                        modifier = Modifier.weight(1f)
                    )
                    GenderSelectableCard(
                        text = "Female",
                        icon = Icons.Default.Female,
                        isSelected = state.gender == Gender.FEMALE,
                        onClick = { viewModel.updateGender(Gender.FEMALE) },
                        isEnabled = !state.isLoading,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = state.height,
                        onValueChange = viewModel::updateHeight,
                        label = { Text("Height (cm)") },
                        leadingIcon = { Icon(Icons.Default.Height, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        enabled = !state.isLoading,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = state.weight,
                        onValueChange = viewModel::updateWeight,
                        label = { Text("Weight (kg)") },
                        leadingIcon = { Icon(Icons.Default.MonitorWeight, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        enabled = !state.isLoading,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                AnimatedVisibility(
                    visible = state.bmi != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    EditBMIResultCard(
                        bmi = state.bmi,
                        category = state.bmiCategory
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Save Changes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun EditUsernameRequirements() {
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
            EditRequirementItem("3-20 characters long")
            EditRequirementItem("Only letters and numbers")
            EditRequirementItem("Must be unique")
        }
    }
}

@Composable
fun EditRequirementItem(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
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
fun GenderSelectableCard(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier
            .height(110.dp)
            .clickable(enabled = isEnabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
        )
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
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
fun EditBMIResultCard(bmi: Double?, category: String?) {
    if (bmi == null || category == null) return

    val (color, range) = when (category) {
        "Underweight" -> MaterialTheme.colorScheme.error to "< 18.5"
        "Normal" -> MaterialTheme.colorScheme.primary to "18.5 - 24.9"
        "Overweight" -> MaterialTheme.colorScheme.tertiary to "25.0 - 29.9"
        "Obese" -> MaterialTheme.colorScheme.error to "≥ 30.0"
        else -> MaterialTheme.colorScheme.onSurface to ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Your BMI",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format("%.1f", bmi),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = category,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = "$category range: $range",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
