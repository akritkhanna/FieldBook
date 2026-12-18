package com.example.fieldbook.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.fieldbook.feature.visits.domain.model.SyncStatus
import fieldbook.shared.generated.resources.Res
import fieldbook.shared.generated.resources.ic_check_circle
import fieldbook.shared.generated.resources.ic_error
import fieldbook.shared.generated.resources.ic_schedule
import fieldbook.shared.generated.resources.ic_sync
import fieldbook.shared.generated.resources.status_failed_retrying
import fieldbook.shared.generated.resources.status_pending
import fieldbook.shared.generated.resources.status_synced
import fieldbook.shared.generated.resources.status_syncing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Icon + label (never colour alone). [retryInSeconds] is only used for FAILED.
 */
@Composable
fun SyncStatusBadge(status: SyncStatus, retryInSeconds: Long, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (icon: DrawableResource, label: String, container: Color, content: Color) = when (status) {
        SyncStatus.PENDING -> BadgeStyle(
            Res.drawable.ic_schedule, stringResource(Res.string.status_pending),
            colors.secondaryContainer, colors.onSecondaryContainer,
        )
        SyncStatus.SYNCING -> BadgeStyle(
            Res.drawable.ic_sync, stringResource(Res.string.status_syncing),
            colors.tertiaryContainer, colors.onTertiaryContainer,
        )
        SyncStatus.SYNCED -> BadgeStyle(
            Res.drawable.ic_check_circle, stringResource(Res.string.status_synced),
            colors.primaryContainer, colors.onPrimaryContainer,
        )
        SyncStatus.FAILED -> BadgeStyle(
            Res.drawable.ic_error, stringResource(Res.string.status_failed_retrying, retryInSeconds),
            colors.errorContainer, colors.onErrorContainer,
        )
    }
    Surface(modifier = modifier, shape = CircleShape, color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private data class BadgeStyle(
    val icon: DrawableResource,
    val label: String,
    val container: Color,
    val content: Color,
)
