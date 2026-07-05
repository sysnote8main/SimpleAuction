package com.github.sysnote8main.simpleauction.util;

import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.util.Base64;

/**
 * ItemStack ↔ Base64文字列 の相互変換ユーティリティ。
 *
 * Paper 1.26+ で追加予定の asCompound() 新APIを優先し、
 * 利用できない場合は Bukkit serialization にフォールバックする。
 */
public final class ItemSerializer {

    private static final boolean HAS_AS_COMPOUND = hasMethod("asCompound");

    private ItemSerializer() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * ItemStack を Base64 文字列にシリアライズする。
     */
    public static @NotNull String serialize(@NotNull ItemStack item) {
        try {
            if (HAS_AS_COMPOUND && item.getType().isItem()) {
                // Paper 1.26+ new API
                return serializeWithCompound(item);
            } else {
                // Fallback: Bukkit serialization
                return serializeWithBukkit(item);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialize ItemStack", e);
        }
    }

    /**
     * Base64 文字列から ItemStack をデシリアライズする。
     */
    @SuppressWarnings("deprecation")
    public static @NotNull ItemStack deserialize(@NotNull String data) {
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            if (HAS_AS_COMPOUND) {
                return deserializeWithCompound(bytes);
            } else {
                return deserializeWithBukkit(bytes);
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("Failed to deserialize ItemStack", e);
        }
    }

    // ─── Paper 1.26+ API (リフレクション) ───

    private static String serializeWithCompound(ItemStack item) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(bos);
        try {
            Object compound = item.getClass().getMethod("asCompound").invoke(item);
            compound.getClass().getMethod("write", DataOutput.class).invoke(compound, dos);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Failed to serialize with asCompound", e);
        } finally {
            dos.close();
        }
        return Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    private static ItemStack deserializeWithCompound(byte[] bytes) throws IOException {
        DataInputStream dis = new DataInputStream(new ByteArrayInputStream(bytes));
        try {
            // Paper's NBTConfiguration.deserializeNbt is available in 1.26+
            Class<?> nbtConfigClass = Class.forName("org.bukkit.configuration.NBTConfiguration");
            var nbt = nbtConfigClass.getMethod("deserializeNbt", DataInput.class).invoke(null, dis);
            return (ItemStack) ItemStack.class.getMethod("fromCompound", nbt.getClass()).invoke(null, nbt);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Failed to deserialize with compound API", e);
        } finally {
            dis.close();
        }
    }

    // ─── Bukkit serialization (fallback) ───

    @SuppressWarnings("deprecation")
    private static String serializeWithBukkit(ItemStack item) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        BukkitObjectOutputStream oos = new BukkitObjectOutputStream(bos);
        try {
            oos.writeObject(item);
        } finally {
            oos.close();
        }
        return Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    @SuppressWarnings("deprecation")
    private static ItemStack deserializeWithBukkit(byte[] bytes) throws IOException, ClassNotFoundException {
        ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
        BukkitObjectInputStream ois = new BukkitObjectInputStream(bis);
        try {
            return (ItemStack) ois.readObject();
        } finally {
            ois.close();
        }
    }

    private static boolean hasMethod(String name) {
        try {
            ItemStack.class.getMethod(name);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
