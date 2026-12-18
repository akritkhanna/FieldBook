package com.example.fieldbook.feature.visits.presentation.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fieldbook.core.ui.LoadingState
import com.example.fieldbook.core.ui.MessageState
import com.example.fieldbook.core.ui.UiState
import com.example.fieldbook.feature.visits.presentation.components.VisitRow
import fieldbook.shared.generated.resources.Res
import fieldbook.shared.generated.resources.app_name
import fieldbook.shared.generated.resources.ic_add
import fieldbook.shared.generated.resources.log_visit
import fieldbook.shared.generated.resources.no_visits_today
import fieldbook.shared.generated.resources.no_visits_today_hint
import fieldbook.shared.generated.resources.simulate_offline
import fieldbook.shared.generated.resources.simulate_offline_hint
import fieldbook.shared.generated.resources.something_went_wrong
import fieldbook.shared.generated.resources.sync_now
import fieldbook.shared.generated.resources.waiting_to_sync
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayVisitsScreen(
    onLogVisit: () -> Unit,
    viewModel: TodayVisitsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.app_name)) },
                actions = {
                    TextButton(onClick = viewModel::syncNow) { Text(stringResource(Res.string.sync_now)) }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onLogVisit,
                icon = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(Res.string.log_visit)) },
            )
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (val current = state) {
            UiState.Idle, UiState.Loading -> LoadingState(modifier)
            is UiState.Error -> MessageState(
                title = stringResource(Res.string.something_went_wrong),
                hint = current.message,
                modifier = modifier,
            )
            is UiState.Success -> TodayVisitsContent(
                content = current.data,
                onSimulateOfflineChange = viewModel::setSimulateOffline,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun TodayVisitsContent(
    content: TodayVisitsContent,
    onSimulateOfflineChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        SimulateOfflineRow(checked = content.simulateOffline, onCheckedChange = onSimulateOfflineChange)
        if (content.waitingCount > 0) WaitingBanner(content.waitingCount)
        HorizontalDivider()

        if (content.visits.isEmpty()) {
            MessageState(
                title = stringResource(Res.string.no_visits_today),
                hint = stringResource(Res.string.no_visits_today_hint),
            )
        } else {
            // Bottom padding keeps the last row clear of the FAB.
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                items(content.visits, key = { it.id }) { visit ->
                    VisitRow(visit = visit, now = content.now)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun SimulateOfflineRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(Res.string.simulate_offline)) },
        supportingContent = { Text(stringResource(Res.string.simulate_offline_hint)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
    )
}

@Composable
private fun WaitingBanner(count: Int) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = pluralStringResource(Res.plurals.waiting_to_sync, count, count),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
