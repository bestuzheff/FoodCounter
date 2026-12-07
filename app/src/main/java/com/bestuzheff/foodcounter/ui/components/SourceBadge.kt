package com.bestuzheff.foodcounter.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bestuzheff.foodcounter.domain.model.ProductSource

@Composable
fun SourceBadge(
    source: ProductSource,
    modifier: Modifier = Modifier,
) {
    val container = when (source) {
        ProductSource.BASIC -> MaterialTheme.colorScheme.secondaryContainer
        ProductSource.MANUAL -> MaterialTheme.colorScheme.surfaceVariant
        ProductSource.OFF -> MaterialTheme.colorScheme.tertiaryContainer
        ProductSource.AI -> Color(0xFFFFE0B2)
    }
    val content = when (source) {
        ProductSource.BASIC -> MaterialTheme.colorScheme.onSecondaryContainer
        ProductSource.MANUAL -> MaterialTheme.colorScheme.onSurfaceVariant
        ProductSource.OFF -> MaterialTheme.colorScheme.onTertiaryContainer
        ProductSource.AI -> Color(0xFF6B3F00)
    }
    Surface(
        modifier = modifier,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = source.title,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
