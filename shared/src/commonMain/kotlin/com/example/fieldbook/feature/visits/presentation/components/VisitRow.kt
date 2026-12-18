package com.example.fieldbook.feature.visits.presentation.components

import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.fieldbook.core.ui.SyncStatusBadge
import com.example.fieldbook.core.util.formatTime
import com.example.fieldbook.feature.visits.domain.model.Visit
import fieldbook.shared.generated.resources.Res
import fieldbook.shared.generated.resources.visit_summary
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun VisitRow(visit: Visit, now: Instant, modifier: Modifier = Modifier) {
    ListItem(
        modifier = modifier,
        headlineContent = { Text(visit.shopName) },
        supportingContent = {
            Text(stringResource(Res.string.visit_summary, visit.outcome.label(), visit.createdAt.formatTime()))
        },
        trailingContent = {
            SyncStatusBadge(status = visit.syncStatus, retryInSeconds = secondsUntil(visit.nextAttemptAt, now))
        },
    )
}

/** Whole seconds until [at], rounded up, never negative. */
private fun secondsUntil(at: Instant?, now: Instant): Long {
    if (at == null) return 0
    val millis = (at - now).inWholeMilliseconds
    return ((millis + 999) / 1000).coerceAtLeast(0)
}
