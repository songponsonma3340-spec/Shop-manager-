package com.example.domain.engine

import java.util.Locale

data class PromptPayPayloadResult(
    val isValid: Boolean,
    val normalizedTarget: String,
    val targetSubTag: String,
    val emvPayload: String,
    val crc16: String,
    val errorMessage: String? = null
)

/**
 * Generates Thailand EMVCo Merchant-Presented QR payload (Tag 29, AID A000000677010111)
 * with CRC-16/CCITT-FALSE checksum (polynomial 0x1021, initial value 0xFFFF).
 */
object PromptPayQrEngine {
    private const val AID_PROMPTPAY = "A000000677010111"

    fun generatePayload(promptPayIdRaw: String, amountThb: Double?): PromptPayPayloadResult {
        val digits = promptPayIdRaw.filter { it.isDigit() }
        val (subTag, formattedTarget) = when {
            digits.length == 10 && digits.startsWith("0") -> {
                "01" to "0066${digits.drop(1)}"
            }
            digits.length == 11 && digits.startsWith("66") -> {
                "01" to "00$digits"
            }
            digits.length == 13 && digits.startsWith("0066") -> {
                "01" to digits
            }
            digits.length == 13 -> {
                "02" to digits
            }
            digits.length == 15 -> {
                "03" to digits
            }
            else -> {
                return PromptPayPayloadResult(
                    isValid = false,
                    normalizedTarget = digits,
                    targetSubTag = "",
                    emvPayload = "",
                    crc16 = "",
                    errorMessage = "กรุณาระบุเบอร์โทร PromptPay 10 หลัก หรือเลขบัตร/Tax ID 13 หลัก หรือ e-Wallet 15 หลัก"
                )
            }
        }

        val safeAmount = amountThb?.takeIf { it > 0.0 }
        val poiMethod = if (safeAmount != null) "12" else "11"

        val merchantSubTlv = tlv("00", AID_PROMPTPAY) + tlv(subTag, formattedTarget)
        val merchantAccountInfo = tlv("29", merchantSubTlv)

        val sb = StringBuilder()
        sb.append(tlv("00", "01")) // Payload Format Indicator
        sb.append(tlv("01", poiMethod)) // 11 static, 12 dynamic
        sb.append(merchantAccountInfo)
        sb.append(tlv("53", "764")) // Currency THB (ISO 4217)
        if (safeAmount != null) {
            val amountStr = String.format(Locale.US, "%.2f", safeAmount)
            sb.append(tlv("54", amountStr))
        }
        sb.append(tlv("58", "TH")) // Country Code
        sb.append("6304") // CRC placeholder before calculation

        val withoutCrc = sb.toString()
        val crc = computeCrc16Ccitt(withoutCrc)
        val fullPayload = withoutCrc + crc

        return PromptPayPayloadResult(
            isValid = true,
            normalizedTarget = formattedTarget,
            targetSubTag = subTag,
            emvPayload = fullPayload,
            crc16 = crc
        )
    }

    fun computeCrc16Ccitt(input: String): String {
        var crc = 0xFFFF
        val bytes = input.toByteArray(Charsets.US_ASCII)
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return String.format(Locale.US, "%04X", crc and 0xFFFF)
    }

    fun verifyCrc(emvPayload: String): Boolean {
        if (emvPayload.length < 8) return false
        val body = emvPayload.dropLast(4)
        val checksum = emvPayload.takeLast(4).uppercase(Locale.US)
        return computeCrc16Ccitt(body) == checksum
    }

    private fun tlv(tag: String, value: String): String {
        val len = String.format(Locale.US, "%02d", value.length)
        return "$tag$len$value"
    }
}
