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
package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** Holder returned by {@link DeferredRegister}. The value is filled in when the queue is flushed inside vanilla's registry bootstrap window. */
public class DeferredHolder<R, T extends R> implements Supplier<T>, net.minecraft.core.Holder<T> {

    private final ResourceKey<R> key;
    private volatile T value;

    public DeferredHolder(ResourceKey<R> key) {
        this.key = key;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static DeferredHolder create(ResourceKey registryKey, ResourceLocation id) {
        return new DeferredHolder(ResourceKey.create(registryKey, id));
    }

    /** NeoForge 1.21.1 overload: wraps an element key directly (its {@code registryKey()} names the registry). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<T> key) {
        return (DeferredHolder<R, T>) (DeferredHolder) new DeferredHolder(key);
    }

    private static final ThreadLocal<Boolean> FLUSHING = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Integer> NULL_LOGGED = ThreadLocal.withInitial(() -> 0);
    /** registrate rows whose value was never materialised because the entry class initialised late. */
    private static final java.util.Set<DeferredHolder<?, ?>> LATE_ATTEMPTED =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static final ThreadLocal<Boolean> LATE_BINDING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    public T get() {
        T v = value;
        if (v == null) {
            v = resolveFromRegistry();
            if (v == null && !LATE_BINDING.get()) {
                v = lateBindRegistrate();
            }
            if (v == null && !FLUSHING.get()) {
                // The holder was created by a mod class that initialised after our last flush (very common for registrate/DeferredRegister mods that only load when a creative tab generator touches them).
                FLUSHING.set(Boolean.TRUE);
                try {
                    DeferredRegister.flushAll();
                } catch (Throwable ignored) {
                } finally {
                    FLUSHING.set(Boolean.FALSE);
                }
                v = resolveFromRegistry();
            }
            if (v != null) {
                value = v;
            } else if (Boolean.getBoolean("puzzle.debug.creative") && NULL_LOGGED.get() < 40) {
                NULL_LOGGED.set(NULL_LOGGED.get() + 1);
                System.out.println("[Puzzle] holder still null: "
                        + key.registryKey().location() + " / " + key.location());
            }
        }
        return v;
    }

    /** registrate builds its {@code Registration} objects in mod constructors but registers them when its own {@code RegisterEvent} listener fires. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private T lateBindRegistrate() {
        if (!getClass().getName().startsWith("com.tterrag.registrate")) {
            return null;
        }
        if (LATE_BINDING.get()) {
            // Re-entrant replay: a registrate row is being materialised and touched a sibling from another row. Replaying that row mid-flight aborts both, so leave it for the next outer attempt.
            LATE_ATTEMPTED.remove(this);
            return null;
        }
        if (!LATE_ATTEMPTED.add(this)) {
            return null;
        }
        LATE_BINDING.set(Boolean.TRUE);
        try {
            Object owner = null;
            for (Class<?> type = getClass(); type != null && owner == null; type = type.getSuperclass()) {
                try {
                    java.lang.reflect.Field field = type.getDeclaredField("owner");
                    field.setAccessible(true);
                    owner = field.get(this);
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (owner == null) {
                return null;
            }
            Object table = null;
            for (Class<?> type = owner.getClass(); type != null && table == null; type = type.getSuperclass()) {
                try {
                    java.lang.reflect.Field field = type.getDeclaredField("registrations");
                    field.setAccessible(true);
                    table = field.get(owner);
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (!(table instanceof com.google.common.collect.Table<?, ?, ?> registrations)) {
                return null;
            }
            for (Object row : registrations.values()) {
                Object registration = row;
                java.lang.reflect.Method delegateMethod = registration.getClass().getMethod("getDelegate");
                delegateMethod.setAccessible(true);
                Object delegate = delegateMethod.invoke(registration);
                if (delegate != this) {
                    continue;
                }
                java.lang.reflect.Method typeMethod = registration.getClass().getMethod("getType");
                typeMethod.setAccessible(true);
                net.minecraft.resources.ResourceKey registryKey =
                        (net.minecraft.resources.ResourceKey) typeMethod.invoke(registration);
                net.minecraft.core.Registry registry = (net.minecraft.core.Registry)
                        net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(registryKey);
                if (registry != null && !registry.containsKey(getKey().location())) {
                    java.lang.reflect.Method nameMethod = registration.getClass().getMethod("getName");
                    nameMethod.setAccessible(true);
                    net.minecraft.resources.ResourceLocation name = (net.minecraft.resources.ResourceLocation)
                            nameMethod.invoke(registration);
                    net.neoforged.neoforge.registries.RegisterEvent event =
                            new net.neoforged.neoforge.registries.RegisterEvent(registryKey, registry);
                    // Registration is a package-private inner class, so reflection needs the class's own lookup (a reflective setAccessible call is rejected).
                    java.lang.invoke.MethodHandle register = java.lang.invoke.MethodHandles
                            .privateLookupIn(registration.getClass(), java.lang.invoke.MethodHandles.lookup())
                            .findVirtual(registration.getClass(), "register",
                                    java.lang.invoke.MethodType.methodType(void.class,
                                            net.neoforged.neoforge.registries.RegisterEvent.class));
                    register.invoke(registration, event);
                    T v = resolveFromRegistry();
                    if (v != null) {
                        value = v;
                        if (Boolean.getBoolean("puzzle.debug.creative")) {
                            System.out.println("[Puzzle] late registration: " + registryKey.location()
                                    + " / " + name);
                        }
                    }
                    return v;
                }
                return null;
            }
        } catch (Throwable failure) {
            // A creator that needs a sibling entry which is not registered yet fails with an NPE; allow a later attempt once that sibling has been filled in.
            LATE_ATTEMPTED.remove(this);
            if (Boolean.getBoolean("puzzle.debug.creative")) {
                System.out.println("[Puzzle] late registration failed ("
                        + getKey().location() + "): " + failure);
                StackTraceElement[] trace = failure.getStackTrace();
                for (int i = 0; i < Math.min(6, trace.length); i++) {
                    System.out.println("    at " + trace[i]);
                }
            }
        } finally {
            LATE_BINDING.set(Boolean.FALSE);
        }
        return null;
    }

    /** Entries registered through the {@code RegisterEvent} path (not through {@link DeferredRegister#flushAll()}) never reach {@link #setValue}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private T resolveFromRegistry() {
        try {
            ResourceKey<? extends net.minecraft.core.Registry<?>> registryKey = key.registryKey();
            net.minecraft.core.Registry registry =
                    net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(
                            (ResourceKey) registryKey);
            if (registry == null) {
                registry = net.neoforged.neoforge.registries.NeoForgeRegistries.byId(
                        key.registryKey().location());
            }
            if (registry == null) {
                return null;
            }
            if (!registry.containsKey(key.location())) {
                if (Boolean.getBoolean("puzzle.debug.registry")) {
                    System.out.println("[Puzzle] holder unresolved: " + key.registryKey().location() + " / " + key.location());
                }
                return null;
            }
            return (T) registry.get(key.location());
        } catch (Throwable ignored) {
            return null;
        }
    }

    public ResourceKey<R> getKey() {
        return key;
    }

    public ResourceLocation getId() {
        return key.location();
    }

    public boolean isPresent() {
        return get() != null;
    }

    @Override
    public T value() {
        return get();
    }

    @Override
    public boolean isBound() {
        return get() != null;
    }

    @Override
    public net.minecraft.core.Holder.Kind kind() {
        return net.minecraft.core.Holder.Kind.REFERENCE;
    }

    @Override
    public boolean is(net.minecraft.resources.ResourceLocation location) {
        return key.location().equals(location);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean is(ResourceKey<T> other) {
        return key.equals(other);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean is(java.util.function.Predicate<ResourceKey<T>> predicate) {
        return predicate.test((ResourceKey<T>) (ResourceKey<?>) key);
    }

    @Override
    public boolean is(net.minecraft.tags.TagKey<T> tag) {
        return false;
    }

    @Override
    public boolean is(net.minecraft.core.Holder<T> other) {
        return other == this;
    }

    @Override
    public java.util.stream.Stream<net.minecraft.tags.TagKey<T>> tags() {
        return java.util.stream.Stream.empty();
    }

    @Override
    @SuppressWarnings("unchecked")
    public com.mojang.datafixers.util.Either<ResourceKey<T>, T> unwrap() {
        return com.mojang.datafixers.util.Either.left((ResourceKey<T>) (ResourceKey<?>) key);
    }

    @Override
    public boolean canSerializeIn(net.minecraft.core.HolderOwner<T> owner) {
        return value != null;
    }

    @Override
    public java.util.Optional<ResourceKey<T>> unwrapKey() {
        return java.util.Optional.of(ResourceKey.create(
                (ResourceKey<net.minecraft.core.Registry<T>>) (ResourceKey<?>) key, key.location()));
    }

    void setValue(T value) {
        this.value = value;
    }
}
