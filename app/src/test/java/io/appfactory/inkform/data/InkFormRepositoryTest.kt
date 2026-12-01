package io.appfactory.inkform.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.appfactory.inkform.AppContainer
import io.appfactory.inkform.data.crypto.ProfileCryptoEngine
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.FormSourceType
import io.appfactory.inkform.domain.model.FormStatus
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.domain.security.AuditDigest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class InkFormRepositoryTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
    }

    @After
    fun tearDown() {
        container.ocrEngine.close()
        container.database.close()
    }

    @Test
    fun profileCryptoEngine_encryptsAndDecryptsRoundTrip() {
        val crypto = ProfileCryptoEngine(context)
        val plaintext = "742 Cedar Ridge Ln • EIN 93-0482910"
        val ciphertext = crypto.encrypt(plaintext)

        assertNotEquals(plaintext, ciphertext)
        assertTrue(ciphertext.startsWith("SW1:") || ciphertext.startsWith("KS1:"))
        assertEquals(plaintext, crypto.decrypt(ciphertext))
        assertEquals("", crypto.decrypt(""))
    }

    @Test
    fun vaultRepository_seedsStarterVault_andSwitchesActiveProfile() = runBlocking {
        val vault = container.vaultRepository
        vault.ensureStarterVaultSeeded()

        val seededProfiles = vault.profilesFlow.first()
        val seededStamps = vault.stampsFlow.first()
        val seededSignatures = vault.signaturesFlow.first()

        assertEquals(3, seededProfiles.size)
        assertEquals(3, seededStamps.size)
        assertEquals(1, seededSignatures.size)
        assertEquals(1, seededProfiles.count { it.isDefault })

        val customProfile =
            IdentityProfile(
                id = "profile_custom_test",
                label = "Contracting LLC",
                category = ProfileCategory.BUSINESS,
                fullName = "Jordan Mercer",
                email = "jordan@mercer.example.org",
                company = "Mercer Works LLC",
                isDefault = true,
            )
        vault.saveProfile(customProfile)

        val afterSave = vault.profilesFlow.first()
        assertEquals(4, afterSave.size)
        assertEquals("profile_custom_test", afterSave.first { it.isDefault }.id)

        val originalId = seededProfiles.first().id
        vault.setDefaultProfile(originalId)
        val afterSwitch = vault.profilesFlow.first()
        assertEquals(1, afterSwitch.count { it.isDefault })
        assertEquals(originalId, afterSwitch.first { it.isDefault }.id)
    }

    @Test
    fun inkFormRepository_opensDemoDetectsAppliesAndExportsPdf() = runBlocking {
        container.vaultRepository.ensureStarterVaultSeeded()
        val profile = container.vaultRepository.profilesFlow.first().first { it.isDefault }
        val signature = container.vaultRepository.signaturesFlow.first().first()
        val template = DemoFormCatalog.allTemplates.first()

        val doc = container.repository.openOrCreateDemoForm(template)
        assertEquals(FormSourceType.DEMO_FORM, doc.sourceType)
        assertEquals(FormStatus.DRAFT, doc.status)
        assertTrue(File(doc.localPath).exists())

        val (_, detected) =
            container.repository.detectFieldsOnPage(
                document = doc,
                pageIndex = 0,
                profile = profile,
                todayFormatted = "11/29/2026",
            )
        assertTrue(detected.isNotEmpty())

        val appliedCount =
            container.repository.applyDetectedFields(
                document = doc,
                fields = detected,
                defaultInkHex = InkColorPreset.PRUSSIAN_BLUE.argbHex,
                activeSignatureId = signature.id,
            )
        assertTrue(appliedCount > 0)

        val updatedDoc = container.repository.observeDocument(doc.id).first()!!
        val exported = container.packetService.exportFlattenedPdf(updatedDoc, includeAuditFooter = true)

        assertTrue(exported.file.exists())
        assertTrue(exported.file.length() > 0L)
        assertEquals(64, exported.sha256Hex.length)
        assertEquals(AuditDigest.sha256Hex(exported.file.readBytes()), exported.sha256Hex)
    }

    @Test
    fun inkFormRepository_runsBatchPacketAutoFillAcrossAllThreeTemplates() = runBlocking {
        container.vaultRepository.ensureStarterVaultSeeded()
        val profile = container.vaultRepository.profilesFlow.first().first { it.isDefault }
        val signature = container.vaultRepository.signaturesFlow.first().first()
        val templates = DemoFormCatalog.allTemplates
        assertEquals(3, templates.size)

        val result =
            container.packetService.runBatchPacketAutoFill(
                BatchPacketRequest(
                    packetTitle = "Onboarding Packet",
                    templates = templates,
                    profile = profile,
                    todayFormatted = "11/29/2026",
                    defaultInkHex = InkColorPreset.PRUSSIAN_BLUE.argbHex,
                    activeSignatureId = signature.id,
                ),
            )

        assertEquals("Onboarding Packet", result.packetName)
        assertEquals(3, result.documentsUpdated)
        assertTrue(result.totalFieldsApplied > 0)
        assertEquals(3, result.auditDigests.size)
        assertTrue(result.auditDigests.all { it.length == 64 })

        val docs = container.repository.documentsFlow.first()
        assertEquals(3, docs.size)
        assertTrue(docs.all { it.status == FormStatus.SIGNED && it.lastExportPath != null })
    }
}
