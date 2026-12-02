package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SlateTertiary
import com.example.ui.theme.TerracottaSecondary

enum class AvatarPreset(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    LOTUS("mitra_lotus", "Mitra Lotus", "Serene & grounded"),
    SPROUT("mitra_sprout", "Little Sprout", "Gentle & growing"),
    CLOUD("mitra_cloud", "Soft Cloud", "Light & calming"),
    STAR("mitra_star", "Warm Star", "Bright & reassuring");

    companion object {
        fun fromId(id: String?): AvatarPreset =
            entries.firstOrNull { it.id == id } ?: LOTUS
    }
}

enum class AvatarAccentTheme(
    val id: String,
    val displayName: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val faceTint: Color
) {
    SAGE("SAGE", "Forest Sage", SagePrimary, Color(0xFFD5E6DC), Color(0xFF224234)),
    TERRACOTTA("TERRACOTTA", "Warm Clay", TerracottaSecondary, Color(0xFFF3DDD4), Color(0xFF4A251B)),
    SLATE("SLATE", "Misty Slate", SlateTertiary, Color(0xFFD6E2EC), Color(0xFF1F3447)),
    HONEY("HONEY", "Sunlit Amber", Color(0xFFC88A36), Color(0xFFF7E9CE), Color(0xFF4A3110)),
    LAVENDER("LAVENDER", "Quiet Dusk", Color(0xFF7B6C9A), Color(0xFFE7E0F4), Color(0xFF33284A));

    companion object {
        fun fromId(id: String?): AvatarAccentTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SAGE
    }
}

enum class AvatarAccessory(
    val id: String,
    val displayName: String
) {
    LEAF("LEAF", "Sprout Leaf"),
    SPARKLE("SPARKLE", "Starlight"),
    HALO("HALO", "Calm Halo"),
    GLASSES("GLASSES", "Cozy Glasses"),
    NONE("NONE", "Minimal");

    companion object {
        fun fromId(id: String?): AvatarAccessory =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LEAF
    }
}

enum class AvatarMoodState {
    IDLE,
    LISTENING,
    SPEAKING,
    HAPPY,
    EMPATHETIC,
    CALMING,
    CELEBRATING
}

data class AvatarConfig(
    val preset: AvatarPreset = AvatarPreset.LOTUS,
    val accent: AvatarAccentTheme = AvatarAccentTheme.SAGE,
    val accessory: AvatarAccessory = AvatarAccessory.LEAF
) {
    companion object {
        fun fromUserFields(presetId: String?, accentId: String?, styleId: String?): AvatarConfig {
            return AvatarConfig(
                preset = AvatarPreset.fromId(presetId),
                accent = AvatarAccentTheme.fromId(accentId),
                accessory = AvatarAccessory.fromId(styleId)
            )
        }
    }
}
