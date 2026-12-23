package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CaptionConfig
import com.example.model.DefaultPresets
import com.example.model.PresetConfig
import com.example.model.PresetSyncState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsBottomSheet(
  userPresets: List<PresetConfig>,
  activePresetId: String?,
  presetSyncState: PresetSyncState,
  currentConfig: CaptionConfig,
  onApplyPreset: (PresetConfig) -> Unit,
  onSavePreset: (String, CaptionConfig) -> Unit,
  onDeletePreset: (PresetConfig) -> Unit,
  sheetState: SheetState,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var presetName by remember { mutableStateOf("") }
  var showAddDialog by remember { mutableStateOf(false) }
  var builtInExpanded by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("presets_bottom_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = stringResource(R.string.sheet_presets_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = stringResource(R.string.sheet_presets_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close_tools))
        }
      }

      // Subtle one-line warning when current style is not saved/matches a preset
      if (presetSyncState != PresetSyncState.SAVED) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("preset_unsaved_warning"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = Icons.Default.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(13.dp)
          )
          Text(
            text = stringResource(
              if (presetSyncState == PresetSyncState.MODIFIED) {
                R.string.preset_warning_modified
              } else {
                R.string.preset_warning_unsaved
              }
            ),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.tertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // User presets header with compact "New Preset" action
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        PresetSectionTitle(stringResource(R.string.section_user_presets))
        FilledTonalButton(
          onClick = {
            presetName = ""
            showAddDialog = true
          },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
          modifier = Modifier
            .height(32.dp)
            .testTag("preset_add_button")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(2.dp))
          Text(
            text = stringResource(R.string.action_add_preset),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      if (userPresets.isEmpty()) {
        Text(
          text = stringResource(R.string.presets_empty_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 2.dp)
        )
      } else {
        userPresets.forEach { preset ->
          PresetRow(
            preset = preset,
            isActive = preset.id == activePresetId,
            onApply = { onApplyPreset(preset) },
            onDelete = { onDeletePreset(preset) }
          )
        }
      }

      // Built-in presets: collapsed by default to avoid wasting vertical space
      val activeBuiltIn = DefaultPresets.list.firstOrNull { it.id == activePresetId }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .clickable { builtInExpanded = !builtInExpanded }
          .padding(vertical = 6.dp)
          .testTag("builtin_presets_toggle"),
        verticalAlignment = Alignment.CenterVertically
      ) {
        PresetSectionTitle(stringResource(R.string.section_builtin_presets))
        if (!builtInExpanded && activeBuiltIn != null) {
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = activeBuiltIn.displayName(context),
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
        Icon(
          imageVector = if (builtInExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = stringResource(R.string.cd_toggle_builtin_presets),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp)
        )
      }

      if (builtInExpanded) {
        DefaultPresets.list.forEach { preset ->
          PresetRow(
            preset = preset,
            isActive = preset.id == activePresetId,
            onApply = { onApplyPreset(preset) }
          )
        }
      }
    }
  }

  if (showAddDialog) {
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      modifier = Modifier.testTag("preset_add_dialog"),
      title = {
        Text(
          text = stringResource(R.string.dialog_add_preset_title),
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.dialog_add_preset_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          val focusRequester = remember { FocusRequester() }
          OutlinedTextField(
            value = presetName,
            onValueChange = { presetName = it },
            label = { Text(stringResource(R.string.field_preset_name)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(focusRequester)
              .testTag("preset_name_field")
          )
          LaunchedEffect(Unit) {
            focusRequester.requestFocus()
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSavePreset(presetName, currentConfig)
            showAddDialog = false
            presetName = ""
          },
          enabled = presetName.isNotBlank(),
          modifier = Modifier.testTag("preset_save_button")
        ) {
          Text(stringResource(R.string.action_save_preset))
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showAddDialog = false
            presetName = ""
          }
        ) {
          Text(stringResource(R.string.action_cancel))
        }
      }
    )
  }
}

@Composable
private fun PresetSectionTitle(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    fontSize = 10.sp,
    color = MaterialTheme.colorScheme.primary,
    letterSpacing = 0.8.sp
  )
}

@Composable
private fun PresetRow(
  preset: PresetConfig,
  isActive: Boolean,
  onApply: () -> Unit,
  onDelete: (() -> Unit)? = null
) {
  val context = LocalContext.current
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (isActive) {
      MaterialTheme.colorScheme.secondaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    },
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .clickable(onClick = onApply)
      .testTag("preset_item_${preset.id}")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 36.dp)
        .padding(
          start = 10.dp,
          end = if (onDelete != null) 2.dp else 10.dp,
          top = 2.dp,
          bottom = 2.dp
        ),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (isActive) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = stringResource(R.string.preset_active_badge),
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
      }

      Text(
        text = preset.displayName(context),
        style = MaterialTheme.typography.bodySmall,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(0.4f)
      )

      Spacer(modifier = Modifier.width(12.dp))

      Text(
        text = preset.displayDescription(context),
        style = MaterialTheme.typography.bodySmall,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        modifier = Modifier.weight(0.6f)
      )

      if (onDelete != null) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onDelete)
            .testTag("preset_delete_${preset.id}"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = stringResource(R.string.action_delete_preset),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp)
          )
        }
      }
    }
  }
}
