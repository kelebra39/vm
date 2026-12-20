package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.obd.BoostUnit
import com.example.obd.ElmProtocol
import com.example.obd.PollingProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.diagDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "vm_diagnost_prefs")

data class DiagnosticPreferences(
  val lastAdapterAddress: String = "",
  val lastAdapterName: String = "",
  val preferredProtocol: ElmProtocol = ElmProtocol.ISO_9141_2,
  val pollingIntervalMs: Long = 500L,
  val boostUnit: BoostUnit = BoostUnit.BAR_GAUGE,
  val slowKLineTiming: Boolean = true,
  val pollingProfile: PollingProfile = PollingProfile.FAST_CORE,
)

class DiagnosticPreferencesRepository(private val context: Context) {

  private object Keys {
    val LAST_ADAPTER_ADDRESS = stringPreferencesKey("last_adapter_address")
    val LAST_ADAPTER_NAME = stringPreferencesKey("last_adapter_name")
    val PREFERRED_PROTOCOL = stringPreferencesKey("preferred_protocol")
    val POLLING_INTERVAL_MS = longPreferencesKey("polling_interval_ms")
    val BOOST_UNIT = stringPreferencesKey("boost_unit")
    val SLOW_KLINE_TIMING = booleanPreferencesKey("slow_kline_timing")
    val POLLING_PROFILE = stringPreferencesKey("polling_profile")
  }

  val preferences: Flow<DiagnosticPreferences> =
    context.diagDataStore.data.map { prefs ->
      val protocolName = prefs[Keys.PREFERRED_PROTOCOL]
      val protocol =
        ElmProtocol.entries.firstOrNull { it.name == protocolName } ?: ElmProtocol.ISO_9141_2
      val boostName = prefs[Keys.BOOST_UNIT]
      val boostUnit = BoostUnit.entries.firstOrNull { it.name == boostName } ?: BoostUnit.BAR_GAUGE
      val profileName = prefs[Keys.POLLING_PROFILE]
      val profile =
        PollingProfile.entries.firstOrNull { it.name == profileName } ?: PollingProfile.FAST_CORE

      DiagnosticPreferences(
        lastAdapterAddress = prefs[Keys.LAST_ADAPTER_ADDRESS].orEmpty(),
        lastAdapterName = prefs[Keys.LAST_ADAPTER_NAME].orEmpty(),
        preferredProtocol = protocol,
        pollingIntervalMs = prefs[Keys.POLLING_INTERVAL_MS] ?: 500L,
        boostUnit = boostUnit,
        slowKLineTiming = prefs[Keys.SLOW_KLINE_TIMING] ?: true,
        pollingProfile = profile,
      )
    }

  suspend fun saveLastAdapter(address: String, name: String) {
    context.diagDataStore.edit { prefs ->
      prefs[Keys.LAST_ADAPTER_ADDRESS] = address
      prefs[Keys.LAST_ADAPTER_NAME] = name
    }
  }

  suspend fun setPreferredProtocol(protocol: ElmProtocol) {
    context.diagDataStore.edit { prefs -> prefs[Keys.PREFERRED_PROTOCOL] = protocol.name }
  }

  suspend fun setPollingInterval(intervalMs: Long) {
    context.diagDataStore.edit { prefs -> prefs[Keys.POLLING_INTERVAL_MS] = intervalMs }
  }

  suspend fun setBoostUnit(unit: BoostUnit) {
    context.diagDataStore.edit { prefs -> prefs[Keys.BOOST_UNIT] = unit.name }
  }

  suspend fun setSlowKLineTiming(enabled: Boolean) {
    context.diagDataStore.edit { prefs -> prefs[Keys.SLOW_KLINE_TIMING] = enabled }
  }

  suspend fun setPollingProfile(profile: PollingProfile) {
    context.diagDataStore.edit { prefs -> prefs[Keys.POLLING_PROFILE] = profile.name }
  }
}
