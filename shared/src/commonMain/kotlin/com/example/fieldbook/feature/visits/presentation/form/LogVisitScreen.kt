package com.example.fieldbook.feature.visits.presentation.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fieldbook.core.ui.UiState
import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.presentation.components.label
import fieldbook.shared.generated.resources.Res
import fieldbook.shared.generated.resources.back
import fieldbook.shared.generated.resources.ic_arrow_back
import fieldbook.shared.generated.resources.log_visit
import fieldbook.shared.generated.resources.note_optional
import fieldbook.shared.generated.resources.outcome
import fieldbook.shared.generated.resources.outcome_required
import fieldbook.shared.generated.resources.save
import fieldbook.shared.generated.resources.shop_name
import fieldbook.shared.generated.resources.shop_name_required
import fieldbook.shared.generated.resources.something_went_wrong
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogVisitScreen(
    onDone: () -> Unit,
    viewModel: LogVisitViewModel = koinViewModel(),
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()

    LaunchedEffect(saveState) {
        if (saveState is UiState.Success) onDone()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.log_visit)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(painterResource(Res.drawable.ic_arrow_back), stringResource(Res.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = form.shopName,
                onValueChange = viewModel::onShopNameChange,
                label = { Text(stringResource(Res.string.shop_name)) },
                isError = form.showShopNameError,
                supportingText = if (form.showShopNameError) {
                    { Text(stringResource(Res.string.shop_name_required)) }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutcomePicker(selected = form.outcome, onSelect = viewModel::onOutcomeSelect)

            OutlinedTextField(
                value = form.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text(stringResource(Res.string.note_optional)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = viewModel::save,
                enabled = form.isValid && saveState != UiState.Loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.save))
            }

            (saveState as? UiState.Error)?.let { error ->
                Text(
                    text = error.message ?: stringResource(Res.string.something_went_wrong),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutcomePicker(selected: Outcome?, onSelect: (Outcome) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.outcome), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Outcome.entries.forEach { outcome ->
                FilterChip(
                    selected = outcome == selected,
                    onClick = { onSelect(outcome) },
                    label = { Text(outcome.label()) },
                )
            }
        }
        if (selected == null) {
            Text(
                stringResource(Res.string.outcome_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
