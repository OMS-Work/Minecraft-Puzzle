/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.boot;

import dev.puzzle.adapter.ModDescriptor;
import dev.puzzle.api.EventBus;
import dev.puzzle.api.Loader;
import dev.puzzle.api.ModInfo;
import dev.puzzle.api.Puzzle;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ModLoaderImpl implements Loader {

    private final String version;
    private final Path gameDir;
    private final List<ModDescriptor> descriptors;
    private final List<ModInfo> mods;
    private final ClassLoader classLoader;
    private final EventBus events = new EventBus();
    private final String side;
    private final java.util.Map<String, String> failures = new java.util.LinkedHashMap<>();
    private boolean summaryLogged;

    public ModLoaderImpl(String version, Path gameDir, List<ModDescriptor> descriptors,
                         ClassLoader classLoader, String side) {
        this.version = version;
        this.gameDir = gameDir;
        this.descriptors = sort(descriptors);
        this.classLoader = classLoader;
        this.side = side;
        List<ModInfo> infos = new ArrayList<>();
        int published = 0;
        for (ModDescriptor descriptor : this.descriptors) {
            if (publishLoader(descriptor)) {
                published++;
            }
            infos.add(new ModInfo(descriptor.id(), descriptor.version(), descriptor.name(),
                    descriptor.platform().id(), descriptor.jar(),
                    descriptor.entrypoints(), descriptor.depends(), descriptor.entrypointAdapters()));
        }
        this.mods = List.copyOf(infos);
        if (published > 0) {
            System.out.println("[Puzzle] mod list knows the loader of " + published + " mod(s)");
        }
    }

    /** The shim keeps the mod list UI; tell it which loader each mod came from. */
    private boolean publishLoader(ModDescriptor descriptor) {
        try {
            Class<?> modList = Class.forName("net.neoforged.fml.ModList", false, classLoader);
            modList.getMethod("setLoader", String.class, String.class)
                    .invoke(null, descriptor.id(), descriptor.platform().display());
            modList.getMethod("setVersion", String.class, String.class)
                    .invoke(null, descriptor.id(), descriptor.version());
        } catch (Throwable ignored) {
            // no shim on the class path (bare kernel run) - the list simply shows "?"
        }
        try {
            if (descriptor.platform() == dev.puzzle.adapter.Platform.FORGE) {
                Class<?> forgeModList = Class.forName("net.minecraftforge.fml.ModList", false,
                        classLoader);
                forgeModList.getMethod("primeMetadata", String.class, String.class, String.class,
                        String.class)
                        .invoke(null, descriptor.id(), descriptor.name(), descriptor.version(),
                                descriptor.description());
            }
        } catch (Throwable ignored) {
            // no Forge shim on the class path; the container falls back to its default metadata
        }
        return true;
    }

    private boolean preLaunchRan;

    /** Dispatches Fabric/Native {@code preLaunch} entrypoints before mod initialisers. */
    public void dispatchPreLaunch() {
        if (preLaunchRan) {
            return;
        }
        preLaunchRan = true;
        int dispatched = 0;
        for (ModDescriptor mod : dependencyOrdered()) {
            if (mod.platform() == dev.puzzle.adapter.Platform.FORGE
                    || mod.platform() == dev.puzzle.adapter.Platform.NEOFORGE) {
                continue;
            }
            for (String entrypoint : mod.entrypoints("preLaunch")) {
                dispatched++;
                dispatchPreLaunchEntry(mod, entrypoint);
            }
        }
        if (dispatched > 0) {
            log("preLaunch entrypoints dispatched: " + dispatched);
        }
    }

    private Object instantiateEntry(ModDescriptor mod, String kind, String entrypoint) throws Exception {
        String adapter = mod.entrypointAdapter(kind, entrypoint);
        Object container = null;
        if (adapter != null && !adapter.isBlank() && !"default".equals(adapter)) {
            container = dev.puzzle.shim.FabricLoaderShim.INSTANCE.getModContainer(mod.id()).orElse(null);
        }
        return dev.puzzle.api.Entrypoints.instantiate(entrypoint, classLoader, container, adapter);
    }

    private void dispatchPreLaunchEntry(ModDescriptor mod, String entrypoint) {
        ClassLoader previousContext = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(PlatformContextClassLoader.of(mod.platform(), classLoader));
        try {
            Object instance = instantiateEntry(mod, "preLaunch", entrypoint);
            if (instance == null) {
                log("preLaunch " + mod.id() + " (static entrypoint)");
                return;
            }
            if (instance instanceof net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint preLaunch) {
                preLaunch.onPreLaunch();
            } else if (instance instanceof dev.puzzle.api.PreLaunchEntrypoint preLaunch) {
                preLaunch.onPreLaunch();
            } else {
                recordFailure(mod.id(), "preLaunch " + entrypoint + " implements no PreLaunchEntrypoint");
                log("preLaunch " + entrypoint + " of " + mod.id() + " implements no PreLaunchEntrypoint");
                return;
            }
            log("preLaunch " + mod.id());
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            recordFailure(mod.id(), "preLaunch " + entrypoint + ": " + cause);
            log("mod " + mod.id() + " failed in preLaunch " + entrypoint + ": " + cause);
            cause.printStackTrace(System.out);
        } finally {
            Thread.currentThread().setContextClassLoader(previousContext);
        }
    }

    public void initialize() {
        log("Puzzle " + version + " | " + descriptors.size() + " mod(s) | " + side
                + " | game dir " + gameDir);
        for (ModDescriptor mod : dependencyOrdered()) {
            if (deferredForgeClient(mod)) {
                // Constructed during Minecraft.<init> instead, see initializeClient().
                continue;
            }
            logLoading(mod);
            List<String> kinds = new ArrayList<>();
            kinds.add("main");
            if (!"client".equals(side)) {
                kinds.add(side);
            }
            if ("modernfix".equals(mod.id())) {
                primeModernFixPlugin(mod);
            }
            for (String kind : kinds) {
                for (String entrypoint : mod.entrypoints(kind)) {
                    dispatch(mod, kind, entrypoint);
                }
            }
            registerSubscribers(mod);
        }
        if (!"client".equals(side)) {
            logSummary();
        }
    }

    private void recordFailure(String modId, String reason) {
        failures.putIfAbsent(modId, reason);
    }

    private void logSummary() {
        if (summaryLogged) {
            return;
        }
        summaryLogged = true;
        int total = descriptors.size();
        int failed = 0;
        for (String id : failures.keySet()) {
            if (descriptors.stream().anyMatch(mod -> mod.id().equals(id))) {
                failed++;
            }
        }
        int initialized = Math.max(0, total - failed);
        log("mod-summary discovered=" + total + " initialized=" + initialized + " failed=" + failed);
        if (!failures.isEmpty()) {
            log("mod-failures " + String.join(",", failures.keySet()));
        }
    }

    private void logLoading(ModDescriptor mod) {
        log("loading " + mod.name() + " " + mod.version() + " (" + mod.id() + ", "
                + mod.platform().display() + ")");
        for (String warning : mod.warnings()) {
            log("  warning: " + warning);
        }
    }

    /**
     * Every Forge mod on the client is constructed during {@code Minecraft.<init>} (Puzzle's
     * {@code ClientInit} hook), which is what real Forge does in
     * {@code ClientModLoader.gatherAndInitializeMods}: a Forge mod constructor may already reach for
     * {@code Minecraft.getInstance()} (coordinates/overlay/config mods do — CoordinatesDisplay NPEs
     * otherwise, because vanilla's bootstrap-only registry phase has no Minecraft instance yet).
     *
     * <p>The dedicated server keeps the registry-bootstrap-time construction: nothing there runs
     * before the game instance exists, so the early window is strictly better (registries are still
     * open, and {@code RegisterEvent}/{@code FMLCommonSetupEvent} ordering is unchanged).</p>
     */
    private boolean deferredForgeClient(ModDescriptor mod) {
        return mod.platform() == dev.puzzle.adapter.Platform.FORGE && "client".equals(side);
    }

    private boolean fabricClientInitialized;
    private boolean clientInitialized;

    public void initializeFabricClient() {
        if (!"client".equals(side) || fabricClientInitialized) {
            return;
        }
        fabricClientInitialized = true;
        for (ModDescriptor mod : dependencyOrdered()) {
            if (mod.platform() != dev.puzzle.adapter.Platform.FABRIC) {
                continue;
            }
            for (String entrypoint : mod.entrypoints("client")) {
                dispatch(mod, "client", entrypoint);
            }
        }
    }

    public void initializeClient() {
        if (!"client".equals(side) || clientInitialized) {
            return;
        }
        clientInitialized = true;
        boolean lateForge = false;
        for (ModDescriptor mod : dependencyOrdered()) {
            boolean deferred = deferredForgeClient(mod);
            if (deferred) {
                logLoading(mod);
                // Forge's mod class is the "main" entrypoint even for client-only mods; a
                // clientSideOnly mod keeps its constructor under "client" instead.
                for (String entrypoint : mod.entrypoints("main")) {
                    dispatch(mod, "main", entrypoint);
                }
            }
            if (mod.platform() != dev.puzzle.adapter.Platform.FABRIC || !fabricClientInitialized) {
                for (String entrypoint : mod.entrypoints("client")) {
                    dispatch(mod, "client", entrypoint);
                }
            }
            if (deferred) {
                registerSubscribers(mod);
                lateForge = true;
            }
        }
        if (lateForge) {
            flushLateForgeRegistrations();
        }
        logSummary();
    }

    /**
     * Forge mods built after the registry bootstrap still queue DeferredRegister entries and expect
     * a RegisterEvent; drain both so a late-constructed mod is indistinguishable from an early one.
     */
    private void flushLateForgeRegistrations() {
        try {
            Class<?> driver = Class.forName("net.minecraftforge.impl.ForgeRegisterEventDriver",
                    true, classLoader);
            driver.getMethod("fireForLateBuses").invoke(null);
        } catch (Throwable failure) {
            log("late forge register event dispatch failed: " + failure);
        }
        try {
            Class<?> deferred = Class.forName("net.neoforged.neoforge.registries.DeferredRegister",
                    true, classLoader);
            deferred.getMethod("flushAll").invoke(null);
        } catch (Throwable failure) {
            log("late forge deferred registration flush failed: " + failure);
        }
    }

    private void registerSubscribers(ModDescriptor mod) {
        if (dev.puzzle.kernel.Diag.enabled("events")) {
            System.out.println("[Puzzle] subscribers of " + mod.id() + ": " + mod.entrypoints("subscriber")
                    + " client=" + mod.entrypoints("subscriberClient"));
        }
        if (mod.platform() != dev.puzzle.adapter.Platform.NEOFORGE
                && mod.platform() != dev.puzzle.adapter.Platform.FORGE) {
            return;
        }
        java.util.List<String> names = new java.util.ArrayList<>(mod.entrypoints("subscriber"));
        if ("client".equals(side)) {
            names.addAll(mod.entrypoints("subscriberClient"));
            names.addAll(mod.entrypoints("clientSubscriber"));
        }
        if (names.isEmpty()) {
            return;
        }
        String supportClass = mod.platform() == dev.puzzle.adapter.Platform.FORGE
                ? "net.minecraftforge.impl.ForgeLoaderSupport"
                : "net.neoforged.impl.NeoForgeLoaderSupport";
        try {
            Class<?> support = Class.forName(supportClass, true, classLoader);
            support.getMethod("registerSubscribers", ClassLoader.class, String.class, java.util.List.class)
                    .invoke(null, classLoader, mod.id(), names);
        } catch (Throwable failure) {
            recordFailure(mod.id(), "subscriber registration failed: " + failure);
            System.out.println("[Puzzle] subscriber registration failed for " + mod.id() + ": " + failure);
        }
    }

    /** ModernFix's main class reads its option table from a static mixin-plugin field. */
    private void primeModernFixPlugin(ModDescriptor mod) {
        ClassLoader previousContext = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(PlatformContextClassLoader.of(mod.platform(), classLoader));
        try {
            Class<?> pluginClass = Class.forName("org.embeddedt.modernfix.core.ModernFixMixinPlugin", true,
                    classLoader);
            java.lang.reflect.Field instanceField = pluginClass.getField("instance");
            if (instanceField.get(null) == null) {
                pluginClass.getDeclaredConstructor().newInstance();
                log("primed modernfix mixin plugin");
            }
        } catch (Throwable failure) {
            Throwable cause = failure;
            while (cause instanceof java.lang.reflect.InvocationTargetException ite && ite.getCause() != null) {
                cause = ite.getCause();
            }
            log("modernfix plugin priming failed: " + cause);
            cause.printStackTrace(System.out);
        } finally {
            Thread.currentThread().setContextClassLoader(previousContext);
        }
    }

    private void dispatch(ModDescriptor mod, String kind, String entrypoint) {
        // 模组会按 TCCL 的包名判断加载器类型，入口点执行期间换成对应平台的身份包装
        ClassLoader previousContext = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(PlatformContextClassLoader.of(mod.platform(), classLoader));
        try {
            if (mod.platform() == dev.puzzle.adapter.Platform.NEOFORGE
                    || mod.platform() == dev.puzzle.adapter.Platform.FORGE) {
                String supportClass = mod.platform() == dev.puzzle.adapter.Platform.FORGE
                        ? "net.minecraftforge.impl.ForgeLoaderSupport"
                        : "net.neoforged.impl.NeoForgeLoaderSupport";
                Class<?> support = Class.forName(supportClass, true, classLoader);
                support.getMethod("instantiate", String.class, ClassLoader.class, String.class)
                        .invoke(null, entrypoint, classLoader, mod.id());
                log("initialised " + mod.id());
                return;
            }
            Object instance = instantiateEntry(mod, kind, entrypoint);
            if (instance == null) {
                // Fabric's class::staticMethod entrypoints are void hooks; the work already ran.
                log("initialised " + mod.id() + " (static entrypoint)");
                return;
            }
            long start = System.currentTimeMillis();
            if (instance instanceof dev.puzzle.api.ModInitializer initializer) {
                initializer.onInitialize();
            } else if (instance instanceof net.fabricmc.api.ModInitializer initializer) {
                initializer.onInitialize();
            } else if (instance instanceof net.fabricmc.api.DedicatedServerModInitializer initializer
                    && "server".equals(side)) {
                initializer.onInitializeServer();
            } else if (instance instanceof net.fabricmc.api.ClientModInitializer initializer
                    && "client".equals(side)) {
                initializer.onInitializeClient();
            } else {
                recordFailure(mod.id(), "entrypoint " + entrypoint + " implements no known initializer");
                log("entrypoint " + entrypoint + " implements no known initializer");
                return;
            }
            log("initialised " + mod.id() + " in " + (System.currentTimeMillis() - start) + " ms");
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            recordFailure(mod.id(), entrypoint + ": " + cause);
            log("mod " + mod.id() + " failed in " + entrypoint + ": " + cause);
            cause.printStackTrace(System.out);
        } finally {
            Thread.currentThread().setContextClassLoader(previousContext);
        }
    }

    /** Dependencies first, then id. Unknown dependencies are ignored (they may be other platforms). */
    private static List<ModDescriptor> sort(List<ModDescriptor> input) {
        List<ModDescriptor> ordered = new ArrayList<>();
        List<ModDescriptor> remaining = new ArrayList<>(input);
        remaining.sort(Comparator.comparing(ModDescriptor::id));
        while (!remaining.isEmpty()) {
            boolean progress = false;
            for (ModDescriptor mod : new ArrayList<>(remaining)) {
                boolean ready = mod.depends().keySet().stream()
                        .filter(dep -> !dep.equals("minecraft") && !dep.equals("puzzle")
                                && !dep.equals("java") && !dep.equals("fabricloader"))
                        .allMatch(dep -> ordered.stream().anyMatch(o -> o.id().equals(dep))
                                || remaining.stream().noneMatch(o -> o.id().equals(dep)));
                if (ready) {
                    ordered.add(mod);
                    remaining.remove(mod);
                    progress = true;
                }
            }
            if (!progress) {
                ordered.addAll(remaining);
                break;
            }
        }
        return ordered;
    }

    @Override
    public String version() {
        return version;
    }

    @Override
    public Path gameDir() {
        return gameDir;
    }

    /** Initialises dependencies before dependents (loader-agnostic ordering). */
    private List<ModDescriptor> dependencyOrdered() {
        java.util.Map<String, ModDescriptor> byId = new java.util.LinkedHashMap<>();
        for (ModDescriptor mod : descriptors) {
            byId.putIfAbsent(mod.id(), mod);
        }
        List<ModDescriptor> ordered = new ArrayList<>();
        java.util.Set<String> visited = new java.util.HashSet<>();
        java.util.Set<String> visiting = new java.util.HashSet<>();
        for (ModDescriptor mod : descriptors) {
            visit(mod, byId, visited, visiting, ordered);
        }
        return ordered;
    }

    private void visit(ModDescriptor mod, java.util.Map<String, ModDescriptor> byId,
                       java.util.Set<String> visited, java.util.Set<String> visiting,
                       List<ModDescriptor> ordered) {
        if (visited.contains(mod.id())) {
            return;
        }
        if (!visiting.add(mod.id())) {
            return; // dependency cycle: keep discovery order
        }
        for (String dependency : mod.depends().keySet()) {
            ModDescriptor target = byId.get(dependency);
            if (target != null) {
                visit(target, byId, visited, visiting, ordered);
            }
        }
        visiting.remove(mod.id());
        visited.add(mod.id());
        ordered.add(mod);
    }

    public List<ModInfo> mods() {
        return mods;
    }

    @Override
    public boolean isModLoaded(String id) {
        return mods.stream().anyMatch(mod -> mod.id().equals(id));
    }

    @Override
    public EventBus events() {
        return events;
    }

    @Override
    public ClassLoader gameClassLoader() {
        return classLoader;
    }

    @Override
    public void log(String message) {
        System.out.println("[Puzzle] " + message);
    }

    static {
        Puzzle.class.getName();
    }
}
