package com.fiz.clouddeck

import java.util.UUID

data class Game(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val platform: Platform = Platform.PC,
    val packageName: String = "",
    val activityClass: String = "",
    val hostIp: String = ""
)

enum class Platform(
    val label: String,
    val defaultPackage: String,
    val defaultActivity: String
) {
    PC("PC · Moonlight", "com.limelight", "com.limelight.PcView"),
    PS4("PS4 · Chiaki", "com.metallic.chiaki", "com.metallic.chiaki.MainActivity"),
    PS5("PS5 · Chiaki", "com.metallic.chiaki", "com.metallic.chiaki.MainActivity"),
    STEAM("Steam Link", "com.valvesoftware.steamlink", ""),
    GEFORCE("GeForce NOW", "com.nvidia.geforcenow", ""),
    XBOX("Xbox Cloud", "com.microsoft.xcloud", ""),
    CUSTOM("Custom Intent", "", "")
}
