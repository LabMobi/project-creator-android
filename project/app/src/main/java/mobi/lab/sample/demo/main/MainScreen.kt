package mobi.lab.sample.demo.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import mobi.lab.components.compose.theme.LabTheme
import mobi.lab.components.compose.widget.button.LabButton
import mobi.lab.components.compose.widget.button.LabOutlinedButton
import mobi.lab.sample.R
import mobi.lab.sample.common.debug.DebugMenuContext
import mobi.lab.sample.common.dialog.ConfirmationDialog
import mobi.lab.sample.common.ui.AppTheme
import mobi.lab.sample.common.ui.AppTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    showLogoutConfirmation: Boolean,
    onOpenPrototypeClicked: () -> Unit,
    onLogoutClicked: () -> Unit,
    onLogoutConfirmed: () -> Unit,
    onLogoutDismissed: () -> Unit,
) {
    AppTheme {
        if (showLogoutConfirmation) {
            ConfirmationDialog(
                title = stringResource(R.string.dialog_logout_title),
                message = stringResource(R.string.dialog_logout_message),
                positiveButtonText = stringResource(R.string.title_log_out),
                negativeButtonText = stringResource(R.string.button_cancel),
                onConfirm = onLogoutConfirmed,
                onDismiss = onLogoutDismissed,
            )
        }

        Scaffold(
            topBar = {
                AppTopAppBar(
                    title = stringResource(R.string.demo_title_prototype),
                    debugContext = {
                        DebugMenuContext(
                            screenName = "MainScreen",
                            isAuthenticated = true,
                        )
                    },
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(LabTheme.colors.background)
            ) {
                Image(
                    painter = painterResource(R.drawable.demo_img_brush),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(LabTheme.colors.primary),
                    modifier = Modifier.align(Alignment.BottomEnd)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = dimensionResource(R.dimen.size_48))
                ) {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.size_48)))

                    Text(
                        text = stringResource(R.string.demo_text_experience_prototype),
                        style = LabTheme.typography.headlineLarge,
                        color = LabTheme.colors.primary
                    )

                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.size_24)))

                    Text(
                        text = stringResource(R.string.demo_text_experience_prototype_description),
                        style = LabTheme.typography.bodyLarge,
                        color = LabTheme.colors.primary
                    )

                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.size_48)))

                    LabButton(
                        onClick = onOpenPrototypeClicked,
                        text = stringResource(R.string.demo_title_open_prototype),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.size_16)))

                    LabOutlinedButton(
                        onClick = onLogoutClicked,
                        text = stringResource(R.string.title_log_out),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.size_16)))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewMainScreen() {
    MainScreen(
        showLogoutConfirmation = false,
        onOpenPrototypeClicked = {},
        onLogoutClicked = {},
        onLogoutConfirmed = {},
        onLogoutDismissed = {},
    )
}
