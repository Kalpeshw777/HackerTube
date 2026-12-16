package org.hackertube.app.ui.settings

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.PerformanceMode
import org.hackertube.app.data.model.SiteStats
import org.hackertube.app.data.model.ThemeMode
import org.hackertube.app.ui.common.LiquidGlassChip
import org.hackertube.app.ui.common.TopicOnboardingSheet
import org.hackertube.app.ui.common.openExternalUrl
import org.hackertube.app.ui.common.shareApp
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidGlass
import org.hackertube.app.update.AppUpdateManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  repository: HackerTubeRepository,
  updateManager: AppUpdateManager,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val library by repository.libraryState.collectAsState()
  val updateState by updateManager.state.collectAsState()
  val settings = library.settings
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  val snackbar = remember { SnackbarHostState() }

  var stats by remember { mutableStateOf<SiteStats?>(null) }
  var showClearHistoryDialog by remember { mutableStateOf(false) }
  var showImportDialog by remember { mutableStateOf(false) }
  var showTopicsSheet by remember { mutableStateOf(false) }
  var importJsonText by remember { mutableStateOf("") }

  LaunchedEffect(Unit) {
    runCatching { repository.getStats() }.onSuccess { stats = it }
  }

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbar) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Settings & About", fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Text(
          text = "Appearance & Liquid Glass",
          style = MaterialTheme.typography.titleSmall,
          color = HackerOrange,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }

      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp)),
        ) {
          val transparent = ListItemDefaults.colors(containerColor = Color.Transparent)
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Theme", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Defaults to your phone's theme. Switch between Light and Dark anytime.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ThemeMode.entries.forEach { mode ->
                val (label, icon) = when (mode) {
                  ThemeMode.SYSTEM -> "Phone" to Icons.Outlined.BrightnessAuto
                  ThemeMode.LIGHT -> "Light" to Icons.Outlined.LightMode
                  ThemeMode.DARK -> "Dark" to Icons.Outlined.DarkMode
                }
                val selected = settings.themeMode == mode
                LiquidGlassChip(
                  label = label,
                  selected = selected,
                  leadingIcon = {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (selected) HackerOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  onClick = {
                    scope.launch { repository.local.updateSettings { it.copy(themeMode = mode) } }
                  },
                )
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Show video frames instead of thumbnails") },
            supportingContent = {
              Text("Show a real frame from the middle of each video instead of clickbait thumbnails.")
            },
            trailingContent = {
              Switch(
                checked = settings.useVideoFrames,
                onCheckedChange = { checked ->
                  scope.launch {
                    repository.local.updateSettings { it.copy(useVideoFrames = checked) }
                  }
                },
              )
            },
            modifier = Modifier.clickable {
              scope.launch {
                repository.local.updateSettings { it.copy(useVideoFrames = !it.useVideoFrames) }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Autoplay videos when opened") },
            supportingContent = { Text("Start playback immediately in the embedded player.") },
            trailingContent = {
              Switch(
                checked = settings.autoplayEmbed,
                onCheckedChange = { checked ->
                  scope.launch {
                    repository.local.updateSettings { it.copy(autoplayEmbed = checked) }
                  }
                },
              )
            },
            modifier = Modifier.clickable {
              scope.launch {
                repository.local.updateSettings { it.copy(autoplayEmbed = !it.autoplayEmbed) }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Background audio when screen locked") },
            supportingContent = { Text("Keep audio playing in the background and on your lock screen.") },
            trailingContent = {
              Switch(
                checked = settings.backgroundAudio,
                onCheckedChange = { checked ->
                  scope.launch {
                    repository.local.updateSettings { it.copy(backgroundAudio = checked) }
                  }
                },
              )
            },
            modifier = Modifier.clickable {
              scope.launch {
                repository.local.updateSettings { it.copy(backgroundAudio = !it.backgroundAudio) }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Picture-in-Picture (PiP)") },
            supportingContent = { Text("Float the video in a small window when leaving the app.") },
            trailingContent = {
              Switch(
                checked = settings.pipEnabled,
                onCheckedChange = { checked ->
                  scope.launch {
                    repository.local.updateSettings { it.copy(pipEnabled = checked) }
                  }
                },
              )
            },
            modifier = Modifier.clickable {
              scope.launch {
                repository.local.updateSettings { it.copy(pipEnabled = !it.pipEnabled) }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Preferred feed topics") },
            supportingContent = {
              val count = settings.preferredTopics.size
              Text(
                if (count > 0) "$count topic${if (count == 1) "" else "s"} selected for For You"
                else "Pick topics to customize your For You feed",
              )
            },
            modifier = Modifier.clickable { showTopicsSheet = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Performance", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Optimize Liquid Glass animations for your device.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PerformanceMode.entries.forEach { mode ->
                val label = when (mode) {
                  PerformanceMode.AUTO -> "Auto"
                  PerformanceMode.HIGH_QUALITY -> "Rich Glass"
                  PerformanceMode.LOW_END_SMOOTH -> "Ultra Smooth"
                }
                LiquidGlassChip(
                  label = label,
                  selected = settings.performanceMode == mode,
                  onClick = {
                    scope.launch { repository.local.updateSettings { it.copy(performanceMode = mode) } }
                  },
                )
              }
            }
          }
        }
      }

      item {
        Text(
          text = "Privacy & On-Device Storage (No Sign-In)",
          style = MaterialTheme.typography.titleSmall,
          color = HackerOrange,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
      }

      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp)),
        ) {
          val transparent = ListItemDefaults.colors(containerColor = Color.Transparent)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Pause watch history") },
            supportingContent = { Text("Videos you open won't be added to local history.") },
            trailingContent = {
              Switch(
                checked = settings.pauseWatchHistory,
                onCheckedChange = { checked ->
                  scope.launch {
                    repository.local.updateSettings { it.copy(pauseWatchHistory = checked) }
                  }
                },
              )
            },
            modifier = Modifier.clickable {
              scope.launch {
                repository.local.updateSettings { it.copy(pauseWatchHistory = !it.pauseWatchHistory) }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Anonymous usage stats") },
            supportingContent = {
              Text("Share only an anonymous install ID and app version (never your history or searches).")
            },
            trailingContent = {
              Switch(
                checked = settings.anonymousAnalytics,
                onCheckedChange = { checked ->
                  scope.launch {
                    repository.local.updateSettings { it.copy(anonymousAnalytics = checked) }
                  }
                },
              )
            },
            modifier = Modifier.clickable {
              scope.launch {
                repository.local.updateSettings { it.copy(anonymousAnalytics = !it.anonymousAnalytics) }
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Export local library backup") },
            supportingContent = {
              Text("Share/save your history, likes, saved videos & playlists as JSON.")
            },
            modifier = Modifier.clickable {
              val exported = repository.local.exportJson()
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "hackertube_backup.json")
                putExtra(Intent.EXTRA_TEXT, exported)
              }
              context.startActivity(Intent.createChooser(intent, "Export HackerTube backup"))
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Restore library from JSON") },
            supportingContent = { Text("Paste a previously exported JSON backup.") },
            modifier = Modifier.clickable { showImportDialog = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            headlineContent = { Text("Clear watch history (${library.history.size})") },
            supportingContent = { Text("Delete all locally stored watch history.") },
            modifier = Modifier.clickable { showClearHistoryDialog = true },
          )
        }
      }

      item {
        Text(
          text = "About HackerTube",
          style = MaterialTheme.typography.titleSmall,
          color = HackerOrange,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
      }

      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        ) {
          Text("HackerTube", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(4.dp))
          Text(
            text = "The YouTube videos that Hacker News keeps telling each other to watch — browsable, searchable, and personal with zero account required.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          stats?.let { s ->
            val nf = NumberFormat.getNumberInstance(Locale.US)
            Spacer(Modifier.height(10.dp))
            Text(
              text = "${nf.format(s.videos)} videos · ${nf.format(s.comments)} HN comments · ${s.categories} topics · ${s.firstYear}–${s.lastYear}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Spacer(Modifier.height(10.dp))
          Row {
            TextButton(onClick = { openExternalUrl(context, "https://hackertube.org/about") }) {
              Text("hackertube.org/about")
            }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = { openExternalUrl(context, "https://hackertube.org/data") }) {
              Text("Open data (ODC-By 1.0)")
            }
          }
          HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
          )
          val transparent = ListItemDefaults.colors(containerColor = Color.Transparent)
          val availableUpdate = updateState.availableUpdate
          ListItem(
            colors = transparent,
            leadingContent = {
              Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = if (availableUpdate != null) HackerOrange else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            headlineContent = {
              Text(
                text = if (availableUpdate != null) {
                  "Update available: v${availableUpdate.version}"
                } else {
                  "App updates"
                },
                color = if (availableUpdate != null) HackerOrange else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (availableUpdate != null) FontWeight.SemiBold else FontWeight.Normal,
              )
            },
            supportingContent = {
              val statusText = when {
                updateState.isChecking -> "Checking for updates… (Current: v${updateState.currentVersion})"
                availableUpdate != null -> "Tap to update & install · Current: v${updateState.currentVersion}"
                updateState.lastCheckError != null -> "${updateState.lastCheckError} · Tap to retry"
                updateState.lastCheckedUpToDate -> "You're up to date (v${updateState.currentVersion})"
                else -> "Current version: v${updateState.currentVersion} · Tap to check"
              }
              Text(statusText)
            },
            trailingContent = {
              if (updateState.isChecking) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = HackerOrange,
                )
              }
            },
            modifier = Modifier.clickable(enabled = !updateState.isChecking) {
              if (availableUpdate != null) {
                updateManager.openPrompt()
              } else {
                updateManager.checkForUpdates(isManual = true)
              }
            },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ListItem(
            colors = transparent,
            leadingContent = {
              Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            headlineContent = { Text("Share HackerTube") },
            supportingContent = { Text("Invite friends to try HackerTube (free & open-source).") },
            modifier = Modifier.clickable { shareApp(context) },
          )
        }
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }

  if (showClearHistoryDialog) {
    AlertDialog(
      onDismissRequest = { showClearHistoryDialog = false },
      title = { Text("Clear watch history?") },
      text = { Text("This deletes all ${library.history.size} watched items stored on your device.") },
      confirmButton = {
        TextButton(onClick = {
          scope.launch {
            repository.local.clearHistory()
            snackbar.showSnackbar("Watch history cleared")
          }
          showClearHistoryDialog = false
        }) { Text("Clear") }
      },
      dismissButton = {
        TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showImportDialog) {
    AlertDialog(
      onDismissRequest = { showImportDialog = false },
      title = { Text("Restore from JSON") },
      text = {
        OutlinedTextField(
          value = importJsonText,
          onValueChange = { importJsonText = it },
          label = { Text("Paste exported JSON") },
          maxLines = 6,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            scope.launch {
              repository.local.importJson(importJsonText)
                .onSuccess {
                  snackbar.showSnackbar("Library restored")
                  showImportDialog = false
                  importJsonText = ""
                }
                .onFailure {
                  snackbar.showSnackbar("Invalid JSON backup")
                }
            }
          },
          enabled = importJsonText.isNotBlank(),
        ) { Text("Restore") }
      },
      dismissButton = {
        TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showTopicsSheet) {
    TopicOnboardingSheet(
      repository = repository,
      initialSelected = settings.preferredTopics,
      onSave = { topics ->
        showTopicsSheet = false
        scope.launch {
          repository.local.updateSettings {
            it.copy(hasCompletedOnboarding = true, preferredTopics = topics)
          }
          repository.rerollSeed()
          snackbar.showSnackbar("Feed topics updated")
        }
      },
      onSkip = { showTopicsSheet = false },
    )
  }
}
