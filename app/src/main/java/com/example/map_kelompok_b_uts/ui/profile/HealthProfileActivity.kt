package com.example.map_kelompok_b_uts.ui.profile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.data.model.ActivityLevel
import com.example.map_kelompok_b_uts.data.model.Gender
import com.example.map_kelompok_b_uts.data.model.HealthProfile
import com.example.map_kelompok_b_uts.data.repo.UserProfileRepository
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// --- ViewModel and State (No Changes) ---

data class HealthProfileState(
    val age: String = "",
    val gender: Gender? = null,
    val height: String = "",
    val weight: String = "",
    val activityLevel: ActivityLevel? = null,
    val bmi: Double? = null,
    val bmiCategory: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showGenderMenu: Boolean = false,
    val showActivityMenu: Boolean = false
)

class HealthProfileViewModel(private val repository: UserProfileRepository) : ViewModel() {

    private val _state = MutableStateFlow(HealthProfileState())
    val state: StateFlow<HealthProfileState> = _state.asStateFlow()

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

    fun updateActivityLevel(level: ActivityLevel) {
        _state.value = _state.value.copy(activityLevel = level)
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

    // --- UPDATED saveProfile FUNCTION ---
    fun saveProfile(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)

            try {
                // This is the data we will try to save
                val healthProfile = HealthProfile(
                    age = _state.value.age.toIntOrNull(),
                    gender = _state.value.gender?.name,
                    height = _state.value.height.toDoubleOrNull(),
                    weight = _state.value.weight.toDoubleOrNull(),
                    activityLevel = _state.value.activityLevel?.name
                )

                // This is the database call that is failing
                val result = repository.saveHealthProfile(userId, healthProfile)

                // This code only runs if the call above doesn't crash
                result.fold(
                    onSuccess = {
                        _state.value = _state.value.copy(isLoading = false) // Stop loading
                        onSuccess() // Navigate to main app
                    },
                    onFailure = { exception ->
                        _state.value = _state.value.copy(
                            isLoading = false, // Stop loading
                            errorMessage = "Failed to save profile: ${exception.message}"
                        )
                    }
                )

            } catch (e: Exception) {
                // *** THIS IS THE FIX ***
                // If the GMS crash happens, this 'catch' block will run.
                // It stops the spinner and shows the error.
                _state.value = _state.value.copy(
                    isLoading = false, // Stop loading
                    errorMessage = "A critical error occurred: ${e.localizedMessage}"
                )
            }
        }
    }

    // --- UPDATED skipProfile FUNCTION ---
    fun skipProfile(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)

            try {
                // The placeholder profile logic is still correct
                val skippedProfile = HealthProfile(
                    age = 0,
                    gender = Gender.entries.first().name,
                    height = 0.0,
                    weight = 0.0,
                    activityLevel = ActivityLevel.entries.first().name
                )

                // This is the database call that is failing
                val result = repository.saveHealthProfile(userId, skippedProfile)

                // This code only runs if the call above doesn't crash
                result.fold(
                    onSuccess = {
                        _state.value = _state.value.copy(isLoading = false) // Stop loading
                        onSuccess() // Navigate to main app
                    },
                    onFailure = { exception ->
                        _state.value = _state.value.copy(
                            isLoading = false, // Stop loading
                            errorMessage = "Failed to skip profile: ${exception.message}"
                        )
                    }
                )
            } catch (e: Exception) {
                // *** THIS IS THE FIX ***
                // This will also catch the GMS crash
                _state.value = _state.value.copy(
                    isLoading = false, // Stop loading
                    errorMessage = "A critical error occurred: ${e.localizedMessage}"
                )
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}

class HealthProfileViewModelFactory(private val repository: UserProfileRepository) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HealthProfileViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HealthProfileViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// --- Activity Class (No Changes) ---

class HealthProfileActivity : ComponentActivity() {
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
                    val viewModel: HealthProfileViewModel = viewModel(
                        factory = HealthProfileViewModelFactory(repository)
                    )

                    HealthProfileScreen(
                        viewModel = viewModel,
                        onComplete = {
                            val intent = Intent(this, MainMenuActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    )
                }
            }
        }
    }
}

// --- Main Screen Composable (No Changes) ---

@Composable
fun HealthProfileScreen(
    viewModel: HealthProfileViewModel,
    onComplete: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    HealthProfileContent(
        state = state,
        onAgeChange = viewModel::updateAge,
        onGenderSelect = viewModel::updateGender,
        onHeightChange = viewModel::updateHeight,
        onWeightChange = viewModel::updateWeight,
        onActivityLevelSelect = viewModel::updateActivityLevel,
        onSave = { viewModel.saveProfile(onComplete) },
        onSkip = { viewModel.skipProfile(onComplete) }
    )
}

// --- UPDATED MULTI-STEP CONTENT COMPOSABLE ---

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun HealthProfileContent(
    state: HealthProfileState,
    onAgeChange: (String) -> Unit,
    onGenderSelect: (Gender) -> Unit,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onActivityLevelSelect: (ActivityLevel) -> Unit,
    onSave: () -> Unit,
    onSkip: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) }
    val totalSteps = 3

    BackHandler(enabled = currentStep > 0) {
        currentStep--
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(top = 48.dp, start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // --- Top Navigation (Back Button) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (currentStep > 0) {
                IconButton(
                    onClick = { currentStep-- },
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Go Back"
                    )
                }
            }
        }

        // --- NEW: Step Indicator (Pagination) ---
        StepIndicator(
            currentStep = currentStep,
            totalSteps = totalSteps,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        // --- Page Title ---
        Text(
            text = when (currentStep) {
                0 -> "About You"
                1 -> "Your Metrics"
                else -> "Your Lifestyle"
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when (currentStep) {
                0 -> "Let's get some basic information."
                1 -> "This helps us calculate your BMI."
                else -> "How active are you on a regular basis?"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))

        // --- Animated Page Content ---
        AnimatedContent(
            targetState = currentStep,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (targetState > initialState) {
                    slideInHorizontally { width -> width } togetherWith
                            slideOutHorizontally { width -> -width }
                } else {
                    slideInHorizontally { width -> -width } togetherWith
                            slideOutHorizontally { width -> width }
                }.using(
                    SizeTransform(clip = false)
                )
            }, label = "step_animation"
        ) { step ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                when (step) {
                    0 -> Step0_Vitals(state, onAgeChange, onGenderSelect, state.isLoading)
                    1 -> Step1_Metrics(state, onHeightChange, onWeightChange, state.isLoading)
                    2 -> Step2_Lifestyle(state, onActivityLevelSelect, state.isLoading)
                }
            }
        }

        // --- NEW: Bottom Navigation Buttons (Skip / Next) ---
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSkip,
                enabled = !state.isLoading,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (currentStep == totalSteps - 1) {
                // Last step: Show Save button
                val isFormValid = state.age.isNotEmpty() && state.gender != null &&
                        state.height.isNotEmpty() && state.weight.isNotEmpty() &&
                        state.activityLevel != null

                ActionButton(
                    text = "Save & Continue",
                    onClick = onSave,
                    isEnabled = isFormValid && !state.isLoading,
                    isLoading = state.isLoading,
                    modifier = Modifier.weight(1.5f)
                )
            } else {
                // Steps 0 or 1: Show Next button
                val isStepValid = when (currentStep) {
                    0 -> state.age.isNotEmpty() && state.gender != null
                    1 -> state.height.isNotEmpty() && state.weight.isNotEmpty()
                    else -> false
                }
                ActionButton(
                    text = "Next",
                    onClick = { currentStep++ },
                    isEnabled = isStepValid && !state.isLoading,
                    icon = Icons.AutoMirrored.Filled.NavigateNext,
                    modifier = Modifier.weight(1.5f)
                )
            }
        }
    }
}

// --- NEW: Step Indicator Composable ---
@Composable
fun StepIndicator(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { index ->
            val isSelected = index == currentStep
            val color by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                label = "dot_color"
            )
            val size by animateDpAsState(
                targetValue = if (isSelected) 12.dp else 8.dp,
                label = "dot_size"
            )

            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}


// --- STEP 0 COMPOSABLE (Age & Gender) ---

@Composable
fun Step0_Vitals(
    state: HealthProfileState,
    onAgeChange: (String) -> Unit,
    onGenderSelect: (Gender) -> Unit,
    isLoading: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = state.age,
            onValueChange = onAgeChange,
            label = { Text("Age") },
            leadingIcon = { Icon(Icons.Default.Cake, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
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
            SelectableCard(
                text = "Male",
                icon = Icons.Default.Male,
                isSelected = state.gender == Gender.MALE,
                onClick = { onGenderSelect(Gender.MALE) },
                isEnabled = !isLoading,
                modifier = Modifier.weight(1f)
            )
            SelectableCard(
                text = "Female",
                icon = Icons.Default.Female,
                isSelected = state.gender == Gender.FEMALE,
                onClick = { onGenderSelect(Gender.FEMALE) },
                isEnabled = !isLoading,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// --- STEP 1 COMPOSABLE (Height & Weight) ---

@Composable
fun Step1_Metrics(
    state: HealthProfileState,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    isLoading: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.height,
                onValueChange = onHeightChange,
                label = { Text("Height (cm)") },
                leadingIcon = { Icon(Icons.Default.Height, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                enabled = !isLoading,
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = state.weight,
                onValueChange = onWeightChange,
                label = { Text("Weight (kg)") },
                leadingIcon = { Icon(Icons.Default.MonitorWeight, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                enabled = !isLoading,
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedVisibility(
            visible = state.bmi != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            // --- NEW: Redesigned BMI Card ---
            BMIResultCard(
                bmi = state.bmi,
                category = state.bmiCategory
            )
        }
    }
}

// --- STEP 2 COMPOSABLE (Activity Level) ---

@Composable
fun Step2_Lifestyle(
    state: HealthProfileState,
    onActivityLevelSelect: (ActivityLevel) -> Unit,
    isLoading: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ActivityLevel.entries.forEach { level ->
            SelectableListItem(
                title = level.name.replace("_", " "),
                subtitle = level.displayName,
                isSelected = state.activityLevel == level,
                onClick = { onActivityLevelSelect(level) },
                isEnabled = !isLoading
            )
        }
    }
}

@Composable
fun SelectableCard(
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
fun SelectableListItem(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isEnabled: Boolean
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val borderStroke = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = isSelected,
                onClick = onClick,
                enabled = isEnabled,
                role = Role.RadioButton
            ),
        shape = RoundedCornerShape(16.dp),
        border = borderStroke,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary
                ),
                enabled = isEnabled
            )
        }
    }
}

@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val scale by animateFloatAsState(
        targetValue = if (isEnabled) 1f else 0.95f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "button_scale"
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = isEnabled,
        shape = RoundedCornerShape(16.dp),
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
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (icon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = icon, contentDescription = null)
            }
        }
    }
}

// --- NEW: Redesigned BMI Result Card ---

@Composable
fun BMIResultCard(bmi: Double?, category: String?) {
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
                    color = color,
                    textAlign = TextAlign.End
                )
                Text(
                    text = "$category range: $range",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}