package com.example.fieldbook.feature.visits.presentation.components

import androidx.compose.runtime.Composable
import com.example.fieldbook.feature.visits.domain.model.Outcome
import fieldbook.shared.generated.resources.Res
import fieldbook.shared.generated.resources.outcome_follow_up
import fieldbook.shared.generated.resources.outcome_not_interested
import fieldbook.shared.generated.resources.outcome_order_placed
import fieldbook.shared.generated.resources.outcome_shop_closed
import org.jetbrains.compose.resources.stringResource

@Composable
fun Outcome.label(): String = stringResource(
    when (this) {
        Outcome.ORDER_PLACED -> Res.string.outcome_order_placed
        Outcome.FOLLOW_UP -> Res.string.outcome_follow_up
        Outcome.NOT_INTERESTED -> Res.string.outcome_not_interested
        Outcome.SHOP_CLOSED -> Res.string.outcome_shop_closed
    }
)
