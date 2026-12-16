package org.hackertube.app.ui.update

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import org.hackertube.app.ui.common.openExternalUrl
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.update.AppUpdateManager
import org.hackertube.app.update.InstallLaunchResult
import org.hackertube.app.update.UpdateDownloadState

@Composable
fun AppUpdateDialogHost(updateManager: AppUpdateManager) {
  val state by updateManager.state.collectAsState()
  val update = state.availableUpdate ?: return
  if (!state.showPrompt) return

  val context = LocalContext.current

  fun tryLaunchInstall(apkFile: File) {
    when (val result = updateManager.launchApkInstaller(apkFile)) {
      InstallLaunchResult.Launched -> Unit
      InstallLaunchResult.NeedsPermission -> {
        updateManager.markNeedsInstallPermission()
      }
      is InstallLaunchResult.Failed -> {
        updateManager.markInstallError(result.message)
      }
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) {
    if (updateManager.canRequestPackageInstalls()) {
      val apk = updateManager.getReadyApkFile()
      if (apk != null) {
        tryLaunchInstall(apk)
      } else {
        updateManager.startDownloadAndInstall { file ->
          tryLaunchInstall(file)
        }
      }
    } else {
      updateManager.markNeedsInstallPermission()
    }
  }

  fun installWithPermissionPrompt(apkFile: File) {
    when (val result = updateManager.launchApkInstaller(apkFile)) {
      InstallLaunchResult.Launched -> Unit
      InstallLaunchResult.NeedsPermission -> {
        updateManager.markNeedsInstallPermission()
        permissionLauncher.launch(updateManager.buildUnknownSourcesSettingsIntent())
      }
      is InstallLaunchResult.Failed -> {
        updateManager.markInstallError(result.message)
      }
    }
  }

  AlertDialog(
    onDismissRequest = { updateManager.remindMeLater() },
    shape = RoundedCornerShape(24.dp),
    icon = {
      Icon(
        imageVector = Icons.Rounded.SystemUpdate,
        contentDescription = null,
        tint = HackerOrange,
        modifier = Modifier.size(32.dp),
      )
    },
    title = {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Update available",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color = HackerOrange.copy(alpha = 0.14f),
        ) {
          val sizeLabel = if (update.apkSizeBytes > 0L) {
            " · ${Formatter.formatShortFileSize(context, update.apkSizeBytes)}"
          } else {
            ""
          }
          Text(
            text = "v${state.currentVersion} → v${update.version}$sizeLabel",
            style = MaterialTheme.typography.labelMedium,
            color = HackerOrange,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        if (update.title.isNotBlank() && !update.title.equals(update.tagName, ignoreCase = true)) {
          Text(
            text = update.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(Modifier.height(6.dp))
        }

        val notes = update.releaseNotes.ifBlank {
          "A new version of HackerTube is ready with improvements and fixes."
        }
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 180.dp)
            .verticalScroll(rememberScrollState()),
        ) {
          Text(
            text = notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        when (val dl = state.downloadState) {
          is UpdateDownloadState.Downloading -> {
            Spacer(Modifier.height(14.dp))
            val progress = dl.progress
            if (progress != null) {
              LinearProgressIndicator(
                progress = { progress },
                color = HackerOrange,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${Formatter.formatShortFileSize(context, dl.bytesDownloaded)} / ${Formatter.formatShortFileSize(context, dl.totalBytes)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${(progress * 100).toInt()}%",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = HackerOrange,
                )
              }
            } else {
              LinearProgressIndicator(
                color = HackerOrange,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Downloading ${Formatter.formatShortFileSize(context, dl.bytesDownloaded)}…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          is UpdateDownloadState.ReadyToInstall -> {
            Spacer(Modifier.height(12.dp))
            Text(
              text = "Update downloaded and ready to install.",
              style = MaterialTheme.typography.labelMedium,
              color = HackerOrange,
              fontWeight = FontWeight.Medium,
            )
          }
          UpdateDownloadState.NeedsInstallPermission -> {
            Spacer(Modifier.height(12.dp))
            Text(
              text = "Allow HackerTube to install unknown apps in Settings, then return to finish installing.",
              style = MaterialTheme.typography.bodySmall,
              color = HackerOrange,
            )
          }
          is UpdateDownloadState.Error -> {
            Spacer(Modifier.height(12.dp))
            Text(
              text = dl.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
          UpdateDownloadState.Idle -> Unit
        }
      }
    },
    confirmButton = {
      when (val dl = state.downloadState) {
        is UpdateDownloadState.Downloading -> {
          TextButton(onClick = { updateManager.cancelDownload() }) {
            Text("Cancel download")
          }
        }
        is UpdateDownloadState.ReadyToInstall -> {
          Button(
            onClick = { installWithPermissionPrompt(File(dl.apkPath)) },
            colors = ButtonDefaults.buttonColors(
              containerColor = HackerOrange,
              contentColor = Color.White,
            ),
          ) {
            Text("Install now")
          }
        }
        UpdateDownloadState.NeedsInstallPermission -> {
          Button(
            onClick = { permissionLauncher.launch(updateManager.buildUnknownSourcesSettingsIntent()) },
            colors = ButtonDefaults.buttonColors(
              containerColor = HackerOrange,
              contentColor = Color.White,
            ),
          ) {
            Text("Allow & Install")
          }
        }
        is UpdateDownloadState.Error -> {
          if (update.apkDownloadUrl.isNullOrBlank()) {
            Button(
              onClick = {
                openExternalUrl(context, update.releasePageUrl)
                updateManager.remindMeLater()
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = HackerOrange,
                contentColor = Color.White,
              ),
            ) {
              Text("Open release")
            }
          } else {
            Button(
              onClick = {
                updateManager.startDownloadAndInstall { file ->
                  installWithPermissionPrompt(file)
                }
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = HackerOrange,
                contentColor = Color.White,
              ),
            ) {
              Text("Retry")
            }
          }
        }
        UpdateDownloadState.Idle -> {
          Button(
            onClick = {
              if (update.apkDownloadUrl.isNullOrBlank()) {
                openExternalUrl(context, update.releasePageUrl)
                updateManager.remindMeLater()
              } else {
                updateManager.startDownloadAndInstall { file ->
                  installWithPermissionPrompt(file)
                }
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = HackerOrange,
              contentColor = Color.White,
            ),
          ) {
            Text("Update & Install")
          }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = { updateManager.remindMeLater() }) {
        Text("Remind me later")
      }
    },
  )
}
