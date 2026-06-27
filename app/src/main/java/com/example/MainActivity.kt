package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MindPingTheme
import com.example.ui.theme.NoirSurfaceContainer
import com.example.ui.screens.*
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            MindPingTheme(isDarkTheme = viewModel.isDarkTheme) {
                MainLayout(viewModel)
            }
        }
    }
}

@Composable
fun MainLayout(viewModel: MainViewModel) {
    val isDark = viewModel.isDarkTheme

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            CustomBottomNavigationBar(
                activeTab = viewModel.activeTab,
                isDark = isDark,
                onTabSelected = { viewModel.activeTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (viewModel.activeTab) {
                0 -> SpeakScreen(viewModel)
                1 -> ExploreScreen(viewModel)
                2 -> TasksScreen(viewModel)
                3 -> ProfileScreen(viewModel)
            }
        }
    }
}

@Composable
fun CustomBottomNavigationBar(
    activeTab: Int,
    isDark: Boolean,
    onTabSelected: (Int) -> Unit
) {
    val navItems = listOf(
        NavigationItem("Speak", Icons.Default.KeyboardVoice, 0),
        NavigationItem("Explore", Icons.Default.Map, 1),
        NavigationItem("Tasks", Icons.Default.FormatListBulleted, 2),
        NavigationItem("Profile", Icons.Default.Person, 3)
    )

    // System navigation-bar safe padding explicitly applied as per instructions
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isDark) NoirSurfaceContainer.copy(alpha = 0.9f)
                else Color.White.copy(alpha = 0.95f)
            )
            .border(
                1.dp,
                if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF1F5F9),
                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .navigationBarsPadding() // Keep icons safe from gesture navigation bar overlap
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            navItems.forEach { item ->
                val isActive = activeTab == item.index

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(item.index) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (isActive) {
                            if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) {
                            if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                }
            }
        }
    }
}

data class NavigationItem(
    val label: String,
    val icon: ImageVector,
    val index: Int
)
