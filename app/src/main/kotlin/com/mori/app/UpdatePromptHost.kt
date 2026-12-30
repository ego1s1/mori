package com.mori.app

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.mori.core.designsystem.MoriAlertDialog
import com.mori.core.designsystem.MoriIcons
import com.mori.core.designsystem.MoriTextButton
import com.mori.core.designsystem.MoriTonalButton

/**
 * Launch update prompt. Silent unless [MoriAppViewModel.updatePrompt] holds
 * a newer release the user has not been shown yet. Rendered inside the app
 * lock gate, so it can never appear over the biometric prompt.
 */
@Composable
internal fun UpdatePromptHost(
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    viewModel: MoriAppViewModel = hiltViewModel(),
) {
    val prompt by viewModel.updatePrompt.collectAsStateWithLifecycle()
    val current = prompt ?: return
    val context = LocalContext.current

    MoriAlertDialog(
        onDismissRequest = { viewModel.dismissUpdatePrompt() },
        modifier = modifier,
        icon = MoriIcons.NewReleases,
        title = {
            Text(text = stringResource(R.string.update_available_title))
        },
        text = {
            Text(
                text = stringResource(
                    R.string.update_available_body,
                    current.version,
                    current.currentVersion,
                ),
            )
        },
        confirmButton = {
            MoriTonalButton(
                onClick = {
                    val url = current.apkUrl ?: current.htmlUrl
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                    viewModel.dismissUpdatePrompt()
                },
            ) {
                Text(
                    stringResource(
                        if (current.apkUrl != null) R.string.update_download
                        else R.string.update_view_release,
                    ),
                )
            }
        },
        dismissButton = {
            MoriTextButton(onClick = { viewModel.dismissUpdatePrompt() }) {
                Text(stringResource(R.string.update_later))
            }
        },
    )
}
