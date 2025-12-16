package com.example.map_kelompok_b_uts.ui.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*================================== Activity Definition ================================== */
/**
 * Handles the onboarding flow shown to users the first time they open the app.
 */
class OnboardingActivity : ComponentActivity() {
    /**
     * Sets up the activity's content view with Jetpack Compose.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Allows UI to draw behind system bars for a modern look.
        enableEdgeToEdge()
        setContent {
            MAPUTSTheme {
                OnboardingScreen(onFinish = {
                    // When onboarding is done, go to the main authentication screen.
                    startActivity(Intent(this, AuthActivity::class.java))
                    finish()
                })
            }
        }
    }
}

/*================================== Main Screen Composable ================================== */
/**
 * Stateful composable that manages the logic for the onboarding pager.
 *
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    // Data source for the pages.
    val pages = OnboardingData.getPages()
    // State for the pager, remembers the current page and scroll progress.
    val pagerState = rememberPagerState(pageCount = { pages.size })
    // Coroutine scope to manually control animations like scrolling.
    val scope = rememberCoroutineScope()

    /*
     * This effect automatically scrolls the pager every 5 seconds.
     * `key1 = pagerState.currentPage` restarts the timer whenever the user swipes manually.
     */
    LaunchedEffect(pagerState.settledPage) {
        delay(5000)
        if (!pagerState.isScrollInProgress) {
            val nextPage = (pagerState.currentPage + 1) % pages.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    // Pass the state and logic down to the stateless UI component.
    OnboardingScreenContent(
        pages = pages,
        pagerState = pagerState,
        onNext = {
            scope.launch {
                if (pagerState.currentPage < pages.size - 1) {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                } else {
                    onFinish()
                }
            }
        },
        onGetStarted = onFinish
    )
}

/*================================== Screen Content & UI ================================== */
/**
 * Stateless UI for the onboarding screen. Easier to preview and test.
 */
@Composable
private fun OnboardingScreenContent(
    pages: List<OnboardingPage>,
    pagerState: PagerState,
    onNext: () -> Unit,
    onGetStarted: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // The swipeable container for the onboarding pages.
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { pageIndex ->
                val page = pages[pageIndex]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = page.image),
                        contentDescription = page.title,
                        modifier = Modifier.size(250.dp)
                    )
                    Spacer(modifier = Modifier.height(40.dp))
                    Text(
                        text = page.title,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = page.description,
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PagerIndicator(
                    pageCount = pages.size,
                    currentPage = pagerState.currentPage
                )

                // Show "Get Started" on the last page, "Next" on others.
                if (pagerState.currentPage == pages.size - 1) {
                    Button(
                        onClick = onGetStarted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Get Started")
                    }
                } else {
                    Button(
                        onClick = onNext,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Next")
                    }
                }
            }
        }
    }
}

/*================================== UI Components ================================== */
/**
 * Displays the classic dot indicator for the pager.
 */
@Composable
private fun PagerIndicator(pageCount: Int, currentPage: Int) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { iteration ->
            val isSelected = currentPage == iteration
            // Animate color and size for a smooth transition between dots.
            val color by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                label = "Indicator Color Animation"
            )
            val width by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 8.dp,
                label = "Indicator Width Animation"
            )

            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/*================================== Preview Composables ================================== */

@Preview(name = "Onboarding Light", showBackground = true)
@Composable
private fun OnboardingScreenPreviewLight() {
    MAPUTSTheme(darkTheme = false) {
        OnboardingScreenContent(
            pages = OnboardingData.getPages(),
            pagerState = rememberPagerState(pageCount = { 3 }),
            onNext = {},
            onGetStarted = {}
        )
    }
}

@Preview(name = "Onboarding Dark", showBackground = true)
@Composable
private fun OnboardingScreenPreviewDark() {
    MAPUTSTheme(darkTheme = true) {
        OnboardingScreenContent(
            pages = OnboardingData.getPages(),
            pagerState = rememberPagerState(pageCount = { 3 }),
            onNext = {},
            onGetStarted = {}
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. enableEdgeToEdge: Lets the app draw UI under the system status/navigation bars.
 *
 * 2. HorizontalPager: A Jetpack Compose layout that allows horizontal swiping between pages.
 *
 * 3. rememberPagerState: A composable function that creates and remembers the state for a Pager.
 *
 * 4. LaunchedEffect: A side-effect composable that runs a suspend function when a key changes.
 *
 * 5. rememberCoroutineScope: Gets a CoroutineScope tied to the composable's lifecycle, for launching async tasks.
 *
 * 6. animateColorAsState / animateDpAsState: Animate a value change (Color or Dp) smoothly over time.
 */