package se.ev3scan

/**
 * Riktiga svar från en Kia EV3 under DC-snabbladdning (2026-11-27, ~56 kW, 26 % SoC).
 * Används av skärmdumpstesterna så att bilderna visar äkta värden.
 */
object RealCaptures {
    val dcMain = """
        7EC103E620101EFFBE7
        7EC21EF340F70067E00
        7EC22F9D00D980A0405
        7EC23040404040029BB
        7EC2441BA2100009200
        7EC25009FAC00009B4F
        7EC2600003995000035
        7EC27F5004E49550001
        7EC285C000000000BB8
    """.trimIndent()

    val dcHealth = """
        7EC102E6201051FFB74
        7EC210F141401021405
        7EC2205040404050542
        7EC2368426801005013
        7EC240003E811200100
        7EC252E000000000000
        7EC260005040404AAAA
    """.trimIndent()

    val dcE001 = """
        74C102762E001FFFFFF
        74C21C046CA00640000
        74C220005D005D61F00
        74C2308910F70000000
        74C2400002500264928
        74C250301001320AAAA
    """.trimIndent()

    val dcE002 = """
        74C102562E002FFFFF8
        74C21003501741A0013
        74C228809B005DC0000
        74C230D84073A040000
        74C240060E04000000D
        74C25911200AAAAAAAA
    """.trimIndent()

    val dcE003 = """
        74C103F62E003FFFFFF
        74C21FE53053A003427
        74C22100E880D982E0F
        74C237007430F700DAC
        74C240F70067E000000
        74C2530001C00E60008
        74C26000009B0000000
        74C270808BB029810BD
        74C28000207F6055900
        74C2900AAAAAAAAAAAA
    """.trimIndent()

    val dcE004 = """
        74C101A62E004FFFFC0
        74C2100050F25023636
        74C2233515053490800
        74C230004CE000000AA
    """.trimIndent()

    fun dcMainDecoded() = Ev3Decoder.decodeMain(ElmParser.udsPayload(dcMain, 0x0101, "7EC"))
    fun dcHealthDecoded() = Ev3Decoder.decodeHealth(ElmParser.udsPayload(dcHealth, 0x0105, "7EC"))
    fun dcCharger(): ChargerInfo {
        var c = ChargerInfo()
        c = VcmsDecoder.applyE001(c, ElmParser.udsPayload(dcE001, 0xE001, "74C"))
        c = VcmsDecoder.applyE002(c, ElmParser.udsPayload(dcE002, 0xE002, "74C"))
        c = VcmsDecoder.applyE003(c, ElmParser.udsPayload(dcE003, 0xE003, "74C"))
        c = VcmsDecoder.applyE004(c, ElmParser.udsPayload(dcE004, 0xE004, "74C"))
        return c
    }
}
