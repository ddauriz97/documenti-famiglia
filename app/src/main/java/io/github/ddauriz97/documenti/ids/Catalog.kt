package io.github.ddauriz97.documenti.ids

import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.DocType
import java.text.Collator
import java.util.Locale

/** Un tipo di numero personale (codice fiscale, personnummer, SSN, Aadhaar…). */
data class IdNumberType(
    val code: String,
    val country: String,
    /** Nome ufficiale, nella lingua del Paese (è un nome proprio: non si traduce). */
    val name: String,
    val placeholder: String = "",
)

/** Un campo aggiuntivo suggerito per un documento (es. CAN della carta d'identità tedesca). */
data class FieldPreset(val key: String, val labelRes: Int)

object Countries {
    /** UE + SEE + Svizzera: tra questi Paesi basta la carta d'identità. */
    val FREE_MOVEMENT = setOf(
        "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT", "LV",
        "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE", "IS", "LI", "NO", "CH",
    )

    val EU = FREE_MOVEMENT - setOf("IS", "LI", "NO", "CH")

    fun flag(code: String): String {
        if (code.length != 2) return "🏳️"
        val first = Character.codePointAt(code.uppercase(), 0) - 'A'.code + 0x1F1E6
        val second = Character.codePointAt(code.uppercase(), 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun name(code: String, locale: Locale = Locale.getDefault()): String =
        Locale("", code).getDisplayCountry(locale).ifBlank { code }

    fun label(code: String): String = "${flag(code)} ${name(code)}"

    /** Tutti i Paesi, con quello di casa per primo e gli altri in ordine alfabetico. */
    fun all(home: String): List<String> {
        val collator = Collator.getInstance()
        val codes = Locale.getISOCountries().toList().sortedWith { a, b -> collator.compare(name(a), name(b)) }
        return listOf(home) + codes.filter { it != home }
    }

    /** Paese predefinito: quello del telefono, o l'Italia se non è indicato. */
    fun deviceDefault(): String = Locale.getDefault().country.takeIf { it.length == 2 } ?: "IT"
}

object IdCatalog {
    val types: List<IdNumberType> = listOf(
        IdNumberType("IT_CF", "IT", "Codice fiscale", "RSSMRA85T10A562S"),
        IdNumberType("AT_SVNR", "AT", "Sozialversicherungsnummer", "1237 010180"),
        IdNumberType("BE_NN", "BE", "Rijksregisternummer / Numéro national", "85.07.30-033.28"),
        IdNumberType("BG_EGN", "BG", "ЕГН (EGN)", "7523169263"),
        IdNumberType("HR_OIB", "HR", "OIB", "33392005961"),
        IdNumberType("CY_ID", "CY", "Αριθμός Ταυτότητας"),
        IdNumberType("CZ_RC", "CZ", "Rodné číslo", "710319/2745"),
        IdNumberType("DK_CPR", "DK", "CPR-nummer", "211062-5629"),
        IdNumberType("EE_IK", "EE", "Isikukood", "36805280109"),
        IdNumberType("FI_HETU", "FI", "Henkilötunnus (HETU)", "131052-308T"),
        IdNumberType("FR_NIR", "FR", "Numéro de sécurité sociale (NIR)", "1 85 05 78 006 084 91"),
        IdNumberType("DE_IDNR", "DE", "Steuer-ID (Steuerliche Identifikationsnummer)", "36 574 261 809"),
        IdNumberType("DE_SVNR", "DE", "Sozialversicherungsnummer", "65 170839 J 003"),
        IdNumberType("DE_KVNR", "DE", "Krankenversichertennummer", "A123456780"),
        IdNumberType("GR_AMKA", "GR", "ΑΜΚΑ (AMKA)", "01013099997"),
        IdNumberType("GR_AFM", "GR", "ΑΦΜ (AFM)", "094259216"),
        IdNumberType("HU_TAJ", "HU", "TAJ szám", "123 456 788"),
        IdNumberType("IE_PPS", "IE", "PPS Number", "1234567TW"),
        IdNumberType("LV_PK", "LV", "Personas kods", "161175-19997"),
        IdNumberType("LT_AK", "LT", "Asmens kodas", "33309240064"),
        IdNumberType("LU_MATRICULE", "LU", "Numéro d'identification (matricule)", "1983081246783"),
        IdNumberType("MT_ID", "MT", "ID Card Number", "1234567M"),
        IdNumberType("NL_BSN", "NL", "BSN (Burgerservicenummer)", "1112.22.333"),
        IdNumberType("PL_PESEL", "PL", "PESEL", "44051401359"),
        IdNumberType("PT_NIF", "PT", "NIF (Número de Identificação Fiscal)", "123456789"),
        IdNumberType("PT_NISS", "PT", "NISS (Segurança Social)", "12345678901"),
        IdNumberType("PT_SNS", "PT", "Número de Utente (SNS)", "123456789"),
        IdNumberType("RO_CNP", "RO", "CNP (Cod numeric personal)", "1630615123457"),
        IdNumberType("SK_RC", "SK", "Rodné číslo", "710319/2745"),
        IdNumberType("SI_EMSO", "SI", "EMŠO", "0101006500006"),
        IdNumberType("ES_DNI", "ES", "DNI / NIE", "54362315K"),
        IdNumberType("ES_NSS", "ES", "Número de la Seguridad Social", "28 12345678 40"),
        IdNumberType("SE_PNR", "SE", "Personnummer", "811218-9876"),
        IdNumberType("NO_FNR", "NO", "Fødselsnummer", "151086 95088"),
        IdNumberType("IS_KT", "IS", "Kennitala", "450401-3150"),
        IdNumberType("CH_AHV", "CH", "AHV-Nummer / Numéro AVS", "756.9217.0769.85"),
        IdNumberType("GB_NINO", "GB", "National Insurance number", "AB 12 34 56 C"),
        IdNumberType("GB_NHS", "GB", "NHS number", "943 476 5919"),
        IdNumberType("TR_TCKN", "TR", "T.C. Kimlik No", "17291716060"),
        IdNumberType("US_SSN", "US", "Social Security number (SSN)", "536-90-4399"),
        IdNumberType("US_ITIN", "US", "ITIN", "912-90-3456"),
        IdNumberType("CA_SIN", "CA", "Social Insurance Number (SIN)", "046 454 286"),
        IdNumberType("MX_CURP", "MX", "CURP", "BOXW310820HNERXN09"),
        IdNumberType("BR_CPF", "BR", "CPF", "390.533.447-05"),
        IdNumberType("AR_DNI", "AR", "DNI", "20.123.456"),
        IdNumberType("CL_RUT", "CL", "RUN / RUT", "12.345.678-5"),
        IdNumberType("CO_CC", "CO", "Cédula de ciudadanía", "1.020.304.050"),
        IdNumberType("IN_AADHAAR", "IN", "Aadhaar", "2341 2341 2346"),
        IdNumberType("IN_PAN", "IN", "PAN", "ABCPE1234F"),
        IdNumberType("IN_EPIC", "IN", "Voter ID (EPIC)", "ABC1234567"),
        IdNumberType("CN_RIC", "CN", "居民身份证号码 (Resident ID number)", "11010519491231002X"),
        IdNumberType("JP_MYNUMBER", "JP", "マイナンバー (My Number)", "1234 5678 9018"),
        IdNumberType("KR_RRN", "KR", "주민등록번호 (RRN)", "971013-9019902"),
        IdNumberType("AU_TFN", "AU", "Tax File Number (TFN)", "123 456 782"),
        IdNumberType("AU_MEDICARE", "AU", "Medicare number", "2123 45670 1"),
        IdNumberType("ZA_ID", "ZA", "ID number", "7503305044089"),
        IdNumberType("ID_NIK", "ID", "NIK (Nomor Induk Kependudukan)"),
        IdNumberType("PK_CNIC", "PK", "CNIC", "12345-1234567-1"),
        IdNumberType("SG_NRIC", "SG", "NRIC / FIN", "S1234567D"),
        IdNumberType("NG_NIN", "NG", "NIN (National Identification Number)"),
        IdNumberType("VN_CCCD", "VN", "Số định danh cá nhân"),
        IdNumberType("PH_PSN", "PH", "PhilSys Number (PSN)"),
    )

    /** Numero libero, con un nome scelto dall'utente. */
    const val CUSTOM = "CUSTOM"

    fun byCode(code: String): IdNumberType? = types.firstOrNull { it.code == code }

    /** Tipi ordinati: prima quelli del Paese di casa, poi gli altri per nome del Paese. */
    fun sortedFor(home: String): List<IdNumberType> {
        val collator = Collator.getInstance()
        return types.sortedWith { a, b ->
            when {
                a.country == home && b.country != home -> -1
                b.country == home && a.country != home -> 1
                else -> collator.compare(Countries.name(a.country), Countries.name(b.country))
                    .takeIf { it != 0 } ?: a.name.compareTo(b.name)
            }
        }
    }

    /** Esito del controllo: uno dei valori di [IdValidators]. */
    fun check(code: String, value: String): Int =
        if (code == "IT_CF") {
            if (value.isBlank()) IdValidators.UNCHECKED
            else if (io.github.ddauriz97.documenti.fiscal.FiscalCode.isValid(value)) IdValidators.VALID
            else IdValidators.BAD_FORMAT
        } else {
            IdValidators.check(code, value)
        }
}

/** Nomi nazionali dei documenti, nella lingua del Paese che li rilascia. */
object NationalNames {
    private val names: Map<DocType, Map<String, String>> = mapOf(
        DocType.CARTA_IDENTITA to mapOf(
            "AT" to "Personalausweis", "BE" to "eID / Identiteitskaart / Carte d'identité", "BG" to "Лична карта",
            "HR" to "Osobna iskaznica", "CY" to "Δελτίο Ταυτότητας", "CZ" to "Občanský průkaz",
            "DK" to "Nationalt identitetskort", "EE" to "ID-kaart", "FI" to "Henkilökortti",
            "FR" to "Carte nationale d'identité", "DE" to "Personalausweis", "GR" to "Δελτίο Ταυτότητας",
            "HU" to "Személyazonosító igazolvány", "IE" to "Passport Card", "IT" to "Carta d'identità elettronica (CIE)",
            "LV" to "Personas apliecība (eID)", "LT" to "Asmens tapatybės kortelė", "LU" to "Carte d'identité",
            "MT" to "Karta tal-Identità", "NL" to "Identiteitskaart", "PL" to "Dowód osobisty",
            "PT" to "Cartão de Cidadão", "RO" to "Carte de identitate", "SK" to "Občiansky preukaz",
            "SI" to "Osebna izkaznica", "ES" to "DNI (Documento Nacional de Identidad)", "SE" to "Nationellt id-kort",
            "NO" to "Nasjonalt ID-kort", "IS" to "Nafnskírteini", "CH" to "Identitätskarte / Carte d'identité",
            "US" to "State ID card", "CA" to "Provincial photo ID card", "MX" to "Credencial para votar (INE)",
            "BR" to "Carteira de Identidade (RG / CIN)", "AR" to "DNI", "CL" to "Cédula de identidad",
            "CO" to "Cédula de ciudadanía", "IN" to "Aadhaar card", "CN" to "居民身份证 (Resident Identity Card)",
            "JP" to "マイナンバーカード (My Number Card)", "KR" to "주민등록증", "ZA" to "Smart ID card",
            "TR" to "Kimlik Kartı", "ID" to "KTP-el", "PK" to "CNIC", "SG" to "NRIC", "PH" to "PhilID",
            "NG" to "National ID card", "VN" to "Căn cước", "UA" to "ID-картка", "RU" to "Паспорт гражданина РФ",
            "EG" to "بطاقة الرقم القومي", "MA" to "Carte nationale (CNIE)",
        ),
        DocType.PATENTE to mapOf(
            "IT" to "Patente di guida", "DE" to "Führerschein", "AT" to "Führerschein", "CH" to "Führerausweis / Permis de conduire",
            "FR" to "Permis de conduire", "BE" to "Rijbewijs / Permis de conduire", "ES" to "Permiso de conducir",
            "PT" to "Carta de condução", "NL" to "Rijbewijs", "PL" to "Prawo jazdy", "SE" to "Körkort",
            "NO" to "Førerkort", "DK" to "Kørekort", "FI" to "Ajokortti", "GR" to "Δίπλωμα οδήγησης",
            "RO" to "Permis de conducere", "CZ" to "Řidičský průkaz", "GB" to "Driving licence", "IE" to "Driving licence",
            "US" to "Driver's license", "CA" to "Driver's licence", "MX" to "Licencia de conducir",
            "BR" to "CNH (Carteira Nacional de Habilitação)", "IN" to "Driving Licence", "CN" to "驾驶证",
            "JP" to "運転免許証", "AU" to "Driver licence",
        ),
        DocType.TESSERA_SANITARIA to mapOf(
            "IT" to "Tessera sanitaria (TEAM)", "FR" to "Carte Vitale", "DE" to "Elektronische Gesundheitskarte (eGK)",
            "AT" to "e-card", "ES" to "Tarjeta sanitaria", "PT" to "Cartão de Utente", "NL" to "Zorgpas",
            "BE" to "Carte ISI+ / eID", "CH" to "Versichertenkarte", "PL" to "Karta EKUZ", "GB" to "NHS / GHIC",
            "IE" to "Medical Card / EHIC", "US" to "Health insurance card", "CA" to "Provincial health card",
            "AU" to "Medicare card", "IN" to "ABHA card", "BR" to "Cartão SUS",
        ),
        DocType.PERMESSO_SOGGIORNO to mapOf(
            "IT" to "Permesso di soggiorno", "DE" to "Aufenthaltstitel", "AT" to "Aufenthaltstitel",
            "FR" to "Titre de séjour", "ES" to "TIE (Tarjeta de Identidad de Extranjero)", "PT" to "Título de residência",
            "NL" to "Verblijfsdocument", "BE" to "Verblijfskaart / Carte de séjour", "SE" to "Uppehållstillståndskort",
            "GB" to "BRP / eVisa", "US" to "Green Card (Permanent Resident Card)", "CA" to "PR card",
            "AU" to "Visa grant notice", "CH" to "Ausländerausweis / Permis de séjour",
        ),
        DocType.TESSERA_FISCALE to mapOf(
            "IT" to "Tesserino del codice fiscale", "US" to "Social Security card", "IN" to "PAN card",
            "CA" to "SIN confirmation letter", "BR" to "Comprovante do CPF", "GB" to "National Insurance letter",
        ),
        DocType.TESSERA_ELETTORALE to mapOf(
            "IT" to "Tessera elettorale", "IN" to "Voter ID (EPIC)", "MX" to "Credencial para votar (INE)",
            "BR" to "Título de eleitor", "FR" to "Carte électorale",
        ),
        DocType.LIBRETTO to mapOf(
            "IT" to "Libretto di circolazione", "DE" to "Zulassungsbescheinigung Teil I", "AT" to "Zulassungsschein",
            "FR" to "Certificat d'immatriculation (carte grise)", "ES" to "Permiso de circulación",
            "PT" to "Documento Único Automóvel", "NL" to "Kentekenbewijs", "BE" to "Inschrijvingsbewijs",
            "GB" to "V5C logbook", "US" to "Vehicle registration", "CH" to "Fahrzeugausweis",
        ),
        DocType.REVISIONE to mapOf(
            "IT" to "Revisione", "DE" to "Hauptuntersuchung (HU/TÜV)", "AT" to "§57a-Begutachtung (Pickerl)",
            "FR" to "Contrôle technique", "ES" to "ITV", "PT" to "Inspeção periódica (IPO)", "NL" to "APK",
            "BE" to "Keuring / Contrôle technique", "SE" to "Besiktning", "PL" to "Przegląd techniczny",
            "GB" to "MOT", "IE" to "NCT", "US" to "State inspection", "CH" to "MFK / Contrôle technique",
        ),
        DocType.BOLLO to mapOf(
            "IT" to "Bollo auto", "DE" to "Kfz-Steuer", "GB" to "Vehicle tax (VED)", "NL" to "Motorrijtuigenbelasting",
            "PT" to "IUC", "ES" to "IVTM (impuesto de circulación)", "IE" to "Motor tax", "US" to "Registration renewal",
            "BE" to "Verkeersbelasting", "AT" to "Motorbezogene Versicherungssteuer",
        ),
        DocType.ASSICURAZIONE to mapOf(
            "IT" to "RC auto", "DE" to "Kfz-Haftpflichtversicherung", "FR" to "Assurance auto",
            "ES" to "Seguro obligatorio", "GB" to "Motor insurance", "US" to "Auto insurance",
        ),
    )

    fun get(type: DocType, country: String?): String? = country?.let { names[type]?.get(it) }

    private val presets: Map<DocType, List<Pair<Set<String>?, FieldPreset>>> = mapOf(
        DocType.CARTA_IDENTITA to listOf(
            setOf("DE") to FieldPreset("@can", R.string.field_can),
            setOf("ES") to FieldPreset("@support", R.string.field_support_number),
            setOf("IT") to FieldPreset("@municipality", R.string.field_issuing_municipality),
        ),
        DocType.PATENTE to listOf(
            null to FieldPreset("@categories", R.string.field_categories),
            setOf("US") to FieldPreset("@state", R.string.field_state),
        ),
        DocType.TESSERA_SANITARIA to listOf(
            Countries.FREE_MOVEMENT to FieldPreset("@ehic", R.string.field_ehic_number),
            Countries.FREE_MOVEMENT to FieldPreset("@institution", R.string.field_institution),
        ),
        DocType.PERMESSO_SOGGIORNO to listOf(
            null to FieldPreset("@permit_type", R.string.field_permit_type),
            setOf("US") to FieldPreset("@a_number", R.string.field_a_number),
        ),
        DocType.VISTO to listOf(
            null to FieldPreset("@visa_country", R.string.field_visa_country),
            null to FieldPreset("@entries", R.string.field_entries),
        ),
        DocType.ASSICURAZIONE to listOf(
            null to FieldPreset("@green_card", R.string.field_green_card),
        ),
        DocType.TAGLIANDO to listOf(
            null to FieldPreset("@next_km", R.string.field_next_km),
        ),
    )

    /** Campi aggiuntivi suggeriti per il tipo e il Paese del documento. */
    fun presetsFor(type: DocType, country: String?): List<FieldPreset> =
        presets[type].orEmpty().filter { (countries, _) -> countries == null || country in countries }.map { it.second }

    private val allPresets = presets.values.flatten().associate { it.second.key to it.second }

    fun presetLabelRes(key: String): Int? = allPresets[key]?.labelRes
}
