package mobi.lab.sample.common.dialog

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import mobi.lab.components.compose.theme.LabTheme
import mobi.lab.components.compose.widget.progress.LabIndeterminateCircularIndicator
import mobi.lab.sample.R
import mobi.lab.sample.common.ui.AppTheme

@Composable
fun ProgressDialog(
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.demo_text_loading),
    onDismissRequest: () -> Unit = {},
    properties: DialogProperties = DialogProperties(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ),
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        ProgressDialogContent(
            message = message,
            modifier = modifier,
        )
    }
}

@Composable
private fun ProgressDialogContent(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = LabTheme.colors.surface,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabIndeterminateCircularIndicator(
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = message,
                style = LabTheme.typography.bodyMedium,
                color = LabTheme.colors.onSurface,
            )
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun PreviewProgressDialogLight() {
    AppTheme(isDark = false) {
        ProgressDialogContent(message = "Loading")
    }
}

@Preview(name = "Dark", showBackground = true)
@Composable
private fun PreviewProgressDialogDark() {
    AppTheme(isDark = true) {
        ProgressDialogContent(message = "Loading")
    }
}
