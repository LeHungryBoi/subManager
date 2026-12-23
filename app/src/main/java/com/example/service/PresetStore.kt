package com.example.service

import android.content.Context
import com.example.model.CaptionConfig
import com.example.model.CaptionFontFamily
import com.example.model.EdgeType
import com.example.model.PresetConfig
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists user-created caption style presets as JSON inside SharedPreferences.
 */
class PresetStore(context: Context) {

  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadUserPresets(): List<PresetConfig> {
    val raw = prefs.getString(KEY_USER_PRESETS, null) ?: return emptyList()
    return try {
      val array = JSONArray(raw)
      val result = mutableListOf<PresetConfig>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val id = obj.optString(KEY_ID)
        val configObj = obj.optJSONObject(KEY_CONFIG)
        if (id.isBlank() || configObj == null) continue
        result += PresetConfig(
          id = id,
          name = obj.optString(KEY_NAME),
          description = obj.optString(KEY_DESCRIPTION),
          config = decodeConfig(configObj)
        )
      }
      result
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun saveUserPresets(presets: List<PresetConfig>) {
    val array = JSONArray()
    presets.forEach { preset ->
      array.put(
        JSONObject().apply {
          put(KEY_ID, preset.id)
          put(KEY_NAME, preset.name)
          put(KEY_DESCRIPTION, preset.description)
          put(KEY_CONFIG, encodeConfig(preset.config))
        }
      )
    }
    prefs.edit().putString(KEY_USER_PRESETS, array.toString()).apply()
  }

  private fun encodeConfig(config: CaptionConfig): JSONObject = JSONObject().apply {
    put("fontScale", config.fontScale.toDouble())
    put("textColor", config.textColor)
    put("textOpacity", config.textOpacity.toDouble())
    put("edgeType", config.edgeType.name)
    put("edgeColor", config.edgeColor)
    put("edgeWidth", config.edgeWidth.toDouble())
    put("backgroundColor", config.backgroundColor)
    put("backgroundOpacity", config.backgroundOpacity.toDouble())
    put("backgroundCornerRadius", config.backgroundCornerRadius.toDouble())
    put("backgroundPaddingH", config.backgroundPaddingH.toDouble())
    put("backgroundPaddingV", config.backgroundPaddingV.toDouble())
    put("windowColor", config.windowColor)
    put("windowOpacity", config.windowOpacity.toDouble())
    put("fontFamily", config.fontFamily.name)
    put("isBold", config.isBold)
    put("letterSpacing", config.letterSpacing.toDouble())
    put("lineHeightMultiplier", config.lineHeightMultiplier.toDouble())
    put("verticalPositionPercent", config.verticalPositionPercent.toDouble())
  }

  private fun decodeConfig(obj: JSONObject): CaptionConfig {
    val defaults = CaptionConfig()
    return CaptionConfig(
      fontScale = obj.optDouble("fontScale", defaults.fontScale.toDouble()).toFloat(),
      textColor = obj.optLong("textColor", defaults.textColor),
      textOpacity = obj.optDouble("textOpacity", defaults.textOpacity.toDouble()).toFloat(),
      edgeType = enumOrDefault(obj.optString("edgeType"), defaults.edgeType),
      edgeColor = obj.optLong("edgeColor", defaults.edgeColor),
      edgeWidth = obj.optDouble("edgeWidth", defaults.edgeWidth.toDouble()).toFloat(),
      backgroundColor = obj.optLong("backgroundColor", defaults.backgroundColor),
      backgroundOpacity = obj.optDouble("backgroundOpacity", defaults.backgroundOpacity.toDouble()).toFloat(),
      backgroundCornerRadius = obj.optDouble("backgroundCornerRadius", defaults.backgroundCornerRadius.toDouble()).toFloat(),
      backgroundPaddingH = obj.optDouble("backgroundPaddingH", defaults.backgroundPaddingH.toDouble()).toFloat(),
      backgroundPaddingV = obj.optDouble("backgroundPaddingV", defaults.backgroundPaddingV.toDouble()).toFloat(),
      windowColor = obj.optLong("windowColor", defaults.windowColor),
      windowOpacity = obj.optDouble("windowOpacity", defaults.windowOpacity.toDouble()).toFloat(),
      fontFamily = enumOrDefault(obj.optString("fontFamily"), defaults.fontFamily),
      isBold = obj.optBoolean("isBold", defaults.isBold),
      letterSpacing = obj.optDouble("letterSpacing", defaults.letterSpacing.toDouble()).toFloat(),
      lineHeightMultiplier = obj.optDouble("lineHeightMultiplier", defaults.lineHeightMultiplier.toDouble()).toFloat(),
      verticalPositionPercent = obj.optDouble("verticalPositionPercent", defaults.verticalPositionPercent.toDouble()).toFloat()
    )
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

  private companion object {
    const val PREFS_NAME = "subscale_presets"
    const val KEY_USER_PRESETS = "user_presets_v1"
    const val KEY_ID = "id"
    const val KEY_NAME = "name"
    const val KEY_DESCRIPTION = "description"
    const val KEY_CONFIG = "config"
  }
}
