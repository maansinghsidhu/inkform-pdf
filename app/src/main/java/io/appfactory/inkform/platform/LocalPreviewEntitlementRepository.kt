package io.appfactory.inkform.platform

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.appfactory.inkform.BuildConfig
import io.appfactory.inkform.data.prefs.createInkFormDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    storageDir: File? = null,
) : EntitlementRepository {
    private val dataStore = createInkFormDataStore(context, "entitlements", scope, storageDir)
    private val tierKey = stringPreferencesKey("preview_tier")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    private val refreshJob = scope.launch { refreshEntitlements() }

    override suspend fun setPreviewTier(tier: AppTier) {
        refreshJob.cancel()
        dataStore.edit { prefs ->
            prefs[tierKey] = tier.name
        }
        applyTier(tier)
    }

    override suspend fun refreshEntitlements() {
        val saved = runCatching { dataStore.data.first()[tierKey] }.getOrNull()
        val parsed = runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
        applyTier(parsed)
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
