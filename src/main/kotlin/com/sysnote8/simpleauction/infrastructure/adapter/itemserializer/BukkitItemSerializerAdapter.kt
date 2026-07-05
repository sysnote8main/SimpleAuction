package com.sysnote8.simpleauction.infrastructure.adapter.itemserializer

import com.sysnote8.simpleauction.application.port.ItemSerializerPort
import org.bukkit.inventory.ItemStack
import org.bukkit.util.io.BukkitObjectInputStream
import org.bukkit.util.io.BukkitObjectOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BukkitItemSerializerAdapter
    @Inject
    constructor() : ItemSerializerPort {
        override fun serialize(item: Any): String {
            require(item is ItemStack) { "Item must be ItemStack" }

            val byteArrayOutputStream = ByteArrayOutputStream()
            BukkitObjectOutputStream(byteArrayOutputStream).use { outputStream ->
                outputStream.writeObject(item)
            }
            return Base64.getEncoder().encodeToString(byteArrayOutputStream.toByteArray())
        }

        override fun deserialize(data: String): Any {
            val bytes = Base64.getDecoder().decode(data)
            val byteArrayInputStream = ByteArrayInputStream(bytes)
            BukkitObjectInputStream(byteArrayInputStream).use { inputStream ->
                return inputStream.readObject() as ItemStack
            }
        }
    }
