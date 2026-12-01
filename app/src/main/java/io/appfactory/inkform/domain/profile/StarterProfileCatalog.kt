package io.appfactory.inkform.domain.profile

import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.domain.model.OfficialStampStyle
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.model.SignatureStroke
import io.appfactory.inkform.domain.model.StrokePoint

object StarterProfileCatalog {
    fun defaultProfiles(nowMs: Long): List<IdentityProfile> = listOf(
        IdentityProfile(
            id = "profile_personal_elena",
            label = "Personal",
            category = ProfileCategory.PERSONAL,
            fullName = "Elena Vance",
            email = "elena.vance@example.org",
            phone = "(503) 555-0148",
            dateOfBirth = "04/18/1991",
            streetAddress = "742 Cedar Ridge Ln, Apt 4B",
            city = "Portland",
            stateRegion = "OR",
            postalCode = "97205",
            country = "United States",
            company = "Vance Architecture Studio",
            jobTitle = "Senior Architect",
            taxOrIdRef = "ID-8472-OR",
            isDefault = true,
            updatedAtMs = nowMs,
        ),
        IdentityProfile(
            id = "profile_business_vance",
            label = "Business",
            category = ProfileCategory.BUSINESS,
            fullName = "Elena Vance",
            email = "billing@vance-studio.example.com",
            phone = "(503) 555-0192",
            dateOfBirth = "04/18/1991",
            streetAddress = "1180 NW Flanders St, Suite 310",
            city = "Portland",
            stateRegion = "OR",
            postalCode = "97209",
            country = "United States",
            company = "Vance Architecture Studio",
            jobTitle = "Principal Architect",
            taxOrIdRef = "EIN 93-0482910",
            isDefault = false,
            updatedAtMs = nowMs,
        ),
        IdentityProfile(
            id = "profile_family_mateo",
            label = "Family Member",
            category = ProfileCategory.FAMILY,
            fullName = "Mateo Vance",
            email = "elena.vance@example.org",
            phone = "(503) 555-0148",
            dateOfBirth = "09/12/2013",
            streetAddress = "742 Cedar Ridge Ln, Apt 4B",
            city = "Portland",
            stateRegion = "OR",
            postalCode = "97205",
            country = "United States",
            company = "",
            jobTitle = "Student",
            taxOrIdRef = "MEM-2091",
            isDefault = false,
            updatedAtMs = nowMs,
        ),
    )

    fun defaultStamps(nowMs: Long): List<CompanyStamp> = listOf(
        CompanyStamp(
            id = "stamp_company_seal",
            title = "VANCE ARCHITECTURE",
            subtitle = "PORTLAND • EST. 2019",
            style = OfficialStampStyle.COMPANY_SEAL,
            inkColorHex = InkColorPreset.BRASS_NIB.argbHex,
            createdAtMs = nowMs,
        ),
        CompanyStamp(
            id = "stamp_approved_verified",
            title = "APPROVED & VERIFIED",
            subtitle = "SIGNED ELECTRONICALLY",
            style = OfficialStampStyle.APPROVED_VERIFIED,
            inkColorHex = InkColorPreset.VERDIGRIS.argbHex,
            createdAtMs = nowMs,
        ),
        CompanyStamp(
            id = "stamp_confidential",
            title = "CONFIDENTIAL",
            subtitle = "AUTHORIZED RECIPIENT ONLY",
            style = OfficialStampStyle.CONFIDENTIAL,
            inkColorHex = InkColorPreset.CRIMSON_SEAL.argbHex,
            createdAtMs = nowMs,
        ),
    )

    fun starterSignature(nowMs: Long): SavedSignature = SavedSignature(
        id = "sig_starter_elena",
        label = "Elena Vance (Sample)",
        isInitials = false,
        inkColorHex = InkColorPreset.PRUSSIAN_BLUE.argbHex,
        strokeWidthDp = 2.8f,
        strokes =
        listOf(
            capitalEStroke(),
            cursiveNameSweepStroke(),
            flourishUnderlineStroke(),
        ),
        createdAtMs = nowMs,
    )

    private fun capitalEStroke(): SignatureStroke = SignatureStroke(
        points =
        listOf(
            StrokePoint(0.22f, 0.24f, 0.45f),
            StrokePoint(0.15f, 0.22f, 0.62f),
            StrokePoint(0.10f, 0.30f, 0.72f),
            StrokePoint(0.12f, 0.44f, 0.68f),
            StrokePoint(0.20f, 0.47f, 0.56f),
            StrokePoint(0.11f, 0.50f, 0.66f),
            StrokePoint(0.08f, 0.66f, 0.76f),
            StrokePoint(0.14f, 0.74f, 0.70f),
            StrokePoint(0.25f, 0.70f, 0.54f),
        ),
    )

    private fun cursiveNameSweepStroke(): SignatureStroke = SignatureStroke(
        points =
        listOf(
            StrokePoint(0.26f, 0.64f, 0.48f),
            StrokePoint(0.32f, 0.40f, 0.64f),
            StrokePoint(0.35f, 0.66f, 0.70f),
            StrokePoint(0.41f, 0.54f, 0.62f),
            StrokePoint(0.45f, 0.66f, 0.68f),
            StrokePoint(0.51f, 0.34f, 0.58f),
            StrokePoint(0.55f, 0.68f, 0.76f),
            StrokePoint(0.62f, 0.42f, 0.64f),
            StrokePoint(0.69f, 0.58f, 0.62f),
            StrokePoint(0.75f, 0.52f, 0.58f),
            StrokePoint(0.81f, 0.60f, 0.60f),
            StrokePoint(0.89f, 0.50f, 0.46f),
        ),
    )

    private fun flourishUnderlineStroke(): SignatureStroke = SignatureStroke(
        points =
        listOf(
            StrokePoint(0.16f, 0.84f, 0.44f),
            StrokePoint(0.36f, 0.80f, 0.68f),
            StrokePoint(0.58f, 0.78f, 0.66f),
            StrokePoint(0.78f, 0.79f, 0.54f),
            StrokePoint(0.91f, 0.82f, 0.40f),
        ),
    )
}
