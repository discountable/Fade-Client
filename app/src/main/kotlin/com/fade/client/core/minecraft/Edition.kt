package com.fade.client.core.minecraft

/** Ediciones de Minecraft Bedrock que el cliente puede iniciar. */
enum class Edition(val label: String, val pkg: String) {
    Release("Minecraft", "com.mojang.minecraftpe"),
    Preview("Minecraft Preview", "com.mojang.minecraftpe.preview")
}
