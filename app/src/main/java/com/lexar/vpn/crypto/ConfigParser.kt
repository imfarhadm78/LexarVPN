package com.lexar.vpn.crypto

import com.lexar.vpn.data.model.ParsedWireGuardConfig

/**
 * Parses WireGuard/AmneziaWG configuration files.
 * Supports standard WireGuard .conf format.
 */
object ConfigParser {

    private val SECTION_REGEX = Regex("""^\[(\w+)]\s*$""")
    private val KEY_VALUE_REGEX = Regex("""^(\w+)\s*=\s*(.+)$""")

    /**
     * Parse a WireGuard config string into structured data.
     */
    fun parse(configText: String): ParsedWireGuardConfig? {
        return try {
            val sections = parseSections(configText)
            val interfaceSection = sections["Interface"] ?: return null
            val peerSection = sections["Peer"] ?: return null

            ParsedWireGuardConfig(
                privateKey = interfaceSection["PrivateKey"] ?: return null,
                publicKey = interfaceSection["PublicKey"] ?: "",
                address = interfaceSection["Address"] ?: return null,
                dns = interfaceSection["DNS"],
                mtu = interfaceSection["MTU"]?.toIntOrNull(),
                peerPublicKey = peerSection["PublicKey"] ?: return null,
                peerEndpoint = peerSection["Endpoint"] ?: return null,
                peerAllowedIPs = peerSection["AllowedIPs"] ?: "0.0.0.0/0, ::/0",
                peerPresharedKey = peerSection["PresharedKey"]
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Validate a config string without fully parsing it.
     */
    fun isValidConfig(configText: String): Boolean {
        return parse(configText) != null
    }

    /**
     * Extract a human-readable server name from config if available.
     */
    fun extractServerName(configText: String): String? {
        val sections = parseSections(configText)
        return sections["Interface"]?.get("Address")
            ?: sections["Peer"]?.get("Endpoint")
    }

    private fun parseSections(configText: String): Map<String, Map<String, String>> {
        val sections = mutableMapOf<String, MutableMap<String, String>>()
        var currentSection: MutableMap<String, String>? = null

        configText.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")) {
                return@forEach
            }

            val sectionMatch = SECTION_REGEX.matchEntire(trimmed)
            if (sectionMatch != null) {
                currentSection = mutableMapOf()
                sections[sectionMatch.groupValues[1]] = currentSection!!
                return@forEach
            }

            val kvMatch = KEY_VALUE_REGEX.matchEntire(trimmed)
            if (kvMatch != null && currentSection != null) {
                currentSection!![kvMatch.groupValues[1]] = kvMatch.groupValues[2].trim()
            }
        }

        return sections
    }
}
