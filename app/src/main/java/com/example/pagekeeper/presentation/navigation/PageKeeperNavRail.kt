package com.example.pagekeeper.presentation.navigation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.components.PageKeeperIconButton
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.components.ImportBookButton

@Composable
fun PageKeeperNavRail(
    currentDestination: TopLevelDestination,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectDestination: (TopLevelDestination) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val railWidth by animateDpAsState(
        targetValue = if (isExpanded) 200.dp else 96.dp,
        label = "NavRailWidth",
    )

    Column(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .clipToBounds()
            .padding(
                horizontal = if (isExpanded) 16.dp else 0.dp,
                vertical = 8.dp,
            ),
        horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        PageKeeperIconButton(
            iconRes = if (isExpanded) R.drawable.ic_menu_open else R.drawable.ic_menu,
            contentDescriptionRes = if (isExpanded) R.string.cd_collapse_menu else R.string.cd_expand_menu,
            onClick = onToggleExpanded,
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (isExpanded) {
            ImportBookButton(
                onClick = onImportClick,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            )
        } else {
            CompactImportButton(onClick = onImportClick)
        }

        Spacer(modifier = Modifier.height(52.dp))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TopLevelDestination.entries.forEach { destination ->
                val isSelected = destination == currentDestination
                if (isExpanded) {
                    NavigationPillItem(
                        destination = destination,
                        isSelected = isSelected,
                        onClick = { onSelectDestination(destination) },
                    )
                } else {
                    CollapsedRailDestinationItem(
                        destination = destination,
                        isSelected = isSelected,
                        onClick = { onSelectDestination(destination) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactImportButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PageKeeperTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.size(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.bgMain,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_import_book),
            contentDescription = stringResource(id = R.string.action_import_book),
            modifier = Modifier.size(24.dp),
            tint = colors.bgMain,
        )
    }
}

@Composable
private fun CollapsedRailDestinationItem(
    destination: TopLevelDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PageKeeperTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isSelected) colors.bgActive else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    id = if (isSelected) destination.activeIconRes else destination.inactiveIconRes,
                ),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = colors.icons,
            )
        }
        Text(
            text = stringResource(id = destination.labelRes),
            style = PageKeeperTheme.typography.bodySRegular.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
            ),
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PageKeeperNavRailPreviewBase(isExpanded: Boolean) {
    PageKeeperTheme {
        PageKeeperNavRail(
            currentDestination = TopLevelDestination.LIBRARY,
            isExpanded = isExpanded,
            onToggleExpanded = {},
            onSelectDestination = {},
            onImportClick = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 96, heightDp = 640)
@Composable
private fun PageKeeperNavRailCollapsedPreview() {
    PageKeeperNavRailPreviewBase(isExpanded = false)
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 200, heightDp = 640)
@Composable
private fun PageKeeperNavRailExpandedPreview() {
    PageKeeperNavRailPreviewBase(isExpanded = true)
}
