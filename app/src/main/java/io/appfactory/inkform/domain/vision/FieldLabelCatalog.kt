package io.appfactory.inkform.domain.vision

import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.ProfileFieldKey

object FieldLabelCatalog {
    data class LabelRule(
        val key: ProfileFieldKey,
        val keywords: List<String>,
        val priority: Int = 10,
    )

    val rules: List<LabelRule> =
        listOf(
            LabelRule(
                key = ProfileFieldKey.CITY_STATE_ZIP,
                keywords =
                listOf(
                    "city state zip",
                    "city state zip code",
                    "city state postal",
                    "city st zip",
                    "city state",
                    "town state zip",
                    "city province postal",
                ),
                priority = 20,
            ),
            LabelRule(
                key = ProfileFieldKey.DATE_OF_BIRTH,
                keywords =
                listOf(
                    "date of birth",
                    "birth date",
                    "birthdate",
                    "birthday",
                    "dob",
                    "d o b",
                    "born on",
                    "year of birth",
                ),
                priority = 18,
            ),
            LabelRule(
                key = ProfileFieldKey.FIRST_NAME,
                keywords =
                listOf(
                    "first name",
                    "given name",
                    "forename",
                    "fname",
                    "f name",
                    "first",
                ),
                priority = 16,
            ),
            LabelRule(
                key = ProfileFieldKey.LAST_NAME,
                keywords =
                listOf(
                    "last name",
                    "surname",
                    "family name",
                    "maiden name",
                    "lname",
                    "l name",
                    "last",
                ),
                priority = 16,
            ),
            LabelRule(
                key = ProfileFieldKey.SIGNATURE,
                keywords =
                listOf(
                    "authorized signature",
                    "applicant signature",
                    "tenant signature",
                    "guardian signature",
                    "signature of applicant",
                    "sign here",
                    "signature",
                    "signed by",
                    "esignature",
                    "e signature",
                ),
                priority = 16,
            ),
            LabelRule(
                key = ProfileFieldKey.INITIALS,
                keywords =
                listOf(
                    "initials",
                    "initial here",
                    "applicant initials",
                    "tenant initials",
                    "your initials",
                    "initial",
                ),
                priority = 15,
            ),
            LabelRule(
                key = ProfileFieldKey.TODAY_DATE,
                keywords =
                listOf(
                    "todays date",
                    "today date",
                    "date signed",
                    "signing date",
                    "signature date",
                    "current date",
                    "effective date",
                    "date of signing",
                    "dated",
                    "date",
                ),
                priority = 13,
            ),
            LabelRule(
                key = ProfileFieldKey.CHECK_YES,
                keywords =
                listOf(
                    "agree yes",
                    "yes checkbox",
                    "confirm yes",
                    "accept yes",
                    "yes",
                ),
                priority = 15,
            ),
            LabelRule(
                key = ProfileFieldKey.CHECK_NO,
                keywords =
                listOf(
                    "disagree no",
                    "no checkbox",
                    "decline no",
                    "check no",
                    "no",
                ),
                priority = 6,
            ),
            LabelRule(
                key = ProfileFieldKey.AGREE_CHECK,
                keywords =
                listOf(
                    "medical consent agreement",
                    "certification agreement",
                    "consent agreement",
                    "terms and conditions",
                    "agree to terms",
                    "i agree",
                    "i accept",
                    "acknowledgment",
                    "certification",
                    "consent",
                    "agree",
                ),
                priority = 12,
            ),
            LabelRule(
                key = ProfileFieldKey.COMPANY,
                keywords =
                listOf(
                    "business company name",
                    "company employer",
                    "company name",
                    "business name",
                    "employer name",
                    "organization name",
                    "firm name",
                    "company",
                    "employer",
                    "organization",
                    "business",
                ),
                priority = 14,
            ),
            LabelRule(
                key = ProfileFieldKey.JOB_TITLE,
                keywords =
                listOf(
                    "job title role",
                    "job title",
                    "position title",
                    "occupation",
                    "profession",
                    "role",
                    "title",
                    "position",
                ),
                priority = 13,
            ),
            LabelRule(
                key = ProfileFieldKey.TAX_OR_ID_REF,
                keywords =
                listOf(
                    "tax id ein ref",
                    "tax identification number",
                    "social security number",
                    "drivers license",
                    "driver license",
                    "passport number",
                    "national id",
                    "license number",
                    "reference number",
                    "account number",
                    "member id",
                    "tax id",
                    "id ref",
                    "ssn",
                    "ein",
                    "tin",
                    "itin",
                    "fein",
                ),
                priority = 15,
            ),
            LabelRule(
                key = ProfileFieldKey.EMAIL,
                keywords =
                listOf(
                    "email address",
                    "e mail address",
                    "electronic mail",
                    "work email",
                    "personal email",
                    "contact email",
                    "email id",
                    "email",
                    "e mail",
                ),
                priority = 15,
            ),
            LabelRule(
                key = ProfileFieldKey.PHONE,
                keywords =
                listOf(
                    "phone number",
                    "telephone number",
                    "mobile number",
                    "cell number",
                    "contact number",
                    "emergency phone",
                    "daytime phone",
                    "home phone",
                    "work phone",
                    "telephone",
                    "phone",
                    "mobile",
                    "cell",
                    "tel",
                ),
                priority = 14,
            ),
            LabelRule(
                key = ProfileFieldKey.STREET_ADDRESS,
                keywords =
                listOf(
                    "current street address",
                    "home street address",
                    "street address",
                    "mailing address",
                    "physical address",
                    "residential address",
                    "billing address",
                    "home address",
                    "address line 1",
                    "address",
                    "street",
                    "apartment",
                    "apt",
                    "suite",
                    "unit",
                ),
                priority = 13,
            ),
            LabelRule(
                key = ProfileFieldKey.POSTAL_CODE,
                keywords =
                listOf(
                    "postal code",
                    "zip code",
                    "zipcode",
                    "zip postal",
                    "postcode",
                    "pin code",
                    "postal",
                    "zip",
                ),
                priority = 12,
            ),
            LabelRule(
                key = ProfileFieldKey.STATE_REGION,
                keywords =
                listOf(
                    "state province",
                    "state region",
                    "province",
                    "territory",
                    "county",
                    "region",
                    "state",
                ),
                priority = 11,
            ),
            LabelRule(
                key = ProfileFieldKey.CITY,
                keywords =
                listOf(
                    "city town",
                    "municipality",
                    "locality",
                    "city",
                    "town",
                ),
                priority = 11,
            ),
            LabelRule(
                key = ProfileFieldKey.COUNTRY,
                keywords =
                listOf(
                    "country of residence",
                    "country region",
                    "country",
                    "nation",
                ),
                priority = 11,
            ),
            LabelRule(
                key = ProfileFieldKey.FULL_NAME,
                keywords =
                listOf(
                    "participant full name",
                    "parent guardian name",
                    "full legal name",
                    "legal name",
                    "full name",
                    "printed name",
                    "print name",
                    "tenant name",
                    "applicant name",
                    "resident name",
                    "guardian name",
                    "participant name",
                    "student name",
                    "patient name",
                    "employee name",
                    "customer name",
                    "client name",
                    "signer name",
                    "your name",
                    "applicant",
                    "guardian",
                    "tenant",
                    "name",
                ),
                priority = 10,
            ),
        )

    fun matchLabel(rawLabel: String): Pair<ProfileFieldKey, Float>? {
        val normalized = normalizeLabel(rawLabel)
        if (normalized.isEmpty() || normalized.none { it.isLetter() }) {
            return null
        }
        var bestKey: ProfileFieldKey? = null
        var bestScore = 0f
        for (rule in rules) {
            val score = scoreRule(normalized, rule)
            if (score > bestScore) {
                bestScore = score
                bestKey = rule.key
            }
        }
        return bestKey?.takeIf { bestScore >= 0.60f }?.let { key ->
            key to bestScore.coerceIn(0.60f, 0.98f)
        }
    }

    private val valueResolvers: Map<ProfileFieldKey, (IdentityProfile, String) -> String> =
        mapOf(
            ProfileFieldKey.FULL_NAME to { p, _ -> p.fullName },
            ProfileFieldKey.FIRST_NAME to { p, _ -> extractNameParts(p.fullName).firstOrNull().orEmpty() },
            ProfileFieldKey.LAST_NAME to { p, _ ->
                val parts = extractNameParts(p.fullName)
                if (parts.size > 1) parts.drop(1).joinToString(" ") else ""
            },
            ProfileFieldKey.EMAIL to { p, _ -> p.email },
            ProfileFieldKey.PHONE to { p, _ -> p.phone },
            ProfileFieldKey.DATE_OF_BIRTH to { p, _ -> p.dateOfBirth },
            ProfileFieldKey.STREET_ADDRESS to { p, _ -> p.streetAddress },
            ProfileFieldKey.CITY to { p, _ -> p.city },
            ProfileFieldKey.STATE_REGION to { p, _ -> p.stateRegion },
            ProfileFieldKey.POSTAL_CODE to { p, _ -> p.postalCode },
            ProfileFieldKey.CITY_STATE_ZIP to { p, _ -> formatCityStateZip(p) },
            ProfileFieldKey.COUNTRY to { p, _ -> p.country },
            ProfileFieldKey.COMPANY to { p, _ -> p.company },
            ProfileFieldKey.JOB_TITLE to { p, _ -> p.jobTitle },
            ProfileFieldKey.TAX_OR_ID_REF to { p, _ -> p.taxOrIdRef },
            ProfileFieldKey.TODAY_DATE to { _, today -> today },
            ProfileFieldKey.SIGNATURE to { p, _ -> p.fullName },
            ProfileFieldKey.INITIALS to { p, _ ->
                extractNameParts(p.fullName).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
            },
            ProfileFieldKey.CHECK_YES to { _, _ -> "✓" },
            ProfileFieldKey.AGREE_CHECK to { _, _ -> "✓" },
            ProfileFieldKey.CHECK_NO to { _, _ -> "" },
        )

    fun resolveProfileValue(
        key: ProfileFieldKey,
        profile: IdentityProfile,
        todayDateFormatted: String,
    ): String = valueResolvers[key]?.invoke(profile, todayDateFormatted).orEmpty()

    private fun extractNameParts(fullName: String): List<String> {
        val parts = fullName.trim().split(WHITESPACE_REGEX)
        return parts.filter { it.isNotEmpty() }
    }

    private fun formatCityStateZip(profile: IdentityProfile): String {
        val hasAny =
            profile.city.isNotBlank() ||
                profile.stateRegion.isNotBlank() ||
                profile.postalCode.isNotBlank()
        return if (hasAny) {
            "${profile.city}, ${profile.stateRegion} ${profile.postalCode}".trim()
        } else {
            ""
        }
    }

    private fun scoreRule(
        normalizedLabel: String,
        rule: LabelRule,
    ): Float {
        val paddedLabel = " $normalizedLabel "
        var topKeywordScore = 0f

        for (keyword in rule.keywords) {
            val candidateScore = scoreKeyword(normalizedLabel, paddedLabel, keyword, rule.priority)
            if (candidateScore > topKeywordScore) {
                topKeywordScore = candidateScore
            }
        }
        return topKeywordScore
    }

    private fun scoreKeyword(
        normalizedLabel: String,
        paddedLabel: String,
        keyword: String,
        priority: Int,
    ): Float {
        val priorityBoost = (priority - 10).coerceIn(-5, 10) * 0.004f
        val paddedKeyword = " $keyword "
        return when {
            normalizedLabel == keyword -> (0.94f + priorityBoost).coerceIn(0.60f, 0.98f)
            paddedLabel.contains(paddedKeyword) -> {
                val coverage = keyword.length.toFloat() / normalizedLabel.length.toFloat()
                val wordCountBonus = keyword.count { it == ' ' } * 0.03f
                (0.76f + coverage * 0.14f + wordCountBonus + priorityBoost).coerceIn(0.60f, 0.96f)
            }
            keyword.length >= 4 && normalizedLabel.contains(keyword) -> {
                val coverage = keyword.length.toFloat() / normalizedLabel.length.toFloat()
                (0.63f + coverage * 0.14f + priorityBoost).coerceIn(0.60f, 0.88f)
            }
            else -> 0f
        }
    }

    private fun normalizeLabel(rawLabel: String): String {
        val stripped =
            rawLabel
                .lowercase()
                .replace(".", "")
                .replace("'", "")
                .replace("’", "")
        val spaced =
            buildString(stripped.length) {
                for (ch in stripped) {
                    append(if (ch.isLetterOrDigit()) ch else ' ')
                }
            }
        return spaced.trim().replace(WHITESPACE_REGEX, " ")
    }

    private val WHITESPACE_REGEX = Regex("\\s+")
}
