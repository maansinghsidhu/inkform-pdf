package io.appfactory.inkform.domain.demo

import io.appfactory.inkform.domain.model.ProfileFieldKey

internal object DemoFormTemplates {
    fun leaseAddendum(): DemoFormTemplate = DemoFormTemplate(
        id = "lease_addendum",
        title = "Residential Lease Renewal & Addendum",
        category = "Housing",
        description = "Two-page tenancy renewal with resident details, disclosures, and dual signatures.",
        pages = listOf(DemoFormPage(0, LeaseDemoParts.pageZero()), DemoFormPage(1, LeaseDemoParts.pageOne())),
    )

    fun medicalConsent(): DemoFormTemplate = DemoFormTemplate(
        id = "medical_consent",
        title = "Youth Sports & Medical Release",
        category = "Medical & Youth",
        description = "Single-page emergency contact, guardian consent, and medical authorization release.",
        pages = listOf(DemoFormPage(0, MedicalDemoParts.pageZero())),
    )

    fun contractorW9(): DemoFormTemplate = DemoFormTemplate(
        id = "contractor_w9",
        title = "Contractor W-9 & Direct Deposit",
        category = "Tax & Finance",
        description = "Two-page independent contractor tax identification and certification packet.",
        pages = listOf(DemoFormPage(0, W9DemoParts.pageZero()), DemoFormPage(1, W9DemoParts.pageOne())),
    )
}

private object LeaseDemoParts {
    fun pageZero(): List<DemoFormElement> = top() + bottom()

    private fun top(): List<DemoFormElement> = listOf(
        DemoFormElement(
            DemoElementKind.HEADER,
            "RESIDENTIAL LEASE RENEWAL & ADDENDUM",
            0.08f,
            0.120f,
            0.92f,
            0.165f,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Tenant Name",
            0.08f,
            0.200f,
            0.92f,
            0.245f,
            ProfileFieldKey.FULL_NAME,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Email Address",
            0.08f,
            0.280f,
            0.48f,
            0.325f,
            ProfileFieldKey.EMAIL,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Phone Number",
            0.52f,
            0.280f,
            0.92f,
            0.325f,
            ProfileFieldKey.PHONE,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Current Street Address",
            0.08f,
            0.360f,
            0.92f,
            0.405f,
            ProfileFieldKey.STREET_ADDRESS,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "City / State / ZIP",
            0.08f,
            0.440f,
            0.58f,
            0.485f,
            ProfileFieldKey.CITY_STATE_ZIP,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Date of Birth",
            0.62f,
            0.440f,
            0.92f,
            0.485f,
            ProfileFieldKey.DATE_OF_BIRTH,
        ),
    )

    private fun bottom(): List<DemoFormElement> = listOf(
        DemoFormElement(
            DemoElementKind.PARAGRAPH,
            "Resident confirms household information is current and agrees to renewal terms.",
            0.08f,
            0.520f,
            0.92f,
            0.570f,
        ),
        DemoFormElement(
            DemoElementKind.CHECKBOX,
            "Agree Yes",
            0.08f,
            0.605f,
            0.46f,
            0.648f,
            ProfileFieldKey.CHECK_YES,
        ),
        DemoFormElement(
            DemoElementKind.CHECKBOX,
            "No",
            0.50f,
            0.605f,
            0.85f,
            0.648f,
            ProfileFieldKey.CHECK_NO,
        ),
        DemoFormElement(
            DemoElementKind.SIGNATURE_LINE,
            "Signature",
            0.08f,
            0.690f,
            0.58f,
            0.745f,
            ProfileFieldKey.SIGNATURE,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Date Signed",
            0.62f,
            0.690f,
            0.92f,
            0.745f,
            ProfileFieldKey.TODAY_DATE,
        ),
    )

    fun pageOne(): List<DemoFormElement> = listOf(
        DemoFormElement(
            DemoElementKind.SUBHEADER,
            "PAGE 2 — PET, PARKING & EMPLOYMENT DISCLOSURE",
            0.08f,
            0.120f,
            0.92f,
            0.160f,
        ),
        DemoFormElement(
            DemoElementKind.PARAGRAPH,
            "Disclose approved pets, assigned parking stalls, and current employer below.",
            0.08f,
            0.200f,
            0.92f,
            0.250f,
        ),
        DemoFormElement(DemoElementKind.BOX_FIELD, "Pet / Parking Disclosure", 0.08f, 0.285f, 0.92f, 0.340f),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Company / Employer",
            0.08f,
            0.370f,
            0.92f,
            0.418f,
            ProfileFieldKey.COMPANY,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Initials",
            0.08f,
            0.455f,
            0.38f,
            0.502f,
            ProfileFieldKey.INITIALS,
        ),
        DemoFormElement(
            DemoElementKind.SIGNATURE_LINE,
            "Signature",
            0.08f,
            0.540f,
            0.58f,
            0.595f,
            ProfileFieldKey.SIGNATURE,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Date",
            0.62f,
            0.540f,
            0.92f,
            0.595f,
            ProfileFieldKey.TODAY_DATE,
        ),
    )
}

private object MedicalDemoParts {
    fun pageZero(): List<DemoFormElement> = top() + bottom()

    private fun top(): List<DemoFormElement> = listOf(
        DemoFormElement(DemoElementKind.HEADER, "YOUTH SPORTS & MEDICAL RELEASE", 0.08f, 0.120f, 0.92f, 0.160f),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Participant Full Name",
            0.08f,
            0.200f,
            0.58f,
            0.245f,
            ProfileFieldKey.FULL_NAME,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Date of Birth",
            0.62f,
            0.200f,
            0.92f,
            0.245f,
            ProfileFieldKey.DATE_OF_BIRTH,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Parent / Guardian Name",
            0.08f,
            0.280f,
            0.92f,
            0.325f,
            ProfileFieldKey.FULL_NAME,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Home Street Address",
            0.08f,
            0.360f,
            0.92f,
            0.405f,
            ProfileFieldKey.STREET_ADDRESS,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "City / State / ZIP",
            0.08f,
            0.440f,
            0.92f,
            0.485f,
            ProfileFieldKey.CITY_STATE_ZIP,
        ),
    )

    private fun bottom(): List<DemoFormElement> = listOf(
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Emergency Phone",
            0.08f,
            0.520f,
            0.46f,
            0.565f,
            ProfileFieldKey.PHONE,
        ),
        DemoFormElement(DemoElementKind.TEXT_LINE, "Email", 0.50f, 0.520f, 0.92f, 0.565f, ProfileFieldKey.EMAIL),
        DemoFormElement(
            DemoElementKind.PARAGRAPH,
            "I authorize emergency medical care if a parent or guardian cannot be reached.",
            0.08f,
            0.600f,
            0.92f,
            0.650f,
        ),
        DemoFormElement(
            DemoElementKind.CHECKBOX,
            "Medical Consent Agreement",
            0.08f,
            0.680f,
            0.92f,
            0.725f,
            ProfileFieldKey.AGREE_CHECK,
        ),
        DemoFormElement(
            DemoElementKind.SIGNATURE_LINE,
            "Signature",
            0.08f,
            0.765f,
            0.60f,
            0.820f,
            ProfileFieldKey.SIGNATURE,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Today's Date",
            0.64f,
            0.765f,
            0.92f,
            0.820f,
            ProfileFieldKey.TODAY_DATE,
        ),
    )
}

private object W9DemoParts {
    fun pageZero(): List<DemoFormElement> = listOf(
        DemoFormElement(DemoElementKind.HEADER, "CONTRACTOR W-9 & DIRECT DEPOSIT", 0.08f, 0.120f, 0.92f, 0.160f),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Business / Company Name",
            0.08f,
            0.200f,
            0.92f,
            0.245f,
            ProfileFieldKey.COMPANY,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Full Legal Name",
            0.08f,
            0.280f,
            0.56f,
            0.325f,
            ProfileFieldKey.FULL_NAME,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Job Title / Role",
            0.60f,
            0.280f,
            0.92f,
            0.325f,
            ProfileFieldKey.JOB_TITLE,
        ),
        DemoFormElement(
            DemoElementKind.BOX_FIELD,
            "Tax ID / EIN / Ref",
            0.08f,
            0.360f,
            0.92f,
            0.405f,
            ProfileFieldKey.TAX_OR_ID_REF,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Mailing Address",
            0.08f,
            0.440f,
            0.92f,
            0.485f,
            ProfileFieldKey.STREET_ADDRESS,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "City / State / ZIP",
            0.08f,
            0.520f,
            0.92f,
            0.565f,
            ProfileFieldKey.CITY_STATE_ZIP,
        ),
        DemoFormElement(DemoElementKind.TEXT_LINE, "Email", 0.08f, 0.600f, 0.92f, 0.645f, ProfileFieldKey.EMAIL),
    )

    fun pageOne(): List<DemoFormElement> = listOf(
        DemoFormElement(
            DemoElementKind.SUBHEADER,
            "PART II — TAXPAYER CERTIFICATION",
            0.08f,
            0.120f,
            0.92f,
            0.160f,
        ),
        DemoFormElement(
            DemoElementKind.PARAGRAPH,
            "Under penalty of perjury, I certify the taxpayer identification number is correct.",
            0.08f,
            0.200f,
            0.92f,
            0.255f,
        ),
        DemoFormElement(
            DemoElementKind.CHECKBOX,
            "Certification Agreement",
            0.08f,
            0.285f,
            0.92f,
            0.330f,
            ProfileFieldKey.AGREE_CHECK,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Initials",
            0.08f,
            0.370f,
            0.38f,
            0.418f,
            ProfileFieldKey.INITIALS,
        ),
        DemoFormElement(
            DemoElementKind.TEXT_LINE,
            "Date Signed",
            0.60f,
            0.370f,
            0.92f,
            0.418f,
            ProfileFieldKey.TODAY_DATE,
        ),
        DemoFormElement(
            DemoElementKind.SIGNATURE_LINE,
            "Authorized Signature",
            0.08f,
            0.455f,
            0.72f,
            0.515f,
            ProfileFieldKey.SIGNATURE,
        ),
    )
}
