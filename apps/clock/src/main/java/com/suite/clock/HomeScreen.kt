package com.suite.clock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeScreen(alarmDao: AlarmDao) {
    val alarms by alarmDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabState = rememberSaveableStateHolder()
    val tabs = listOf(
        ClockTab(
            label = stringResource(R.string.tab_alarm),
            icon = Icons.Outlined.Alarm,
            selectedIcon = Icons.Filled.Alarm,
        ),
        ClockTab(
            label = stringResource(R.string.tab_stopwatch),
            icon = Icons.Outlined.Timer,
            selectedIcon = Icons.Filled.Timer,
        ),
        ClockTab(
            label = stringResource(R.string.tab_timer),
            icon = Icons.Outlined.HourglassBottom,
            selectedIcon = Icons.Filled.HourglassBottom,
        ),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = { ClockTabBar(selected = tab, onSelect = { tab = it }, items = tabs) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            tabState.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> AlarmScreen(alarms = alarms, alarmDao = alarmDao)
                    1 -> StopwatchScreen()
                    else -> TimerScreen()
                }
            }
        }
    }
}
