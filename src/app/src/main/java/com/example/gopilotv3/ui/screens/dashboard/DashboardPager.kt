package com.example.gopilotv3.ui.screens.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.gopilotv3.domain.repository.ObdRepository
import com.example.gopilotv3.ui.screens.stats.StatsScreen
import com.example.gopilotv3.ui.screens.stats.StatsViewModelFactory
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun DashboardPager(
    obdRepository: ObdRepository,
    navController: NavController
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val titles = listOf("GAUGES", "STATS")

    Scaffold(
        topBar = {
            TabRow(selectedTabIndex = pagerState.currentPage) {
                titles.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = { Text(title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> {
                        // Gauge Dashboard
                        DashboardScreen(
                            viewModel = viewModel(
                                factory = DashboardViewModelFactory(obdRepository)
                            ),
                            navController = navController
                        )
                    }
                    1 -> {
                        // Stats & Performance
                        StatsScreen(
                            viewModel = viewModel(
                                factory = StatsViewModelFactory(
                                    LocalContext.current.applicationContext as android.app.Application,
                                    obdRepository
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}