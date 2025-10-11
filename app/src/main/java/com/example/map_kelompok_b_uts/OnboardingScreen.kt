package com.example.map_kelompok_b_uts

import android.content.res.Configuration
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.repo.OnboardingPreferences
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.viewmodel.OnboardingData
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)

// Main component
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit // Callback function to execute when onboarding is completed or skipped.
) {
    // Get the current context to initialize preferences.
    val context = LocalContext.current
    // Remember an instance of OnboardingPreferences to manage state persistence.
    val onboardingPreferences = remember { OnboardingPreferences(context) }
    // Get a coroutine scope to launch async operations like page scrolling.
    val scope = rememberCoroutineScope()

    // Retrieve the list of onboarding pages from the data source.
    val pages = OnboardingData.getPages()
    // Create and remember the state for the HorizontalPager.
    val pagerState = rememberPagerState(pageCount = { pages.size })

    // Root container Box that fills the entire screen.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing) // Apply padding for system bars.
    ) {
        // Main Column layout for screen content.
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animate the scale of the logo and title for a bouncy effect on entry.
            val logoScale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ), label = "logo_scale"
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Row (logo + app names)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .scale(logoScale) // Apply the scale animation.
            ) {
                // PlaceHolder Logo
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Logo",
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // The application title Text.
                Text(
                    text = "FaceWell",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Pager for swiping through onboarding pages.
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f) // Takes up the remaining vertical space.
                    .fillMaxWidth()
            ) { page ->
                // Renders the content for a single onboarding page.
                OnboardingPage(
                    page = pages[page],
                    isCurrentPage = pagerState.currentPage == page,
                    pageCount = pages.size,
                    currentPage = pagerState.currentPage
                )
            }

            // Column for the action buttons at the bottom.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animate the scale of the primary button for a bouncy effect.
                val buttonScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ), label = "button_scale"
                )

                // The primary action button ("Next" or "Get Started").
                Button(
                    onClick = {
                        scope.launch {
                            // If it's the last page, finish onboarding; otherwise, go to the next page.
                            if (pagerState.currentPage == pages.size - 1) {
                                onboardingPreferences.setOnboardingCompleted()
                                onFinished()
                            } else {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(buttonScale), // Apply the scale animation.
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    // Dynamically change button text based on the current page.
                    Text(
                        text = if (pagerState.currentPage == pages.size - 1) "Get Started" else "Next",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // The secondary "Skip" button.
                TextButton(
                    onClick = {
                        scope.launch {
                            // Mark onboarding as completed and trigger the onFinished callback.
                            onboardingPreferences.setOnboardingCompleted()
                            onFinished()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Skip",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

// Component Page Indicator
@Composable
fun CustomPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
) {
    // Row to horizontally
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Create an indicator for each page.
        repeat(pageCount) { index ->
            val isActive = currentPage == index

            // Animate the width of the indicator to stretch when active.
            val width by animateDpAsState(
                targetValue = if (isActive) 24.dp else 8.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ), label = "indicator_width_$index"
            )

            // Animate the color change between active and inactive states.
            val color by animateColorAsState(
                targetValue = if (isActive) activeColor else inactiveColor,
                animationSpec = tween(300), label = "indicator_color_$index"
            )

            // The visual Box representing a single indicator.
            Box(
                modifier = Modifier
                    .width(width)
                    .height(8.dp)
                    // Animate shape from circle to rounded rectangle.
                    .clip(if (isActive) RoundedCornerShape(4.dp) else CircleShape)
                    .background(color)
            )
        }
    }
}

// Component Onboarding
@Composable
fun OnboardingPage(
    page: com.example.map_kelompok_b_uts.viewmodel.OnboardingPage,
    isCurrentPage: Boolean,
    pageCount: Int,
    currentPage: Int
) {
    // Animate the image scale: larger when the page is current, smaller otherwise.
    val imageScale by animateFloatAsState(
        targetValue = if (isCurrentPage) 1f else 0.85f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ), label = "image_scale"
    )

    // Animate the alpha (opacity) of content: fully visible when current, faded otherwise.
    val alpha by animateFloatAsState(
        targetValue = if (isCurrentPage) 1f else 0.3f,
        animationSpec = tween(400), label = "content_alpha"
    )

    // Column layout for the image
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // The main image
        Image(
            painter = painterResource(id = page.image),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(horizontal = 16.dp)
                .scale(imageScale) // Apply scale animation.
                .graphicsLayer(alpha = alpha), // Apply alpha animation.
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Page Indicator
        CustomPageIndicator(
            pageCount = pageCount,
            currentPage = currentPage,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // The title text
        Text(
            text = page.title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer(alpha = alpha) // Apply alpha animation.
        )

        Spacer(modifier = Modifier.height(16.dp))

        // The description text
        Text(
            text = page.description,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer(alpha = alpha) // Apply alpha animation.
        )
    }
}

/*================================== Preview Composables ================================== */

// Light Mode Onboarding Screen
@Preview(name = "Onboarding Light", showBackground = true, showSystemUi = true, group = "Onboarding")
@Composable
private fun OnboardingScreenLightPreview() {
    MAPUTSTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            OnboardingScreen(onFinished = {})
        }
    }
}

// Dark Mode Onboarding Screen
@Preview(name = "Onboarding Dark", showBackground = true, showSystemUi = true, group = "Onboarding", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingScreenDarkPreview() {
    MAPUTSTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            OnboardingScreen(onFinished = {})
        }
    }
}