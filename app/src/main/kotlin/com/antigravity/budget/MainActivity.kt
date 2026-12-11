package com.antigravity.budget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antigravity.budget.ui.BudgetViewModel
import com.antigravity.budget.ui.NavTab
import com.antigravity.budget.ui.screens.InsightsScreen
import com.antigravity.budget.ui.screens.OverviewScreen
import com.antigravity.budget.ui.screens.ReceiptReviewSheet
import com.antigravity.budget.ui.screens.ScanReceiptScreen
import com.antigravity.budget.ui.screens.SearchScreen
import com.antigravity.budget.ui.screens.SettingsScreen
import com.antigravity.budget.ui.theme.AntigravityBudgetTheme
import com.antigravity.budget.ui.theme.AntigravityTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AntigravityBudgetApp()
        }
    }
}

@Composable
fun AntigravityBudgetApp(viewModel: BudgetViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(NavTab.OVERVIEW) }

    AntigravityBudgetTheme(themeMode = state.settings.themeMode) {
        val colors = AntigravityTheme.colors

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
        ) {
            val contentModifier = Modifier.fillMaxSize()

            when (activeTab) {
                NavTab.OVERVIEW -> OverviewScreen(
                    state = state,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onSelectMonth = viewModel::selectMonth,
                    onScanClick = { activeTab = NavTab.SCAN },
                    onViewInsightsClick = { activeTab = NavTab.INSIGHTS },
                    onReceiptClick = viewModel::openExistingReceipt,
                    onLoadSampleData = viewModel::loadSampleMonthData,
                    modifier = contentModifier
                )

                NavTab.SEARCH -> SearchScreen(
                    state = state,
                    onReceiptClick = viewModel::openExistingReceipt,
                    modifier = contentModifier
                )

                NavTab.SCAN -> ScanReceiptScreen(
                    state = state,
                    onScanUri = viewModel::scanReceiptUri,
                    onTrySampleReceipt = viewModel::trySampleReceiptScan,
                    onManualEntry = viewModel::openManualEntry,
                    onDismissError = viewModel::clearScanError,
                    modifier = contentModifier
                )

                NavTab.INSIGHTS -> InsightsScreen(
                    state = state,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onSelectMonth = viewModel::selectMonth,
                    onSelectTimeRange = viewModel::setTimeRange,
                    onSelectItemFilter = viewModel::setItemFilter,
                    onReceiptClick = viewModel::openExistingReceipt,
                    modifier = contentModifier
                )

                NavTab.SETTINGS -> SettingsScreen(
                    state = state,
                    onUpdateBudget = viewModel::updateMonthlyBudget,
                    onUpdateCurrency = viewModel::updateCurrency,
                    onUpdateThemeMode = viewModel::updateThemeMode,
                    onLoadSampleData = viewModel::loadSampleMonthData,
                    onClearAllData = viewModel::clearAllData,
                    modifier = contentModifier
                )
            }

            // Slim Frosted-Glass Bottom Bar (Spotify / Windows Taskbar style)
            FrostedBottomBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        val editor = state.editorState
        if (editor != null) {
            ReceiptReviewSheet(
                editorState = editor,
                currencySymbol = state.settings.currencySymbol,
                onDismiss = viewModel::dismissEditor,
                onSave = { merchant, dateMs, items ->
                    val isNew = editor.existingReceiptId == null
                    viewModel.saveEditedReceipt(merchant, dateMs, items)
                    if (isNew) {
                        activeTab = NavTab.OVERVIEW
                    }
                },
                onDeleteReceipt = viewModel::deleteReceipt
            )
        }
    }
}

private data class BottomNavSpec(
    val tab: NavTab,
    val icon: ImageVector,
    val isCenterAction: Boolean = false
)

@Composable
private fun FrostedBottomBar(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AntigravityTheme.colors
    val frostedGradient = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(
                colors.surfaceElevated.copy(alpha = 0.72f),
                colors.canvas.copy(alpha = 0.88f)
            )
        } else {
            listOf(
                colors.surface.copy(alpha = 0.76f),
                colors.surfaceElevated.copy(alpha = 0.90f)
            )
        }
    )

    val topSpecular = if (colors.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        colors.border.copy(alpha = 0.8f)
    }

    val items = listOf(
        BottomNavSpec(NavTab.OVERVIEW, Icons.Rounded.Dashboard),
        BottomNavSpec(NavTab.SEARCH, Icons.Rounded.Search),
        BottomNavSpec(NavTab.SCAN, Icons.Rounded.DocumentScanner, isCenterAction = true),
        BottomNavSpec(NavTab.INSIGHTS, Icons.Rounded.BarChart),
        BottomNavSpec(NavTab.SETTINGS, Icons.Rounded.Tune)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(frostedGradient)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = topSpecular, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = activeTab == item.tab
                val tint = when {
                    selected -> colors.accent
                    item.isCenterAction -> colors.textPrimary
                    else -> colors.textSecondary
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(item.tab) }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.tab.label,
                        tint = tint,
                        modifier = Modifier.size(if (item.isCenterAction) 26.dp else 20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (selected || item.isCenterAction) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
