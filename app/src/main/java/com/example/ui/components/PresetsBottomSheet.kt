package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CaptionConfig
import com.example.model.DefaultPresets
import com.example.model.PresetConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsBottomSheet(
  userPresets: List<PresetConfig>,
  activePresetId: String?,
  currentConfig: CaptionConfig,
  onApplyPreset: (PresetConfig) -> Unit,
  onSavePreset: (String, CaptionConfig) -> Unit,
  onDeletePreset: (PresetConfig) -> Unit,
  sheetState: SheetState,
  onDismiss: () -> Unit
) {
  var presetName by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("presets_bottom_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp)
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

      // Save current style as a new preset
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = stringResource(R.string.section_save_current_preset),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 0.8.sp
          )

          OutlinedTextField(
            value = presetName,
            onValueChange = { presetName = it },
            label = { Text(stringResource(R.string.field_preset_name)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("preset_name_field")
          )

          Button(
            onClick = {
              onSavePreset(presetName, currentConfig)
              presetName = ""
            },
            enabled = presetName.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("preset_save_button")
          ) {
            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_save_preset), fontSize = 13.sp)
          }
        }
      }

      // User presets
      PresetSectionTitle(stringResource(R.string.section_user_presets))
      if (userPresets.isEmpty()) {
        Text(
          text = stringResource(R.string.presets_empty_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 4.dp)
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

      // Built-in presets
      PresetSectionTitle(stringResource(R.string.section_builtin_presets))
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

@Composable
private fun PresetSectionTitle(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    fontSize = 10.sp,
    color = MaterialTheme.colorScheme.primary,
    letterSpacing = 0.8.sp,
    modifier = Modifier.padding(top = 4.dp)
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
    shape = RoundedCornerShape(10.dp),
    color = if (isActive) {
      MaterialTheme.colorScheme.secondaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    },
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onApply)
      .testTag("preset_item_${preset.id}")
  ) {
    Row(
      modifier = Modifier.padding(
        start = 12.dp,
        end = if (onDelete != null) 4.dp else 12.dp,
        top = 10.dp,
        bottom = 10.dp
      ),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (isActive) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = stringResource(R.string.preset_active_badge),
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = preset.displayName(context),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = preset.displayDescription(context),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (onDelete != null) {
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("preset_delete_${preset.id}")
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = stringResource(R.string.action_delete_preset),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }
}
