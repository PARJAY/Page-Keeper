package com.example.pagekeeper.presentation.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagekeeper.R
import com.example.pagekeeper.presentation.designsystem.theme.PageKeeperTheme

@Composable
fun ImportBookButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PageKeeperTheme.colors.primary,
            contentColor = PageKeeperTheme.colors.bgMain,
        ),
        contentPadding = contentPadding,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_import_book),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = PageKeeperTheme.colors.bgMain,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(id = R.string.action_import_book),
            style = PageKeeperTheme.typography.bodyMMedium,
            color = PageKeeperTheme.colors.bgMain,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFDFCF8)
@Composable
private fun ImportBookButtonPreview() {
    PageKeeperTheme {
        ImportBookButton(onClick = {})
    }
}
