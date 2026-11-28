package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bootDataStore: DataStore<Preferences> by preferencesDataStore(name = "dualboot_prefs")

class BootPreferencesRepository(private val context: Context) {

  private object Keys {
    val ASK_ON_BOOT = booleanPreferencesKey("ask_on_boot")
    val LOW_RAM_MODE = booleanPreferencesKey("low_ram_smooth_mode")
    val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
    val VNC_PROFILES_SERIALIZED = stringPreferencesKey("vnc_profiles_v1")
    val SELECTED_VNC_PROFILE_ID = stringPreferencesKey("selected_vnc_profile_id")
  }

  val preferencesFlow: Flow<BootPreferences> =
    context.bootDataStore.data.map { prefs ->
      val rawProfiles = prefs[Keys.VNC_PROFILES_SERIALIZED]
      val parsedProfiles =
        if (rawProfiles.isNullOrBlank()) defaultVncProfiles() else deserializeProfiles(rawProfiles)
      BootPreferences(
        askOnBoot = prefs[Keys.ASK_ON_BOOT] ?: true,
        lowRamSmoothMode = prefs[Keys.LOW_RAM_MODE] ?: true,
        pinnedPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
        vncProfiles = parsedProfiles.ifEmpty { defaultVncProfiles() },
        selectedVncProfileId = prefs[Keys.SELECTED_VNC_PROFILE_ID] ?: "alpine_local",
      )
    }

  suspend fun setAskOnBoot(enabled: Boolean) {
    context.bootDataStore.edit { it[Keys.ASK_ON_BOOT] = enabled }
  }

  suspend fun setLowRamSmoothMode(enabled: Boolean) {
    context.bootDataStore.edit { it[Keys.LOW_RAM_MODE] = enabled }
  }

  suspend fun togglePinnedPackage(packageName: String) {
    context.bootDataStore.edit { prefs ->
      val current = prefs[Keys.PINNED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
      if (current.contains(packageName)) {
        current.remove(packageName)
      } else if (current.size < 8) {
        current.add(packageName)
      }
      prefs[Keys.PINNED_PACKAGES] = current
    }
  }

  suspend fun saveVncProfile(profile: VncProfile) {
    context.bootDataStore.edit { prefs ->
      val current =
        prefs[Keys.VNC_PROFILES_SERIALIZED]?.let { deserializeProfiles(it) }?.toMutableList()
          ?: defaultVncProfiles().toMutableList()
      val existingIndex = current.indexOfFirst { it.id == profile.id }
      if (existingIndex >= 0) {
        current[existingIndex] = profile
      } else {
        current.add(0, profile)
      }
      prefs[Keys.VNC_PROFILES_SERIALIZED] = serializeProfiles(current)
      prefs[Keys.SELECTED_VNC_PROFILE_ID] = profile.id
    }
  }

  suspend fun deleteVncProfile(profileId: String) {
    context.bootDataStore.edit { prefs ->
      val current =
        prefs[Keys.VNC_PROFILES_SERIALIZED]?.let { deserializeProfiles(it) }?.toMutableList()
          ?: defaultVncProfiles().toMutableList()
      val updated = current.filterNot { it.id == profileId }.ifEmpty { defaultVncProfiles() }
      prefs[Keys.VNC_PROFILES_SERIALIZED] = serializeProfiles(updated)
      if (prefs[Keys.SELECTED_VNC_PROFILE_ID] == profileId) {
        prefs[Keys.SELECTED_VNC_PROFILE_ID] = updated.first().id
      }
    }
  }

  suspend fun selectVncProfile(profileId: String) {
    context.bootDataStore.edit { it[Keys.SELECTED_VNC_PROFILE_ID] = profileId }
  }

  companion object {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    fun serializeProfiles(profiles: List<VncProfile>): String =
      profiles.joinToString(RECORD_SEP) { p ->
        listOf(
          p.id.replace(FIELD_SEP, "").replace(RECORD_SEP, ""),
          p.name.replace(FIELD_SEP, " ").replace(RECORD_SEP, " "),
          p.host.replace(FIELD_SEP, "").replace(RECORD_SEP, ""),
          p.port.toString(),
          p.password.replace(FIELD_SEP, "").replace(RECORD_SEP, ""),
          p.lowRam16Bit.toString(),
          p.distroTag.replace(FIELD_SEP, " ").replace(RECORD_SEP, " "),
        ).joinToString(FIELD_SEP)
      }

    fun deserializeProfiles(raw: String): List<VncProfile> =
      raw.split(RECORD_SEP).mapNotNull { record ->
        val parts = record.split(FIELD_SEP)
        if (parts.size < 6) return@mapNotNull null
        VncProfile(
          id = parts[0],
          name = parts[1],
          host = parts[2],
          port = parts[3].toIntOrNull() ?: 5901,
          password = parts[4],
          lowRam16Bit = parts[5].toBooleanStrictOrNull() ?: true,
          distroTag = parts.getOrNull(6) ?: "Linux VNC",
        )
      }
  }
}
