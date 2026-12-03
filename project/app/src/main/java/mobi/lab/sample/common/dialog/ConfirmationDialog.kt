package mobi.lab.sample.common.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import mobi.lab.components.compose.theme.LabTheme
import mobi.lab.components.compose.widget.button.LabTextButton
import mobi.lab.sample.common.ui.AppTheme

@Composable
fun ConfirmationDialog(
    message: String,
    positiveButtonText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    negativeButtonText: String? = null,
    properties: DialogProperties = DialogProperties(),
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = properties,
    ) {
        ConfirmationDialogContent(
            message = message,
            positiveButtonText = positiveButtonText,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            modifier = modifier,
            title = title,
            negativeButtonText = negativeButtonText,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfirmationDialogContent(
    message: String,
    positiveButtonText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    negativeButtonText: String? = null,
) {
    Surface(
        modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
        shape = AlertDialogDefaults.shape,
        color = LabTheme.colors.surface,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = LabTheme.typography.titleLarge,
                    color = LabTheme.colors.onSurface,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = message,
                style = LabTheme.typography.bodyMedium,
                color = LabTheme.colors.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(24.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (negativeButtonText != null) {
                    LabTextButton(
                        text = negativeButtonText,
                        onClick = onDismiss,
                    )
                }
                LabTextButton(
                    text = positiveButtonText,
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Preview(name = "Light - Single Action", showBackground = true)
@Composable
private fun PreviewConfirmationDialogSingleActionLight() {
    AppTheme(isDark = false) {
        ConfirmationDialogContent(
            title = "Error",
            message = "Something went wrong. Please try again.",
            positiveButtonText = "OK",
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Light - Two Actions", showBackground = true)
@Composable
private fun PreviewConfirmationDialogTwoActionsLight() {
    AppTheme(isDark = false) {
        ConfirmationDialogContent(
            title = "Log out?",
            message = "Are you sure you want to log out?",
            positiveButtonText = "Log out",
            negativeButtonText = "Cancel",
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Dark - Two Actions", showBackground = true)
@Composable
private fun PreviewConfirmationDialogTwoActionsDark() {
    AppTheme(isDark = true) {
        ConfirmationDialogContent(
            title = "Log out?",
            message = "Are you sure you want to log out?",
            positiveButtonText = "Log out",
            negativeButtonText = "Cancel",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
