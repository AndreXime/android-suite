package com.suite.scan

import com.google.mlkit.vision.barcode.common.Barcode

data class ScanSummary(
    val kind: String,
    val title: String,
    val body: String,
    val copyText: String,
    val openUrl: String? = null,
)

fun summarizeBarcode(barcode: Barcode): ScanSummary {
    val raw = barcode.rawValue.orEmpty()
    return when (barcode.valueType) {
        Barcode.TYPE_URL -> {
            val url = openableUrl(barcode.url?.url ?: raw)
            ScanSummary(
                kind = formatLabel(barcode.format),
                title = barcode.url?.title?.takeIf { it.isNotBlank() } ?: "Link",
                body = url,
                copyText = url,
                openUrl = url,
            )
        }
        Barcode.TYPE_WIFI -> {
            val wifi = barcode.wifi
            val security = when (wifi?.encryptionType) {
                Barcode.WiFi.TYPE_WPA -> "WPA"
                Barcode.WiFi.TYPE_WEP -> "WEP"
                Barcode.WiFi.TYPE_OPEN -> "Aberta"
                else -> "Desconhecida"
            }
            ScanSummary(
                kind = formatLabel(barcode.format),
                title = "Wi-Fi",
                body = listOfNotNull(
                    wifi?.ssid?.let { "Rede: $it" },
                    wifi?.password?.let { "Senha: $it" },
                    "Segurança: $security",
                ).joinToString("\n"),
                copyText = wifi?.password ?: wifi?.ssid ?: raw,
            )
        }
        Barcode.TYPE_CONTACT_INFO -> {
            val contact = barcode.contactInfo
            val name = contact?.name?.formattedName.orEmpty()
            val phones = contact?.phones?.mapNotNull { it.number }.orEmpty()
            val emails = contact?.emails?.mapNotNull { it.address }.orEmpty()
            ScanSummary(
                kind = formatLabel(barcode.format),
                title = name.ifBlank { "Contato" },
                body = (phones + emails).joinToString("\n").ifBlank { raw },
                copyText = raw,
                openUrl = phones.firstOrNull()?.let { "tel:$it" },
            )
        }
        Barcode.TYPE_PHONE -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = "Telefone",
            body = barcode.phone?.number ?: raw,
            copyText = barcode.phone?.number ?: raw,
            openUrl = (barcode.phone?.number ?: raw).let { "tel:$it" },
        )
        Barcode.TYPE_EMAIL -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = "E-mail",
            body = barcode.email?.address ?: raw,
            copyText = barcode.email?.address ?: raw,
            openUrl = (barcode.email?.address ?: raw).let { "mailto:$it" },
        )
        Barcode.TYPE_SMS -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = "SMS",
            body = listOfNotNull(barcode.sms?.phoneNumber, barcode.sms?.message).joinToString("\n").ifBlank { raw },
            copyText = raw,
            openUrl = barcode.sms?.phoneNumber?.let { "smsto:$it" },
        )
        Barcode.TYPE_GEO -> {
            val point = barcode.geoPoint
            val label = if (point != null) "${point.lat}, ${point.lng}" else raw
            ScanSummary(
                kind = formatLabel(barcode.format),
                title = "Local",
                body = label,
                copyText = label,
                openUrl = point?.let { "geo:${it.lat},${it.lng}" },
            )
        }
        Barcode.TYPE_CALENDAR_EVENT -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = barcode.calendarEvent?.summary ?: "Evento",
            body = listOfNotNull(
                barcode.calendarEvent?.location,
                barcode.calendarEvent?.description,
            ).joinToString("\n").ifBlank { raw },
            copyText = raw,
        )
        Barcode.TYPE_DRIVER_LICENSE -> {
            val license = barcode.driverLicense
            val name = listOfNotNull(license?.firstName, license?.middleName, license?.lastName)
                .joinToString(" ")
                .ifBlank { "Documento" }
            ScanSummary(
                kind = formatLabel(barcode.format),
                title = name,
                body = listOfNotNull(
                    license?.licenseNumber?.let { "Número: $it" },
                    license?.birthDate?.let { "Nascimento: $it" },
                    license?.expiryDate?.let { "Validade: $it" },
                    license?.addressStreet,
                    listOfNotNull(license?.addressCity, license?.addressState).joinToString(", ").ifBlank { null },
                ).joinToString("\n").ifBlank { raw },
                copyText = raw,
            )
        }
        Barcode.TYPE_ISBN -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = "ISBN",
            body = raw,
            copyText = raw,
        )
        Barcode.TYPE_PRODUCT -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = "Produto",
            body = raw,
            copyText = raw,
        )
        else -> ScanSummary(
            kind = formatLabel(barcode.format),
            title = if (looksLikePix(raw)) "PIX" else "Conteúdo",
            body = raw,
            copyText = raw,
            openUrl = raw.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let(::openableUrl),
        )
    }
}

fun openableUrl(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
}

fun looksLikePix(raw: String): Boolean =
    raw.startsWith("000201") && raw.contains("br.gov.bcb.pix", ignoreCase = true)

fun formatLabel(format: Int): String = when (format) {
    Barcode.FORMAT_QR_CODE -> "QR Code"
    Barcode.FORMAT_AZTEC -> "Aztec"
    Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
    Barcode.FORMAT_PDF417 -> "PDF417"
    Barcode.FORMAT_EAN_13 -> "EAN-13"
    Barcode.FORMAT_EAN_8 -> "EAN-8"
    Barcode.FORMAT_UPC_A -> "UPC-A"
    Barcode.FORMAT_UPC_E -> "UPC-E"
    Barcode.FORMAT_CODE_128 -> "Code 128"
    Barcode.FORMAT_CODE_39 -> "Code 39"
    Barcode.FORMAT_CODE_93 -> "Code 93"
    Barcode.FORMAT_CODABAR -> "Codabar"
    Barcode.FORMAT_ITF -> "ITF"
    else -> "Código"
}
