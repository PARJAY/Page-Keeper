package com.example.pagekeeper.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.components.PageKeeperIconButton
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme
import com.example.pagekeeper.presentation.library.components.ImportBookButton

@Composable
fun PageKeeperDrawerSheet(
    currentDestination: TopLevelDestination,
    onSelectDestination: (TopLevelDestination) -> Unit,
    onImportClick: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalDrawerSheet(
        modifier = modifier.width(260.dp),
        drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
        drawerContainerColor = PageKeeperTheme.colors.bgMain,
    ) {
        PageKeeperDrawerContent(
            currentDestination = currentDestination,
            onSelectDestination = onSelectDestination,
            onImportClick = onImportClick,
            onCloseDrawer = onCloseDrawer,
        )
    }
}

@Composable
internal fun PageKeeperDrawerContent(
    currentDestination: TopLevelDestination,
    onSelectDestination: (TopLevelDestination) -> Unit,
    onImportClick: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        PageKeeperIconButton(
            iconRes = R.drawable.ic_menu_open,
            contentDescriptionRes = R.string.cd_close_menu,
            onClick = onCloseDrawer,
        )

        Spacer(modifier = Modifier.height(4.dp))

        ImportBookButton(onClick = onImportClick)

        Spacer(modifier = Modifier.height(52.dp))

        TopLevelDestination.entries.forEach { destination ->
            val isSelected = destination == currentDestination
            NavigationPillItem(
                destination = destination,
                isSelected = isSelected,
                onClick = { onSelectDestination(destination) },
            )
        }
    }
}

@Composable
internal fun NavigationPillItem(
    destination: TopLevelDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PageKeeperTheme.colors
    val backgroundColor = if (isSelected) colors.bgActive else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(
                id = if (isSelected) destination.activeIconRes else destination.inactiveIconRes,
            ),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = colors.icons,
        )
        Text(
            text = stringResource(id = destination.labelRes),
            style = PageKeeperTheme.typography.bodyMMedium,
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8, widthDp = 260, heightDp = 640)
@Composable
private fun PageKeeperDrawerPreview() {
    PageKeeperTheme {
        PageKeeperDrawerContent(
            currentDestination = TopLevelDestination.LIBRARY,
            onSelectDestination = {},
            onImportClick = {},
            onCloseDrawer = {},
        )
    }
}
