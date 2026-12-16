/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.puzzle.adapter.ModDescriptor;

import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Implements NeoForge's extensible-enum contract ({@code META-INF/enumextensions.json}) without the
 * ASM transform: each declared entry is materialised by loading the enum, invoking its private
 * constructor reflectively, and appending the new constant to the synthetic {@code $VALUES} array
 * through {@code sun.misc.Unsafe} so {@code values()}/{@code valueOf()} observe it.
 *
 * <p>Parameters may be (a) a JSON array of literals, (b) an {@code EnumProxy} static field, or
 * (c) a static factory method {@code Object method(int paramIndex, Class<?> paramType)}.</p>
 */
public final class EnumExtensionLoader {

    private static final sun.misc.Unsafe UNSAFE = unsafe();

    private static sun.misc.Unsafe unsafe() {
        try {
            Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            return (sun.misc.Unsafe) f.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Extensions that upstream NeoForge would materialise through Mixin ({@code enumextensions.json}
     * entries bundled as mixin code). Applied after mod-declared entries so {@code valueOf}/{@code values}
     * observe them before mod init.
     */
    private static final String[] BUILTIN_EXTENSIONS = {
            "{\"enum\":\"net.minecraft.world.entity.vehicle.AbstractMinecart$Type\",\"name\":\"RAILWAY_JUKEBOX\",\"constructor\":\"()V\"}",
            "{\"enum\":\"net.minecraft.world.entity.vehicle.AbstractMinecart$Type\",\"name\":\"RAILWAY_WORKBENCH\",\"constructor\":\"()V\"}"
    };

    private EnumExtensionLoader() {
    }

    public static void apply(List<ModDescriptor> mods, ClassLoader loader, String target) {
        if (UNSAFE == null) {
            System.err.println("[Puzzle] enum extension disabled: sun.misc.Unsafe unavailable");
            return;
        }
        for (ModDescriptor mod : mods) {
            JsonObject root = read(mod.jar());
            if (root == null) continue;
            JsonArray entries = root.getAsJsonArray("entries");
            if (entries == null) continue;
            for (JsonElement el : entries) {
                if (!el.isJsonObject()) continue;
                JsonObject e = el.getAsJsonObject();
                String enumName = e.get("enum").getAsString().replace('/', '.');
                // Client-only enums must not be materialised on the dedicated server; loading them
                // would pull in net.minecraft.client.* and poison BuiltInRegistries before bootstrap.
                if (!"client".equals(target) && enumName.startsWith("net.minecraft.client.")) {
                    continue;
                }
                try {
                    applyEntry(e, loader);
                } catch (Throwable t) {
                    System.err.println("[Puzzle] enum extension failed: "
                            + e.get("name") + " -> " + t);
                    t.printStackTrace(System.err);
                }
            }
        }
        for (String json : BUILTIN_EXTENSIONS) {
            try {
                JsonObject e = JsonParser.parseString(json).getAsJsonObject();
                applyEntry(e, loader);
            } catch (Throwable t) {
                System.err.println("[Puzzle] builtin enum extension failed: " + t);
            }
        }
    }

    private static JsonObject read(Path jar) {
        try (JarFile jf = new JarFile(jar.toFile())) {
            JarEntry entry = jf.getJarEntry("META-INF/enumextensions.json");
            if (entry == null) return null;
            try (InputStream in = jf.getInputStream(entry)) {
                String s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                return JsonParser.parseString(s).getAsJsonObject();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static void applyEntry(JsonObject e, ClassLoader loader) throws Throwable {
        String enumName = e.get("enum").getAsString().replace('/', '.');
        String constName = e.get("name").getAsString();
        String ctorDesc = e.get("constructor").getAsString();
        JsonElement params = e.get("parameters");

        Class<?> enumCls = Class.forName(enumName, true, loader);
        Class<?>[] realTypes = parseDescriptor(ctorDesc, loader);
        Object[] realArgs = resolveParams(params, realTypes, loader);

        int ordinal = valuesLength(enumCls);
        Object[] fullArgs = new Object[realArgs.length + 2];
        fullArgs[0] = constName;
        fullArgs[1] = ordinal;
        System.arraycopy(realArgs, 0, fullArgs, 2, realArgs.length);

        Class<?>[] fullTypes = new Class<?>[realTypes.length + 2];
        fullTypes[0] = String.class;
        fullTypes[1] = int.class;
        System.arraycopy(realTypes, 0, fullTypes, 2, realTypes.length);

        // java.lang.reflect.Constructor.newInstance() refuses to create enum instances
        // ("Cannot reflectively create enum objects"), so invoke the private constructor through a
        // MethodHandle obtained from a private Lookup — this runs the constructor bytecode directly.
        MethodType mt = MethodType.methodType(void.class, fullTypes);
        MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(enumCls, MethodHandles.lookup());
        MethodHandle ctor = lookup.findConstructor(enumCls, mt);
        Object instance = ctor.invokeWithArguments(fullArgs);

        // Rarity's numeric id must stay contiguous with the ordinal: ByIdMap.continuous() (used by
        // Rarity.BY_ID / STREAM_CODEC) rejects gaps, while NeoForge mods (e.g. Aether) pass -1 as a
        // placeholder because NeoForge injects constants before <clinit> and the id ends up being
        // the ordinal. Rewrite the instance's id to the ordinal it was just appended at.
        if ("net.minecraft.world.item.Rarity".equals(enumName)) {
            try {
                Field idField = enumCls.getDeclaredField("id");
                UNSAFE.putInt(instance, UNSAFE.objectFieldOffset(idField), ordinal);
            } catch (Throwable ignored) {
            }
        }

        appendValues(enumCls, instance);
        refreshCaches(enumCls, loader);

        // Bind the EnumProxy's value when parameters referenced a static EnumProxy field.
        if (params != null && params.isJsonObject() && params.getAsJsonObject().has("field")) {
            JsonObject p = params.getAsJsonObject();
            String holderName = p.get("class").getAsString().replace('/', '.');
            String fieldName = p.get("field").getAsString();
            try {
                Class<?> holder = Class.forName(holderName, true, loader);
                Object proxy = holder.getField(fieldName).get(null);
                if (proxy != null) {
                    Method setter = proxy.getClass().getMethod("setValue", Enum.class);
                    setter.invoke(proxy, instance);
                }
            } catch (Throwable ignored) {
            }
        }
        System.out.println("[Puzzle] enum extension " + enumName + "." + constName + " (ordinal " + ordinal + ")");
    }

    /**
     * Enums whose static lookups are built inside {@code <clinit>} (e.g. {@code MobCategory.CODEC},
     * {@code Rarity.CODEC/BY_ID/STREAM_CODEC}) captured the vanilla constants before the runtime
     * extension appended the new ones. Rebuild those caches so data packs can reference the
     * extended constants (NeoForge does this by injecting constants before the static initializer).
     */
    private static void refreshCaches(Class<?> enumCls, ClassLoader loader) {
        String name = enumCls.getName();
        try {
            Class<?> sr = Class.forName("net.minecraft.util.StringRepresentable", false, loader);
            if (!sr.isAssignableFrom(enumCls)) {
                return;
            }
            if ("net.minecraft.world.entity.MobCategory".equals(name)) {
                Object codec = enumCodec(loader, "fromEnum", enumCls);
                setStatic(enumCls, "CODEC", codec);
                verifyCodec(loader, "MobCategory", codec, "aether:aether_surface_monster");
            } else if ("net.minecraft.world.level.biome.BiomeSpecialEffects$GrassColorModifier".equals(name)) {
                Object codec = enumCodec(loader, "fromEnum", enumCls);
                setStatic(enumCls, "CODEC", codec);
            } else if ("net.minecraft.world.item.Rarity".equals(name)) {
                setStatic(enumCls, "CODEC", enumCodec(loader, "fromValues", enumCls));
                Field idField = enumCls.getDeclaredField("id");
                long idOffset = UNSAFE.objectFieldOffset(idField);
                java.util.function.ToIntFunction<Object> idFn = o -> UNSAFE.getInt(o, idOffset);
                Object values = enumCls.getMethod("values").invoke(null);
                Class<?> byIdMap = Class.forName("net.minecraft.util.ByIdMap", false, loader);
                Class<?> oob = Class.forName("net.minecraft.util.ByIdMap$OutOfBoundsStrategy", false, loader);
                Object zero = oob.getField("ZERO").get(null);
                Method continuous = byIdMap.getMethod("continuous", java.util.function.ToIntFunction.class,
                        Object[].class, oob);
                Object byId = continuous.invoke(null, idFn, values, zero);
                setStatic(enumCls, "BY_ID", byId);
                Class<?> bbc = Class.forName("net.minecraft.network.codec.ByteBufCodecs", false, loader);
                Method idMapper = bbc.getMethod("idMapper", java.util.function.IntFunction.class,
                        java.util.function.ToIntFunction.class);
                setStatic(enumCls, "STREAM_CODEC", idMapper.invoke(null, byId, idFn));
            }
        } catch (Throwable t) {
            Throwable cause = t;
            while (cause.getCause() != null && cause.getCause() != cause) {
                cause = cause.getCause();
            }
            System.err.println("[Puzzle] enum cache refresh failed for " + name + ": " + t + " / cause: " + cause);
            cause.printStackTrace(System.err);
        }
    }

    private static void verifyCodec(ClassLoader loader, String label, Object codec, String testValue) {
        try {
            Class<?> codecCls = Class.forName("com.mojang.serialization.Codec", false, loader);
            Object jsonOps = Class.forName("com.mojang.serialization.JsonOps", false, loader)
                    .getField("INSTANCE").get(null);
            Method parse = codecCls.getMethod("parse",
                    Class.forName("com.mojang.serialization.DynamicOps", false, loader), Object.class);
            Object decoded = parse.invoke(codec, jsonOps, new com.google.gson.JsonPrimitive(testValue));
            Object present = decoded.getClass().getMethod("result").invoke(decoded);
            System.out.println("[Puzzle] enum cache refreshed for " + label + " (decodes " + testValue + ": "
                    + present + ")");
        } catch (Throwable t) {
            System.out.println("[Puzzle] enum cache verify failed for " + label + ": " + t);
        }
    }

    private static Object enumCodec(ClassLoader loader, String factory, Class<?> enumCls) throws Exception {
        Class<?> sr = Class.forName("net.minecraft.util.StringRepresentable", false, loader);
        Method method = sr.getMethod(factory, java.util.function.Supplier.class);
        java.util.function.Supplier<Object> supplier = () -> {
            try {
                return enumCls.getMethod("values").invoke(null);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        };
        return method.invoke(null, supplier);
    }

    private static void setStatic(Class<?> cls, String fieldName, Object value) throws Exception {
        Field f = cls.getDeclaredField(fieldName);
        Object base = UNSAFE.staticFieldBase(f);
        UNSAFE.putObject(base, UNSAFE.staticFieldOffset(f), value);
    }

    private static Object[] resolveParams(JsonElement params, Class<?>[] types, ClassLoader loader)
            throws Exception {
        if (params == null || params.isJsonNull()) {
            return new Object[0];
        }
        if (params.isJsonArray()) {
            JsonArray arr = params.getAsJsonArray();
            Object[] out = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                out[i] = coerce(arr.get(i), types[i]);
            }
            return out;
        }
        JsonObject p = params.getAsJsonObject();
        String holderName = p.get("class").getAsString().replace('/', '.');
        if (p.has("field")) {
            Class<?> holder = Class.forName(holderName, true, loader);
            Object proxy = holder.getField(p.get("field").getAsString()).get(null);
            Method getParameter = proxy.getClass().getMethod("getParameter", int.class);
            Object[] out = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                out[i] = getParameter.invoke(proxy, i);
            }
            return out;
        }
        if (p.has("method")) {
            Class<?> holder = Class.forName(holderName, true, loader);
            Method m = holder.getDeclaredMethod(p.get("method").getAsString(), int.class, Class.class);
            m.setAccessible(true);
            Object[] out = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                out[i] = m.invoke(null, i, types[i]);
            }
            return out;
        }
        return new Object[0];
    }

    private static Object coerce(JsonElement el, Class<?> type) {
        if (el == null || el.isJsonNull()) return null;
        if (type == int.class) return el.getAsInt();
        if (type == boolean.class) return el.getAsBoolean();
        if (type == long.class) return el.getAsLong();
        if (type == double.class) return el.getAsDouble();
        if (type == float.class) return el.getAsFloat();
        if (type == short.class) return el.getAsShort();
        if (type == byte.class) return el.getAsByte();
        if (type == char.class) return (char) el.getAsInt();
        if (type == String.class) return el.getAsString();
        if (type.isEnum()) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object v = Enum.valueOf((Class) type, el.getAsString());
            return v;
        }
        return el.getAsString();
    }

    private static Class<?>[] parseDescriptor(String desc, ClassLoader loader) throws Exception {
        String inner = desc.substring(desc.indexOf('(') + 1, desc.lastIndexOf(')'));
        List<Class<?>> types = new ArrayList<>();
        int i = 0;
        while (i < inner.length()) {
            char c = inner.charAt(i);
            switch (c) {
                case 'I': types.add(int.class); i++; break;
                case 'Z': types.add(boolean.class); i++; break;
                case 'B': types.add(byte.class); i++; break;
                case 'S': types.add(short.class); i++; break;
                case 'C': types.add(char.class); i++; break;
                case 'J': types.add(long.class); i++; break;
                case 'F': types.add(float.class); i++; break;
                case 'D': types.add(double.class); i++; break;
                case 'V': i++; break;
                case 'L': {
                    int end = inner.indexOf(';', i);
                    String cls = inner.substring(i + 1, end).replace('/', '.');
                    types.add(Class.forName(cls, false, loader));
                    i = end + 1;
                    break;
                }
                default:
                    throw new IllegalArgumentException("unsupported descriptor '" + c + "' in " + desc);
            }
        }
        return types.toArray(new Class<?>[0]);
    }

    private static int valuesLength(Class<?> enumCls) throws Exception {
        Field f = enumCls.getDeclaredField("$VALUES");
        long offset = UNSAFE.staticFieldOffset(f);
        Object base = UNSAFE.staticFieldBase(f);
        Object[] values = (Object[]) UNSAFE.getObject(base, offset);
        return values.length;
    }

    private static void appendValues(Class<?> enumCls, Object instance) throws Exception {
        Field f = enumCls.getDeclaredField("$VALUES");
        long offset = UNSAFE.staticFieldOffset(f);
        Object base = UNSAFE.staticFieldBase(f);
        Object[] old = (Object[]) UNSAFE.getObject(base, offset);
        Object[] next = Arrays.copyOf(old, old.length + 1);
        next[old.length] = instance;
        UNSAFE.putObject(base, offset, next);
    }
}
