package com.example.data.ai

import com.google.firebase.ai.type.ThinkingLevel

enum class NexisModel(
    val id: String,
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val speedTier: String,
    val thinkingLevel: ThinkingLevel,
    val creditWeight: Int,
) {
    FLASH_LITE(
        id = "gemini-4-hydrogen",
        displayName = "MAKI V1",
        shortName = "MAKI V1",
        tagline = "Peak intelligence · Hyper-speed streaming",
        speedTier = "Turbo",
        thinkingLevel = ThinkingLevel.LOW,
        creditWeight = 3,
    ),
    FLASH(
        id = "gemini-3.8-flash",
        displayName = "Lunar Flash",
        shortName = "Flash",
        tagline = "Creative synthesis · Hyper-speed replies",
        speedTier = "Hyper",
        thinkingLevel = ThinkingLevel.LOW,
        creditWeight = 2,
    ),
    HYDROGEN(
        id = "gemini-3.5-flash-lite",
        displayName = "Lunar Swift",
        shortName = "Swift",
        tagline = "Zero-lag instant · Maximum typing velocity",
        speedTier = "Instant",
        thinkingLevel = ThinkingLevel.MINIMAL,
        creditWeight = 1,
    );

    companion object {
        fun fromId(id: String): NexisModel =
            entries.firstOrNull { it.id == id } ?: FLASH_LITE
    }
}

enum class ResponseStyle(
    val id: String,
    val label: String,
    val description: String,
    val instructionSuffix: String,
) {
    BALANCED(
        id = "balanced",
        label = "Balanced",
        description = "Clear, thoughtful, natural prose",
        instructionSuffix = "Respond clearly with well-structured, natural, warm prose and practical depth.",
    ),
    CONCISE(
        id = "concise",
        label = "Concise",
        description = "Direct answers, zero fluff",
        instructionSuffix = "Be direct and brief. Lead with the answer in short paragraphs or crisp bullets.",
    ),
    CREATIVE(
        id = "creative",
        label = "Creative",
        description = "Expressive, vivid, imaginative",
        instructionSuffix = "Write with vivid elegance, original metaphors, and imaginative clarity.",
    ),
    TECHNICAL(
        id = "technical",
        label = "Technical",
        description = "Precise architecture & clean code",
        instructionSuffix = "Provide rigorous technical precision, clean code blocks when helpful, and explicit trade-offs.",
    );

    companion object {
        fun fromId(id: String): ResponseStyle =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}
