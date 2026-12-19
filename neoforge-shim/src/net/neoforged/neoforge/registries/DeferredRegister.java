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

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Minimal DeferredRegister. Entries are queued and flushed at the head of {@code BuiltInRegistries.bootStrap()} (see RegistryBootstrapMixin), while registries are writable. */
public class DeferredRegister<T> {

    private static final List<Pending> PENDING = new ArrayList<>();

    private final Supplier<Registry<T>> registry;
    private final ResourceKey<Registry<T>> registryKey;
    private final String modid;

    @SuppressWarnings("unchecked")
    public DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        this(() -> (Registry<T>) lookup(registryKey.location()),
                (ResourceKey<Registry<T>>) (ResourceKey<?>) registryKey, modid);
    }

    private static Registry<?> lookup(net.minecraft.resources.ResourceLocation location) {
        Registry<?> registry = (Registry<?>) BuiltInRegistries.REGISTRY.get(location);
        if (registry == null) {
            registry = net.neoforged.neoforge.registries.NeoForgeRegistries.byId(location);
        }
        return registry;
    }

    protected DeferredRegister(Supplier<Registry<T>> registry, ResourceKey<Registry<T>> registryKey, String modid) {
        this.registry = registry;
        this.registryKey = registryKey;
        this.modid = modid;
    }

    public net.minecraft.tags.TagKey<T> createTagKey(ResourceLocation id) {
        return net.minecraft.tags.TagKey.create(registryKey, id);
    }

    public String getNamespace() {
        return modid;
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return registryKey;
    }

    @SuppressWarnings("unchecked")
    public static <T> DeferredRegister<T> create(net.minecraft.resources.ResourceKey<? extends Registry<T>> key,
                                                 String modid) {
        java.util.function.Supplier<Registry<T>> supplier = () -> {
            Registry<T> resolved = (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
            if (resolved == null) {
                resolved = (Registry<T>) NeoForgeRegistries.byId(key.location());
            }
            return resolved;
        };
        return new DeferredRegister<>(supplier, (ResourceKey<Registry<T>>) (ResourceKey<?>) key, modid);
    }

    @SuppressWarnings("unchecked")
    public static <T> DeferredRegister<T> create(Registry<T> registry, String modid) {
        return new DeferredRegister<>(() -> registry,
                (ResourceKey<Registry<T>>) (ResourceKey<?>) registry.key(), modid);
    }

    @SuppressWarnings("unchecked")
    public static <T> DeferredRegister<T> create(net.minecraft.resources.ResourceLocation location, String modid) {
        return create((net.minecraft.resources.ResourceKey<? extends Registry<T>>) (net.minecraft.resources.ResourceKey<?>)
                net.minecraft.resources.ResourceKey.createRegistryKey(location), modid);
    }

    @SuppressWarnings("unchecked")
    public Registry<T> makeRegistry(java.util.function.Consumer<RegistryBuilder<T>> consumer) {
        RegistryBuilder<T> builder = new RegistryBuilder<>(registryKey);
        consumer.accept(builder);
        Registry<T> existing = (Registry<T>) BuiltInRegistries.REGISTRY.get(registryKey.location());
        if (existing != null) {
            return existing;
        }
        System.out.println("[Puzzle] makeRegistry creating new registry " + registryKey.location());
        StackTraceElement[] stack = Thread.currentThread().getStackTrace();
        for (int i = 1; i < Math.min(stack.length, 8); i++) {
            System.out.println("    at " + stack[i]);
        }
        Registry<T> registry = new net.minecraft.core.MappedRegistry<>(registryKey,
                com.mojang.serialization.Lifecycle.stable(), false);
        try {
            Registry.register((Registry) BuiltInRegistries.REGISTRY, registryKey.location(), registry);
        } catch (IllegalStateException frozen) {
            System.out.println("[Puzzle] root registry frozen; using standalone registry "
                    + registryKey.location());
        }
        return registry;
    }

    public static Items createItems(String modid) {
        return new Items(modid);
    }

    public static Blocks createBlocks(String modid) {
        return new Blocks(modid);
    }

    protected <H extends DeferredHolder<T, I>, I extends T> H register(
            String name, Supplier<? extends I> supplier, java.util.function.Function<ResourceKey<T>, H> factory) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modid, name);
        if (flushedOnce && Boolean.getBoolean("puzzle.debug.registry")) {
            System.out.println("[Puzzle] late registration " + modid + ":" + id
                    + " into " + registryKey.location());
        }
        H holder = factory.apply(ResourceKey.create(registryKey, id));
        @SuppressWarnings("unchecked")
        Supplier<Registry<?>> rawRegistry = (Supplier<Registry<?>>) (Supplier<?>) registry;
        PENDING.add(new Pending(rawRegistry, id, supplier, holder));
        track(holder);
        return holder;
    }

    // NeoForge 1.21.1 stores entries as a holder -> supplier map; mods @Shadow this field.
    private final java.util.Map<DeferredHolder<T, ? extends T>, java.util.function.Supplier<? extends T>> entries =
            new java.util.LinkedHashMap<>();

    // Legacy alias map kept for mod mixins that @Shadow it (NeoForge 1.21.1 still declares it).
    private final java.util.Map<net.minecraft.resources.ResourceLocation, net.minecraft.resources.ResourceLocation> aliases =
            new java.util.LinkedHashMap<>();

    /** Written by mod mixins that hook the first RegisterEvent. */
    private boolean seenRegisterEvent;

    private void track(DeferredHolder<T, ? extends T> holder) {
        entries.put(holder, holder);
    }

    /** All holders created through this register, in registration order. */
    public java.util.Collection<DeferredHolder<T, ? extends T>> getEntries() {
        if (Boolean.getBoolean("puzzle.debug.registry")) {
            System.out.println("[Puzzle] getEntries " + modid + " " + registryKey.location()
                    + " -> " + entries.size());
        }
        return entries.keySet();
    }

    public Supplier<Registry<T>> getRegistry() {
        return registry;
    }

    public void addAlias(net.minecraft.resources.ResourceLocation alias,
                         net.minecraft.resources.ResourceLocation target) {
    }

    public void addAlias(net.minecraft.resources.ResourceKey<T> alias,
                         net.minecraft.resources.ResourceKey<T> target) {
    }

    public void register(net.neoforged.bus.api.IEventBus bus) {
        // Registrations are flushed centrally by flushAll().
    }

    /** Register this DeferredRegister's entries on the given registration event. */
    public void addEntries(RegisterEvent event) {
        // Entries are already queued; flushAll() registers them centrally.
    }

    protected <I extends T> DeferredHolder<T, I> createHolder(
            ResourceKey<? extends Registry<T>> key, ResourceLocation id) {
        return new DeferredHolder<>(ResourceKey.create(key, id));
    }

    public <I extends T> DeferredHolder<T, I> register(ResourceLocation id,
                                                      java.util.function.Function<ResourceLocation, ? extends I> factory) {
        I value = factory.apply(id);
        DeferredHolder<T, I> holder = createHolder(registryKey, id);
        @SuppressWarnings("unchecked")
        Supplier<Registry<?>> rawRegistry = (Supplier<Registry<?>>) (Supplier<?>) registry;
        PENDING.add(new Pending(rawRegistry, id, () -> value, holder));
        track(holder);
        return holder;
    }

    public DeferredHolder<T, T> register(String name, Supplier<? extends T> supplier) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modid, name);
        DeferredHolder<T, T> holder = createHolder(registryKey, id);
        @SuppressWarnings("unchecked")
        Supplier<Registry<?>> rawRegistry = (Supplier<Registry<?>>) (Supplier<?>) registry;
        PENDING.add(new Pending(rawRegistry, id, supplier, holder));
        track(holder);
        return holder;
    }

    public <I extends T> DeferredHolder<T, I> register(String name,
                                                       java.util.function.Function<ResourceLocation, ? extends I> factory) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modid, name);
        ResourceKey<T> key = ResourceKey.create(registryKey, id);
        I value = factory.apply(id);
        DeferredHolder<T, I> holder = createHolder(registryKey, id);
        @SuppressWarnings("unchecked")
        Supplier<Registry<?>> rawRegistry = (Supplier<Registry<?>>) (Supplier<?>) registry;
        PENDING.add(new Pending(rawRegistry, id, () -> value, holder));
        track(holder);
        return holder;
    }

    /** Registers everything queued so far. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final java.util.List<Pending> DEFERRED = new java.util.ArrayList<>();
    private static volatile boolean flushedOnce;

    /** Some mods hand us a registry proxy (e.g. Changed's ForgeRegistry); unwrap to the real one. */
    private static Registry<?> writable(Registry<?> registry) {
        if (registry instanceof net.minecraft.core.WritableRegistry<?>) {
            return registry;
        }
        for (Class<?> type = registry.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (!net.minecraft.core.Registry.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object inner = field.get(registry);
                    if (inner instanceof net.minecraft.core.Registry<?> candidate) {
                        return candidate;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return registry;
    }

    public static synchronized void flushAll() {
        if (PENDING.isEmpty()) {
            return;
        }
        java.util.List<Pending> retry = new ArrayList<>(DEFERRED);
        DEFERRED.clear();
        retry.addAll(PENDING);
        PENDING.clear();
        java.util.List<Pending> failed = new ArrayList<>();
        java.util.Map<Pending, Throwable> lastFailure = new java.util.IdentityHashMap<>();
        for (int pass = 0; pass < 4 && !retry.isEmpty(); pass++) {
            failed.clear();
            for (Pending pending : retry) {
                try {
                    Registry<?> target = (Registry<?>) pending.registry().get();
                    if (target == null) {
                        DEFERRED.add(pending);
                        continue;
                    }
                    Object value = pending.supplier().get();
                    Object existing = registerOnce(writable(target), pending.id(), value);
                    ((DeferredHolder) pending.holder()).setValue(existing != null ? existing : value);
                    if (existing == null) {
                        System.out.println("[Puzzle] registered " + pending.id());
                    }
                } catch (Throwable failure) {
                    lastFailure.put(pending, failure);
                    failed.add(pending);
                }
            }
            retry = new ArrayList<>(failed);
        }
        for (Pending pending : retry) {
            Throwable primaryCause = lastFailure.get(pending);
            while (primaryCause != null && primaryCause.getCause() != null) {
                primaryCause = primaryCause.getCause();
            }
            System.out.println("[Puzzle] registration failed for " + pending.id() + ": " + primaryCause);
            if (Boolean.getBoolean("puzzle.debug.registry")) {
                Throwable cause = lastFailure.get(pending);
                System.out.println("[Puzzle] registration failure detail: " + pending.id()
                        + " -> " + cause + " via " + pending.supplier());
                Throwable root = cause;
                while (root != null && root.getCause() != null) {
                    root = root.getCause();
                }
                System.out.println("[Puzzle] registration failure root: " + root);
                if (cause != null) {
                    StackTraceElement[] trace = cause.getStackTrace();
                    for (int i = 0; i < Math.min(4, trace.length); i++) {
                        System.out.println("[Puzzle]   at " + trace[i]);
                    }
                }
            }
        }
        flushedOnce = true;
        // Entries queued while flushing (e.g. a block registering its own block item) are drained here so mods that register lazily still end up in the real registry.
        for (int extra = 0; extra < 3 && !PENDING.isEmpty(); extra++) {
            java.util.List<Pending> batch = new ArrayList<>(PENDING);
            PENDING.clear();
            for (Pending pending : batch) {
                try {
                    Registry<?> target = (Registry<?>) pending.registry().get();
                    if (target == null) {
                        continue;
                    }
                    Object value = pending.supplier().get();
                    Object existing = registerOnce(writable(target), pending.id(), value);
                    ((DeferredHolder) pending.holder()).setValue(existing != null ? existing : value);
                    if (existing == null) {
                        System.out.println("[Puzzle] registered (late) " + pending.id());
                    }
                } catch (Throwable failure) {
                    System.out.println("[Puzzle] late registration failed for " + pending.id());
                }
            }
        }
        if (!DEFERRED.isEmpty()) {
            System.out.println("[Puzzle] deferred " + DEFERRED.size()
                    + " registration(s) for registries that do not exist yet");
        }
    }

    /** Registers once: a repeated key (two replay passes, or a mod double-registering) keeps the first value. */
    private static Object registerOnce(Registry<?> target, ResourceLocation id, Object value) {
        try {
            if (target.containsKey(id)) {
                return target.get(id);
            }
        } catch (Throwable ignored) {
        }
        Registry.register((Registry) target, id, value);
        dev.puzzle.compat.RegistryCallbackCompat.notifyAdd((Registry) target, value);
        return null;
    }

    private record Pending(Supplier<Registry<?>> registry, ResourceLocation id,
                           Supplier<?> supplier, DeferredHolder<?, ?> holder) {
    }

    public static final class Items extends DeferredRegister<Item> {

        private Items(String modid) {
            super(() -> BuiltInRegistries.ITEM, Registries.ITEM, modid);
        }

        @Override
        public DeferredItem<Item> register(String name, Supplier<? extends Item> supplier) {
            return register(name, supplier, DeferredItem::new);
        }

        public void register(net.neoforged.bus.api.IEventBus bus) {
        }

        public DeferredItem<Item> registerSimpleItem(String name,
                net.minecraft.world.item.Item.Properties properties) {
            return register(name, () -> new Item(properties));
        }

        public DeferredItem<Item> registerSimpleBlockItem(
                net.minecraft.core.Holder<net.minecraft.world.level.block.Block> block) {
            net.minecraft.resources.ResourceLocation id = block.unwrapKey().orElseThrow().location();
            return register(id.getPath(),
                    () -> new net.minecraft.world.item.BlockItem(block.value(),
                            new net.minecraft.world.item.Item.Properties()),
                    DeferredItem::new);
        }

        public DeferredItem<net.minecraft.world.item.BlockItem> registerSimpleBlockItem(String name,
                Supplier<? extends net.minecraft.world.level.block.Block> block) {
            return register(name,
                    () -> new net.minecraft.world.item.BlockItem(block.get(),
                            new net.minecraft.world.item.Item.Properties()),
                    DeferredItem::new);
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Supplier<? extends I> supplier) {
            return register(name, supplier, DeferredItem::new);
        }

        /** NeoForge overload taking a factory for the item properties. */
        public <I extends Item> DeferredItem<I> registerItem(String name,
                java.util.function.Function<net.minecraft.world.item.Item.Properties, ? extends I> factory) {
            return register(name,
                    () -> factory.apply(new net.minecraft.world.item.Item.Properties()),
                    DeferredItem::new);
        }
    }

    public static final class Blocks extends DeferredRegister<Block> {

        private Blocks(String modid) {
            super(() -> BuiltInRegistries.BLOCK, Registries.BLOCK, modid);
        }

        @Override
        public DeferredBlock<Block> register(String name, Supplier<? extends Block> supplier) {
            return register(name, supplier, DeferredBlock::new);
        }

        public void register(net.neoforged.bus.api.IEventBus bus) {
        }

        public <I extends Block> DeferredBlock<I> registerBlock(String name, Supplier<? extends I> supplier) {
            return register(name, supplier, DeferredBlock::new);
        }
    }

    public static DataComponents createDataComponents(
            net.minecraft.resources.ResourceKey<? extends Registry<?>> registryKey, String modid) {
        return new DataComponents(modid);
    }

    public static DataComponents createDataComponents(String modid) {
        return new DataComponents(modid);
    }

    /** NeoForge's strongly typed DeferredRegister for data component types. Mods subclass this. */
    public static class DataComponents extends DeferredRegister<net.minecraft.core.component.DataComponentType<?>> {

        @SuppressWarnings("unchecked")
        public <T> DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<T>>
                registerComponentType(String name,
                        java.util.function.UnaryOperator<net.minecraft.core.component.DataComponentType.Builder<T>> op) {
            return (DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<T>>)
                    (DeferredHolder<?, ?>) register(name,
                            () -> op.apply(net.minecraft.core.component.DataComponentType.builder()).build());
        }

        protected DataComponents(net.minecraft.resources.ResourceKey<? extends Registry<net.minecraft.core.component.DataComponentType<?>>> registryKey, String modid) {
            super(() -> net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE,
                    net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, modid);
        }

        protected DataComponents(String modid) {
            this(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, modid);
        }
    }
}
