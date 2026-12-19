/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Reflection-only helper so the bridge can load outside the game class loader. */
public final class LateRegistryBridge {

    private LateRegistryBridge() {
    }

    @SuppressWarnings("unchecked")
    private static final Map<Object, Object> SAVED_INTRUSIVE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static final ConcurrentHashMap<Class<?>, ConcurrentHashMap<String, Field>> FIELD_CACHE =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, ConcurrentHashMap<String, Field>> PUBLIC_FIELD_CACHE =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<ClassLoader, ConcurrentHashMap<String, Class<?>>> CLASS_CACHE =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<MethodKey, java.lang.reflect.Method> METHOD_CACHE =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<MethodKey, java.lang.reflect.Method> DECLARED_METHOD_CACHE =
            new ConcurrentHashMap<>();

    private record MethodKey(Class<?> owner, String name, java.util.List<Class<?>> params) {
    }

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
                Object id = method(key.getClass(), "location").invoke(key);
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
                    method(toId.getClass(), "put", Object.class, int.class)
                            .invoke(toId, value, ((java.util.List<?>) byId).size() - 1);
                } catch (ReflectiveOperationException ignored) {
                }
                return intrusive;
            }
            ClassLoader loader = type.getClassLoader();
            Class<?> referenceType = loadClass("net.minecraft.core.Holder$Reference$Type", false, loader);
            Object standAlone = Enum.valueOf((Class<Enum>) referenceType, "STAND_ALONE");
            Class<?> reference = loadClass("net.minecraft.core.Holder$Reference", false, loader);
            Constructor<?> ctor = reference.getDeclaredConstructor(referenceType,
                    loadClass("net.minecraft.core.HolderOwner", false, loader),
                    loadClass("net.minecraft.resources.ResourceKey", false, loader),
                    Object.class);
            ctor.setAccessible(true);
            Object owner = method(type, "asLookup").invoke(registry);
            Object ref = ctor.newInstance(standAlone, owner, key, value);
            Object id = method(key.getClass(), "location").invoke(key);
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
                method(toId.getClass(), "put", Object.class, int.class)
                        .invoke(toId, value, ((java.util.List<?>) byId).size() - 1);
            } catch (ReflectiveOperationException ignored) {
            }
            return ref;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] late registration failed: " + failure);
            return null;
        }
    }


    /** Items and blocks capture their registry holder in the constructor (before they are registered), so the registry must promote that intrusive holder instead of creating a new stand-alone one:… */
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
            Class<?> reference = loadClass("net.minecraft.core.Holder$Reference", false,
                    type.getClassLoader());
            java.lang.reflect.Method bindKey = declaredMethod(reference, "bindKey",
                    loadClass("net.minecraft.resources.ResourceKey", false, type.getClassLoader()));
            bindKey.invoke(holder, key);
            return holder;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Frozen-registry fallback for mods that construct blocks/items from a late initialiser. */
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
            Class<?> reference = loadClass("net.minecraft.core.Holder$Reference", false, loader);
            Object lookup = method(type, "asLookup").invoke(registry);
            Object holder = method(reference, "createIntrusive",
                    loadClass("net.minecraft.core.HolderOwner", false, loader), Object.class)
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
            java.lang.reflect.Method isBound = method(holder.getClass(), "isBound");
            if (Boolean.TRUE.equals(isBound.invoke(holder))) {
                return;
            }
            Class<?> reference = loadClass("net.minecraft.core.Holder$Reference", false,
                    holder.getClass().getClassLoader());
            java.lang.reflect.Method bind = declaredMethod(reference, "bindValue", Object.class);
            bind.invoke(holder, value);
        } catch (Throwable ignored) {
        }
    }

    /** Compatible replacement for {@code Registry.register(Registry, String, T)}. */
    public static Object registerString(Object registry, String name, Object value) {
        try {
            ClassLoader loader = registry.getClass().getClassLoader();
            Class<?> locationClass = loadClass("net.minecraft.resources.ResourceLocation", false, loader);
            Object id = value != null && locationClass.isInstance(value) ? value : null;
            Object registryKey = method(registry.getClass(), "key").invoke(registry);
            if (id == null) {
                Object registryLocation = method(registryKey.getClass(), "location").invoke(registryKey);
                String namespace = (String) method(registryLocation.getClass(), "getNamespace").invoke(registryLocation);
                if (name.indexOf(':') >= 0) {
                    // Mods sometimes pass a fully qualified id here; NeoForge parses those as-is.
                    id = method(locationClass, "parse", String.class).invoke(null, name);
                } else {
                    id = method(locationClass, "fromNamespaceAndPath", String.class, String.class)
                            .invoke(null, namespace, name);
                }
            }
            Class<?> keyClass = loadClass("net.minecraft.resources.ResourceKey", false, loader);
            Object key = method(keyClass, "create", registryKey.getClass(), locationClass)
                    .invoke(null, registryKey, id);
            if (field(registry.getClass(), "frozen").getBoolean(registry)) {
                late(registry, key, value);
            } else {
                Class<?> infoClass = loadClass("net.minecraft.core.RegistrationInfo", false, loader);
                Object info = publicField(infoClass, "BUILT_IN").get(null);
                method(registry.getClass(), "register", keyClass, Object.class, infoClass)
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

    private static Class<?> loadClass(String name, boolean initialize, ClassLoader loader) throws ClassNotFoundException {
        if (loader == null || initialize) {
            return Class.forName(name, initialize, loader);
        }
        ConcurrentHashMap<String, Class<?>> byName = CLASS_CACHE.computeIfAbsent(loader,
                key -> new ConcurrentHashMap<>());
        Class<?> found = byName.get(name);
        if (found == null) {
            found = Class.forName(name, false, loader);
            byName.put(name, found);
        }
        return found;
    }

    private static java.lang.reflect.Method method(Class<?> type, String name, Class<?>... params)
            throws NoSuchMethodException {
        MethodKey key = new MethodKey(type, name, java.util.List.of(params));
        java.lang.reflect.Method found = METHOD_CACHE.get(key);
        if (found == null) {
            found = type.getMethod(name, params);
            METHOD_CACHE.put(key, found);
        }
        return found;
    }

    private static java.lang.reflect.Method declaredMethod(Class<?> type, String name, Class<?>... params)
            throws NoSuchMethodException {
        MethodKey key = new MethodKey(type, name, java.util.List.of(params));
        java.lang.reflect.Method found = DECLARED_METHOD_CACHE.get(key);
        if (found == null) {
            found = type.getDeclaredMethod(name, params);
            found.setAccessible(true);
            DECLARED_METHOD_CACHE.put(key, found);
        }
        return found;
    }

    private static Field publicField(Class<?> type, String name) throws NoSuchFieldException {
        ConcurrentHashMap<String, Field> byName = PUBLIC_FIELD_CACHE.computeIfAbsent(type,
                key -> new ConcurrentHashMap<>());
        Field found = byName.get(name);
        if (found == null) {
            found = type.getField(name);
            byName.put(name, found);
        }
        return found;
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        ConcurrentHashMap<String, Field> byName = FIELD_CACHE.computeIfAbsent(type,
                key -> new ConcurrentHashMap<>());
        Field cached = byName.get(name);
        if (cached != null) {
            return cached;
        }
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                byName.put(name, field);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
