package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel

@Composable
fun MainContainer(viewModel: NutriViewModel) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val authState by viewModel.authState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Home/Diary, 1: Search, 2: Scanner, 3: Analytics, 4: Coach
    var splashAnimationFinished by remember { mutableStateOf(false) }

    val showSplash = authState is NutriViewModel.AuthState.Waiting || !splashAnimationFinished

    Crossfade(targetState = showSplash, label = "MainSplashTransition") { isSplash ->
        if (isSplash) {
            SplashScreen(onAnimationComplete = { splashAnimationFinished = true })
        } else {
            Crossfade(targetState = isLoggedIn, label = "AuthDashboardTransition") { loggedIn ->
                if (!loggedIn) {
                    LoginScreen(viewModel = viewModel)
                } else {
                    Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                // Sleek, Premium Floating Bottom Navigation Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(24.dp),
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.15f),
                                spotColor = NutriCoral.copy(alpha = 0.25f)
                            ),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = NutriTheme.surface),
                        border = BorderStroke(1.dp, NutriTheme.border.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tab 0: Home
                            CustomNavigationItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = Icons.Default.Home,
                                label = "Home",
                                testTag = "tab_home"
                            )

                            // Tab 1: Search
                            CustomNavigationItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = Icons.Default.Search,
                                label = "Search",
                                testTag = "tab_search"
                            )

                            // Tab 2: Scanner (Vibrant Prominent Center Coral Floating Action Button)
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .offset(y = (-14).dp)
                                    .testTag("tab_scanner")
                                    .clip(CircleShape)
                                    .clickable { selectedTab = 2 },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = CircleShape,
                                            clip = false,
                                            spotColor = NutriCoral
                                        )
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    NutriCoral,
                                                    Color(0xFFFF5224)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Scanner",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            // Tab 3: Analytics
                            CustomNavigationItem(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = Icons.Default.TrendingUp,
                                label = "Analytics",
                                testTag = "tab_analytics"
                            )

                            // Tab 4: Coach
                            CustomNavigationItem(
                                selected = selectedTab == 4,
                                onClick = { selectedTab = 4 },
                                icon = Icons.Default.Chat,
                                label = "Coach",
                                testTag = "tab_coach"
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                color = NutriTheme.background
            ) {
                when (selectedTab) {
                    0 -> DashboardScreen(viewModel = viewModel)
                    1 -> SearchFoodScreen(viewModel = viewModel)
                    2 -> FoodScannerScreen(viewModel = viewModel)
                    3 -> AnalyticsScreen(viewModel = viewModel)
                    4 -> CoachChatScreen(viewModel = viewModel)
                }
            }
        }
    }
}
}
}
}

@Composable
fun RowScope.CustomNavigationItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    testTag: String
) {
    val iconColor by animateColorAsState(
        targetValue = if (selected) NutriCoral else NutriTheme.textSecondary,
        label = "iconColor"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "indicatorWidth"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        
        Spacer(modifier = Modifier.height(2.dp))
        
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = iconColor
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        // Custom animated pill indicator under active tab!
        Box(
            modifier = Modifier
                .height(3.dp)
                .width(indicatorWidth)
                .clip(CircleShape)
                .background(NutriCoral)
        )
    }
}
