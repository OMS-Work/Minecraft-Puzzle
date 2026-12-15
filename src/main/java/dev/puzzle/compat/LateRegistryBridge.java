/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;

/** Reflection-only helper so the bridge can load outside the game class loader. */
public final class LateRegistryBridge {

    private LateRegistryBridge() {
    }

    @SuppressWarnings("unchecked")
    private static final Map<Object, Object> SAVED_INTRUSIVE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Called from {@link MappedRegistryFreezeCompat}: keep intrusive holders that the freeze drops. */
    public static void saveIntrusive(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            synchronized (SAVED_INTRUSIVE) {
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    SAVED_INTRUSIVE.put(entry.getKey(), entry.getValue());
                }
            }
        }
    }

    public static Object late(Object registry, Object key, Object value) {
        try {
            Class<?> type = registry.getClass();
            Map<?, ?> byKey = (Map<?, ?>) field(type, "byKey").get(registry);
            Object existing = byKey.get(key);
            if (existing != null) {
                return existing;
            }
            Object intrusive = takeIntrusive(registry, type, value, key);
            if (intrusive != null) {
                Object id = key.getClass().getMethod("location").invoke(key);
                ((Map<Object, Object>) field(type, "byLocation").get(registry)).put(id, intrusive);
                ((Map<Object, Object>) byKey).put(key, intrusive);
                Object byValue = field(type, "byValue").get(registry);
                if (byValue instanceof Map) {
                    ((Map<Object, Object>) byValue).put(value, intrusive);
                }
                Object byId = field(type, "byId").get(registry);
                if (byId instanceof java.util.List) {
                    ((java.util.List<Object>) byId).add(intrusive);
                }
                Object toId = field(type, "toId").get(registry);
                try {
                    toId.getClass().getMethod("put", Object.class, int.class)
                            .invoke(toId, value, ((java.util.List<?>) byId).size() - 1);
                } catch (ReflectiveOperationException ignored) {
                }
                return intrusive;
            }
            ClassLoader loader = type.getClassLoader();
            Class<?> referenceType = Class.forName("net.minecraft.core.Holder$Reference$Type", false, loader);
            Object standAlone = Enum.valueOf((Class<Enum>) referenceType, "STAND_ALONE");
            Class<?> reference = Class.forName("net.minecraft.core.Holder$Reference", false, loader);
            Constructor<?> ctor = reference.getDeclaredConstructor(referenceType,
                    Class.forName("net.minecraft.core.HolderOwner", false, loader),
                    Class.forName("net.minecraft.resources.ResourceKey", false, loader),
                    Object.class);
            ctor.setAccessible(true);
            Object owner = type.getMethod("asLookup").invoke(registry);
            Object ref = ctor.newInstance(standAlone, owner, key, value);
            Object id = key.getClass().getMethod("location").invoke(key);
            ((Map<Object, Object>) field(type, "byLocation").get(registry)).put(id, ref);
            ((Map<Object, Object>) byKey).put(key, ref);
            Object byValue = field(type, "byValue").get(registry);
            if (byValue instanceof Map) {
                ((Map<Object, Object>) byValue).put(value, ref);
            }
            Object byId = field(type, "byId").get(registry);
            if (byId instanceof java.util.List) {
                ((java.util.List<Object>) byId).add(ref);
            }
            Object toId = field(type, "toId").get(registry);
            try {
                toId.getClass().getMethod("put", Object.class, int.class)
                        .invoke(toId, value, ((java.util.List<?>) byId).size() - 1);
            } catch (ReflectiveOperationException ignored) {
            }
            return ref;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] late registration failed: " + failure);
            return null;
        }
    }


    /**
     * Items and blocks capture their registry holder in the constructor (before they are
     * registered), so the registry must promote that intrusive holder instead of creating a new
     * stand-alone one: otherwise {@code Item#builtInRegistryHolder()} keeps a null key and every
     * {@code ItemStack} encode/decode of the item throws "Trying to access unbound value".
     */
    private static Object takeIntrusive(Object registry, Class<?> type, Object value, Object key) {
        try {
            Field holdersField = field(type, "unregisteredIntrusiveHolders");
            Object raw = holdersField.get(registry);
            if (!(raw instanceof Map)) {
                return null;
            }
            Map<Object, Object> holders = (Map<Object, Object>) raw;
            Object holder = holders.remove(value);
            if (holder == null) {
                holder = SAVED_INTRUSIVE.remove(value);
            }
            if (holder == null) {
                return null;
            }
            Class<?> reference = Class.forName("net.minecraft.core.Holder$Reference", false,
                    type.getClassLoader());
            java.lang.reflect.Method bindKey = reference.getDeclaredMethod("bindKey",
                    Class.forName("net.minecraft.resources.ResourceKey", false, type.getClassLoader()));
            bindKey.setAccessible(true);
            bindKey.invoke(holder, key);
            return holder;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Frozen-registry fallback for mods that construct blocks/items from a late initialiser.
     * A stand-alone holder is returned without touching the registry's holder table, so vanilla's
     * intrusive-holder bookkeeping (and resource loading) is unaffected.
     */
    public static Object intrusive(Object registry, Object value) {
        try {
            Class<?> type = registry.getClass();
            Field holdersField = field(type, "unregisteredIntrusiveHolders");
            Map<Object, Object> holders = (Map<Object, Object>) holdersField.get(registry);
            if (holders == null) {
                if (!field(type, "frozen").getBoolean(registry)) {
                    throw new IllegalStateException("This registry can't create intrusive holders");
                }
                holders = new java.util.LinkedHashMap<>();
                holdersField.set(registry, holders);
            }
            Object existing = holders.get(value);
            if (existing != null) {
                return existing;
            }
            ClassLoader loader = type.getClassLoader();
            Class<?> reference = Class.forName("net.minecraft.core.Holder$Reference", false, loader);
            Object lookup = type.getMethod("asLookup").invoke(registry);
            Object holder = reference.getMethod("createIntrusive",
                            Class.forName("net.minecraft.core.HolderOwner", false, loader), Object.class)
                    .invoke(null, lookup, value);
            holders.put(value, holder);
            return holder;
        } catch (IllegalStateException vanilla) {
            throw vanilla;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] intrusive holder failed: " + failure);
            return null;
        }
    }

    /** Binds a registry holder to its value as soon as it is returned by register(). */
    public static void bindReference(Object holder, Object value) {
        if (holder == null || value == null) {
            return;
        }
        try {
            java.lang.reflect.Method isBound = holder.getClass().getMethod("isBound");
            if (Boolean.TRUE.equals(isBound.invoke(holder))) {
                return;
            }
            Class<?> reference = Class.forName("net.minecraft.core.Holder$Reference", false,
                    holder.getClass().getClassLoader());
            java.lang.reflect.Method bind = reference.getDeclaredMethod("bindValue", Object.class);
            bind.setAccessible(true);
            bind.invoke(holder, value);
        } catch (Throwable ignored) {
        }
    }

    /** Compatible replacement for {@code Registry.register(Registry, String, T)}. */
    public static Object registerString(Object registry, String name, Object value) {
        try {
            ClassLoader loader = registry.getClass().getClassLoader();
            Class<?> locationClass = Class.forName("net.minecraft.resources.ResourceLocation", false, loader);
            Object id = value != null && locationClass.isInstance(value) ? value : null;
            Object registryKey = registry.getClass().getMethod("key").invoke(registry);
            if (id == null) {
                Object registryLocation = registryKey.getClass().getMethod("location").invoke(registryKey);
                String namespace = (String) registryLocation.getClass().getMethod("getNamespace").invoke(registryLocation);
                if (name.indexOf(':') >= 0) {
                    // Mods sometimes pass a fully qualified id here; NeoForge parses those as-is.
                    id = locationClass.getMethod("parse", String.class).invoke(null, name);
                } else {
                    id = locationClass.getMethod("fromNamespaceAndPath", String.class, String.class)
                            .invoke(null, namespace, name);
                }
            }
            Class<?> keyClass = Class.forName("net.minecraft.resources.ResourceKey", false, loader);
            Object key = keyClass.getMethod("create", registryKey.getClass(), locationClass)
                    .invoke(null, registryKey, id);
            if (field(registry.getClass(), "frozen").getBoolean(registry)) {
                late(registry, key, value);
            } else {
                Class<?> infoClass = Class.forName("net.minecraft.core.RegistrationInfo", false, loader);
                Object info = infoClass.getField("BUILT_IN").get(null);
                registry.getClass().getMethod("register", keyClass, Object.class, infoClass)
                        .invoke(registry, key, value, info);
            }
            return value;
        } catch (Throwable failure) {
            Throwable root = failure;
            while (root instanceof java.lang.reflect.InvocationTargetException && root.getCause() != null) {
                root = root.getCause();
            }
            System.out.println("[Puzzle] string registration failed: " + root);
            if (Boolean.getBoolean("puzzle.debug.registry")) {
                root.printStackTrace(System.out);
            }
            return value;
        }
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
