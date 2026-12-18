/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixin;

import dev.puzzle.boot.GameClassLoader;
import dev.puzzle.kernel.Diag;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.net.URI;
import java.util.List;

/**
 * Starts Mixin before the game main class and hands the transformer to Puzzle's class loader.
 *
 * <p>Mixin is bootstrapped through its own service SPI: the system properties below are read in
 * {@code MixinBootstrap}'s static initialiser, so they must be set before the first Mixin class is
 * touched.</p>
 */
public final class MixinEngine {
    /** Classes whose mixin application failed; post-mixin interface grafting must not touch them. */
    private static final java.util.Set<String> MIXIN_FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void markMixinFailed(String className) {
        if (className != null) {
            MIXIN_FAILED.add(className.replace('.', '/'));
        }
    }

    public static boolean mixinFailed(String className) {
        return className != null && MIXIN_FAILED.contains(className.replace('.', '/'));
    }


    /** Names of configs successfully registered at startup (diagnostics for later pruning). */
    public static final java.util.Set<String> REGISTERED_CONFIGS = new java.util.LinkedHashSet<>();

    private MixinEngine() {
    }

    /** Config files that survived preparation; interface grafting only trusts these. */
    private static final java.util.Set<String> APPLIED_CONFIGS =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static boolean engineOn() {
        return MixinSettings.enabled();
    }

    /** True when {@code config} (a jar-relative path) was prepared successfully this run. */
    public static boolean isApplied(String config) {
        if (config == null) {
            return false;
        }
        for (String applied : APPLIED_CONFIGS) {
            if (applied.equals(config) || applied.endsWith("/" + config) || config.endsWith("/" + applied)) {
                return true;
            }
        }
        return false;
    }

    public static boolean start(GameClassLoader loader, URI container, String side, List<String> configs) {
        boolean debug = Diag.enabled("mixin");
        System.setProperty("mixin.bootstrapService", PuzzleMixinBootstrap.class.getName());
        System.setProperty("mixin.service", PuzzleMixinService.class.getName());
        System.setProperty("mixin.env.remapRefMap", "false");
        // Puzzle runs on Mojmap names and already rewrites Fabric annotations statically in
        // FabricMixinSupport. NeoForge jars sometimes declare missing or template refmaps
        // (for example ferritecore's "${refmap_target}refmap.json"); reading them at runtime can
        // only produce warnings or remap already-named selectors, so disable runtime refmaps.
        System.setProperty("mixin.env.disableRefMap", "true");
        if (System.getProperty("mixin.debug.export") == null) {
            System.setProperty("mixin.debug.export", "false");
        }
        System.setProperty("mixin.debug.verbose", "true");

        boolean client = "client".equals(side);
        PuzzleMixinService.bind(loader, container, client ? "CLIENT" : "SERVER");

        try {
            MixinBootstrap.init();
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin bootstrap failed: " + t);
            t.printStackTrace(System.out);
            return false;
        }

        // Raise the compatibility ceiling before any configuration is parsed: MixinConfig
        // validates each config's level against MAX_SUPPORTED at construction time, so raising it
        // afterwards rejects (and silently drops) every JAVA_17/JAVA_21 config.
        try {
            int feature = Runtime.version().feature();
            MixinEnvironment.CompatibilityLevel level = feature >= 21
                    ? MixinEnvironment.CompatibilityLevel.JAVA_21
                    : MixinEnvironment.CompatibilityLevel.JAVA_17;
            java.lang.reflect.Field maxSupported = MixinEnvironment.CompatibilityLevel.class
                    .getDeclaredField("MAX_SUPPORTED");
            maxSupported.setAccessible(true);
            maxSupported.set(null, level);
            if (debug) {
                System.out.println("[Puzzle] mixin MAX_SUPPORTED raised to " + level);
            }
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin MAX_SUPPORTED raise failed: " + t);
        }

        // Side must switch before registering configs: changing it afterwards rebuilds the
        // environment and silently drops configs added to the previous side (client only).
        try {
            MixinEnvironment.getDefaultEnvironment()
                    .setSide(client ? MixinEnvironment.Side.CLIENT : MixinEnvironment.Side.SERVER);
        } catch (Throwable t) {
            System.out.println("[Puzzle] could not set mixin side: " + t);
        }

        int added = 0;
        // Puzzle's own bridge config (lifecycle events) always comes first.
        try {
            Mixins.addConfiguration("puzzle.mixins.json");
            MixinEnvironment.getDefaultEnvironment().addConfiguration("puzzle.mixins.json");
            added++;
        } catch (Throwable t) {
            System.out.println("[Puzzle] internal mixin config rejected: " + t);
        }
        for (String config : configs) {
            if (config.contains("fabric-loot-api")) {
                if (debug) {
                    System.out.println("[Puzzle] skipping mixin config " + config
                            + " (loot event fires before loot tables are bound)");
                }
                continue;
            }
            try {
                Mixins.addConfiguration(config);
                MixinEnvironment.getDefaultEnvironment().addConfiguration(config);
                added++;
            } catch (Throwable t) {
                System.out.println("[Puzzle] mixin config " + config + " rejected: " + t);
                if (Boolean.getBoolean("puzzle.debug.mixin")) {
                    t.printStackTrace(System.out);
                }
            }
        }

        try {
            MixinEnvironment.init(MixinEnvironment.Phase.DEFAULT);
            if (debug) {
                System.out.println("[Puzzle] mixin phase advanced to "
                        + MixinEnvironment.getDefaultEnvironment().getPhase());
            }
            int feature = Runtime.version().feature();
            MixinEnvironment.CompatibilityLevel level = feature >= 21
                    ? MixinEnvironment.CompatibilityLevel.JAVA_21
                    : MixinEnvironment.CompatibilityLevel.JAVA_17;
            MixinEnvironment.setCompatibilityLevel(level);
            if (debug) {
                System.out.println("[Puzzle] mixin compatibility=" + level
                        + " src=" + org.spongepowered.asm.mixin.MixinEnvironment.class
                                .getProtectionDomain().getCodeSource().getLocation());
            }
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin phase advance failed: " + t);
        }
        try {
            MixinEnvironment.getDefaultEnvironment()
                    .setSide(client ? MixinEnvironment.Side.CLIENT : MixinEnvironment.Side.SERVER);
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin config refresh failed: " + t);
        }
        if (debug) {
            try {
                System.out.println("[Puzzle] mixin phase=" + MixinEnvironment.getDefaultEnvironment().getPhase()
                        + " configs=" + Mixins.getConfigs().size());
                for (var config : Mixins.getConfigs()) {
                    System.out.println("[Puzzle] mixin config loaded: " + config.getName());
                }
                System.out.println("[Puzzle] mixin env configs=" + MixinEnvironment.getDefaultEnvironment().getMixinConfigs().size()
                        + " hasPuzzle=" + MixinEnvironment.getDefaultEnvironment().getMixinConfigs().contains("puzzle.mixins.json") + " hasChanged=" + MixinEnvironment.getDefaultEnvironment().getMixinConfigs().contains("changed.mixins.json"));
                if (true) {
                }
            } catch (Throwable t) {
                System.out.println("[Puzzle] mixin diagnostics failed: " + t);
            }
        }

        java.util.Set<String> before = new java.util.HashSet<>();
        for (var config : Mixins.getConfigs()) {
            before.add(config.getName());
        }
        REGISTERED_CONFIGS.clear();
        for (var config : Mixins.getConfigs()) {
            REGISTERED_CONFIGS.add(config.getName());
        }

        String skip = System.getProperty("puzzle.mixins.skip", "");
        if (!skip.isBlank()) {
            java.util.Set<String> tokens = new java.util.HashSet<>();
            for (String token : skip.split(",")) {
                if (!token.isBlank()) {
                    tokens.add(token.trim());
                }
            }
            java.util.Iterator<org.spongepowered.asm.mixin.transformer.Config> it =
                    Mixins.getConfigs().iterator();
            int dropped = 0;
            while (it.hasNext()) {
                org.spongepowered.asm.mixin.transformer.Config config = it.next();
                boolean bad = tokens.stream().anyMatch(config.getName()::contains);
                if (bad) {
                    it.remove();
                    dropped++;
                }
            }
            if (dropped > 0) {
                System.out.println("[Puzzle] mixin configs skipped by request: " + dropped);
            }
        }
        if (Boolean.getBoolean("puzzle.debug.mixindumpcfg")) {
            try {
                java.nio.file.Path out = java.nio.file.Path.of("/tmp/mixincfg.txt");
                java.util.List<String> names = new java.util.ArrayList<>();
                for (var config : Mixins.getConfigs()) {
                    names.add(config.getName());
                }
                java.util.Collections.sort(names);
                java.nio.file.Files.write(out, names);
                System.out.println("[Puzzle] mixin config names dumped: " + names.size());
            } catch (Throwable t) {
                System.out.println("[Puzzle] mixin config dump failed: " + t);
            }
        }
        String only = System.getProperty("puzzle.mixins.only", "");
        if (!only.isBlank()) {
            java.util.Set<String> tokens = new java.util.HashSet<>();
            for (String token : only.split(",")) {
                if (!token.isBlank()) {
                    tokens.add(token.trim());
                }
            }
            java.util.Iterator<org.spongepowered.asm.mixin.transformer.Config> it =
                    Mixins.getConfigs().iterator();
            int kept = 0;
            int dropped = 0;
            while (it.hasNext()) {
                org.spongepowered.asm.mixin.transformer.Config config = it.next();
                boolean keep = config.getName().equals("puzzle.mixins.json")
                        || tokens.stream().anyMatch(config.getName()::contains);
                if (!keep) {
                    it.remove();
                    dropped++;
                } else {
                    kept++;
                }
            }
            System.out.println("[Puzzle] mixin configs restricted by request: kept=" + kept
                    + " dropped=" + dropped);
        }
        if (debug) {
            try {
                System.out.println("[Puzzle] mixin pre-transformer: envConfigs="
                        + MixinEnvironment.getDefaultEnvironment().getMixinConfigs().size()
                        + " parsedConfigs=" + Mixins.getConfigs().size()
                        + " phase=" + MixinEnvironment.getDefaultEnvironment().getPhase());
            } catch (Throwable t) {
                System.out.println("[Puzzle] mixin pre-transformer probe failed: " + t);
            }
        }
        IMixinTransformer transformer = PuzzleMixinService.createTransformer();
        if (transformer == null) {
            System.out.println("[Puzzle] Mixin did not provide a transformer");
            return false;
        }
        current = transformer;
        if (Boolean.getBoolean("puzzle.debug.mixindump")) {
            try {
                Object active = MixinEnvironment.getDefaultEnvironment().getActiveTransformer();
                System.out.println("[Puzzle] mixin transformer active=" + (active == null ? "null" : active.getClass().getName())
                        + " ours=" + transformer.getClass().getName() + " same=" + (active == transformer)
                        + " envConfigs=" + Mixins.getConfigs().size()
                        + " phase=" + MixinEnvironment.getDefaultEnvironment().getPhase());
            } catch (Throwable t) {
                System.out.println("[Puzzle] mixin dump failed: " + t);
            }
        }
        loader.setTransformer(transformer);
        try {
            // Trigger config preparation while no mixin target has been loaded yet: otherwise
            // accessor mixins (e.g. owo's Holder$Reference accessor) fail with
            // MixinTargetAlreadyLoadedException and Mixin drops every prepared config.
            Class.forName("net.minecraft.SharedConstants", false, loader);
        } catch (Throwable prepareFailure) {
            System.out.println("[Puzzle] early mixin prepare failed: " + prepareFailure);
        }
        try {
            Class.forName("com.llamalad7.mixinextras.MixinExtrasBootstrap").getMethod("init").invoke(null);
            if (debug) {
                System.out.println("[Puzzle] MixinExtras initialised");
            }
        } catch (Throwable extra) {
            if (debug) {
                System.out.println("[Puzzle] MixinExtras unavailable: " + extra);
            }
        }
        if (debug) {
            try {
                System.out.println("[Puzzle] configs after transformer=" + Mixins.getConfigs().size());
                for (var config : Mixins.getConfigs()) {
                    if (!before.contains(config.getName())) {
                        System.out.println("[Puzzle] config gained: " + config.getName());
                    }
                }
                for (String name : before) {
                    boolean present = false;
                    for (var config : Mixins.getConfigs()) {
                        if (config.getName().equals(name)) { present = true; break; }
                    }
                    if (!present) {
                        System.out.println("[Puzzle] config dropped: " + name);
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                boolean present = false;
                for (var config : Mixins.getConfigs()) {
                    if (config.getName().equals("puzzle.mixins.json")) { present = true; break; }
                }
                System.out.println("[Puzzle] configs after extras=" + Mixins.getConfigs().size()
                        + " internal=" + present + " env="
                        + System.identityHashCode(MixinEnvironment.getDefaultEnvironment()));
            } catch (Throwable ignored) {
            }
        }
        System.out.println("[Puzzle] mixin ready (" + added + " config(s), side " + side + ")");
        return true;
    }

    /**
     * Removes mixin configurations whose {@code IMixinConfigPlugin} cannot be initialised, so one
     * broken plugin does not abort selection for every remaining configuration.
     */
    private static int skipBrokenPlugins(ClassLoader loader) {
        java.util.List<String> broken = new java.util.ArrayList<>();
        int skipped = 0;
        try {
            java.lang.reflect.Method getConfigs = org.spongepowered.asm.mixin.Mixins.class.getMethod("getConfigs");
            @SuppressWarnings("unchecked")
            java.util.Collection<Object> configs = (java.util.Collection<Object>) getConfigs.invoke(null);
            java.util.List<String> envConfigs = MixinEnvironment.getDefaultEnvironment().getMixinConfigs();
            for (Object config : configs) {
                java.lang.reflect.Method get = config.getClass().getDeclaredMethod("get");
                get.setAccessible(true);
                Object mixin = get.invoke(config);
                java.lang.reflect.Field pluginField = mixin.getClass().getDeclaredField("pluginClassName");
                pluginField.setAccessible(true);
                String plugin = (String) pluginField.get(mixin);
                if (plugin == null || plugin.isEmpty()) {
                    continue;
                }
                try {
                    Class.forName(plugin, true, loader);
                } catch (Throwable t) {
                    java.lang.reflect.Method name = config.getClass().getMethod("getName");
                    String configName = (String) name.invoke(config);
                    broken.add(configName);
                    skipped++;
                    System.out.println("[Puzzle] mixin config skipped (plugin " + plugin + "): "
                            + configName + " -> " + (t instanceof ExceptionInInitializerError
                            ? String.valueOf(t.getCause()) : t));
                }
            }
            envConfigs.removeAll(broken);
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin plugin prescan failed: " + t);
        }
        return skipped;
    }

    private static volatile IMixinTransformer current;
    private static volatile boolean selectAttempted;

    /** Selection is deferred until the mod list exists (mixin plugins resolve mod containers). */
    /** Prepares configs before any game class loads, so mixins targeting vanilla are not missed. */
    public static void warmUp() {
        if (!MixinSettings.enabled()) {
            return;
        }
        try {
            ensureSelected();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] mixin warmup failed: " + failure);
        }
    }

    public static void ensureSelected() {
        if (selectAttempted) {
            return;
        }
        IMixinTransformer transformer = current;
        if (transformer == null) {
            return;
        }
        selectAttempted = true;
        try {
            java.lang.reflect.Field processorField = transformer.getClass().getDeclaredField("processor");
            processorField.setAccessible(true);
            Object processor = processorField.get(transformer);
            java.lang.reflect.Field selectedField = processor.getClass().getDeclaredField("configs");
            selectedField.setAccessible(true);
            java.util.List<?> selected = (java.util.List<?>) selectedField.get(processor);
            if (!selected.isEmpty()) {
                return;
            }
            long selectStart = System.nanoTime();
            int selectSkipped = selectConfigsIndividually(processor, MixinEnvironment.getDefaultEnvironment());
            System.out.println("[Puzzle] mixin selectConfigs took "
                    + ((System.nanoTime() - selectStart) / 1_000_000) + "ms"
                    + (selectSkipped > 0 ? " (skipped " + selectSkipped + " broken config(s))" : ""));
            prepareQuarantined(processor, (java.util.List<Object>) (java.util.List<?>) selected);
            System.out.println("[Puzzle] mixin configs selected: " + selected.size());
            // Mixin refuses to transform while the thread's current environment differs from the
            // one the configs were selected for (it is still PREINIT when we start lazily). Pin the
            // current environment to the default one so couldTransformClass() accepts the targets.
            try {
                java.lang.reflect.Field currentEnv = MixinEnvironment.class
                        .getDeclaredField("currentEnvironment");
                currentEnv.setAccessible(true);
                currentEnv.set(null, MixinEnvironment.getDefaultEnvironment());
                java.lang.reflect.Field currentPhase = MixinEnvironment.class
                        .getDeclaredField("currentPhase");
                currentPhase.setAccessible(true);
                currentPhase.set(null, MixinEnvironment.Phase.DEFAULT);
            } catch (Throwable pinFailure) {
                System.out.println("[Puzzle] mixin environment pin failed: " + pinFailure);
            }
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin config selection deferred failure: " + t
                    + (t.getCause() == null ? "" : " cause=" + t.getCause()));
            Throwable root = t.getCause();
            while (root != null && root.getCause() != null) {
                root = root.getCause();
            }
            if (root != null) {
                root.printStackTrace(System.out);
            }
        }
    }

    /**
     * Clears {@code MixinProcessor.errorState}. Mixin sets it on any single failure and then
     * refuses to transform every later class, so one broken config would silently disable the
     * whole engine. Puzzle quarantines the failing class instead and resets this flag so the
     * remaining mixins keep working.
     */
    /** The transformer currently used for class transforms (updated after a recreate). */
    public static IMixinTransformer currentTransformer() {
        return current;
    }

    /** Recreates the Mixin transformer after a poisoned processor (fresh re-entrance lock). */
    public static synchronized void recreateTransformer() {
        try {
            IMixinTransformer fresh = PuzzleMixinService.createTransformer();
            if (fresh != null) {
                current = fresh;
            }
        } catch (Throwable ignored) {
            // best effort
        }
    }

    /** Clears Mixin's processor re-entrance lock after a failed transform (best effort). */
    public static void clearReentranceLock() {
        try {
            Object transformer = current;
            if (transformer == null) {
                return;
            }
            java.lang.reflect.Field processorField = transformer.getClass().getDeclaredField("processor");
            processorField.setAccessible(true);
            Object processor = processorField.get(transformer);
            if (processor == null) {
                return;
            }
            java.lang.reflect.Field lockField = processor.getClass().getDeclaredField("lock");
            lockField.setAccessible(true);
            Object lock = lockField.get(processor);
            if (lock instanceof org.spongepowered.asm.util.ReEntranceLock reentrance) {
                reentrance.clear();
            }
        } catch (Throwable ignored) {
            // best effort
        }
    }

    public static void resetErrorState() {
        try {
            Object transformer = current;
            if (transformer == null) {
                return;
            }
            java.lang.reflect.Field transformerProcessor = transformer.getClass()
                    .getDeclaredField("processor");
            transformerProcessor.setAccessible(true);
            Object processor = transformerProcessor.get(transformer);
            if (processor == null) {
                return;
            }
            java.lang.reflect.Field field = processor.getClass().getDeclaredField("errorState");
            field.setAccessible(true);
            field.setBoolean(processor, false);
        } catch (Throwable ignored) {
            // best effort
        }
    }

    /**
     * Prepares each selected mixin config individually and quarantines the ones that fail.
     *
     * <p>Mixin's own preparation runs as one batch and the first failure flips
     * {@code MixinProcessor.errorState}, after which {@code couldTransformClass} refuses every
     * subsequent class. Preparing one config at a time keeps a single broken config (for example
     * an accessor mixin whose target-type assumption does not hold under Puzzle's remapping) from
     * disabling the remaining hundreds of configs.</p>
     */
    /**
     * Replicates {@code MixinProcessor.selectConfigs} one config at a time so a plugin that
     * throws an {@link Error} (not just {@link Exception}, e.g. ModernFix or sable referencing a
     * missing loader API while {@code onLoad} runs) loses only its own config instead of aborting
     * the whole selection. The broken config is removed from {@link Mixins#getConfigs()} so
     * Mixin's own later selection cannot pick it up again.
     */
    private static int selectConfigsIndividually(Object processor, MixinEnvironment environment) throws Exception {
        Class<?> configClass = Class.forName("org.spongepowered.asm.mixin.transformer.MixinConfig");
        java.lang.reflect.Method select = configClass.getDeclaredMethod("select", MixinEnvironment.class);
        select.setAccessible(true);
        java.lang.reflect.Method onSelect = configClass.getDeclaredMethod("onSelect");
        onSelect.setAccessible(true);
        java.lang.reflect.Field pendingField = processor.getClass().getDeclaredField("pendingConfigs");
        pendingField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.List<Object> pending = (java.util.List<Object>) pendingField.get(processor);
        pending.clear();
        int skipped = 0;
        java.util.Iterator<org.spongepowered.asm.mixin.transformer.Config> iterator =
                Mixins.getConfigs().iterator();
        while (iterator.hasNext()) {
            org.spongepowered.asm.mixin.transformer.Config handle = iterator.next();
            Object config;
            try {
                java.lang.reflect.Method get = handle.getClass().getDeclaredMethod("get");
                get.setAccessible(true);
                config = get.invoke(handle);
            } catch (Throwable failure) {
                iterator.remove();
                skipped++;
                continue;
            }
            try {
                Object matches = select.invoke(config, environment);
                if (!Boolean.TRUE.equals(matches)) {
                    iterator.remove();
                    continue;
                }
                onSelect.invoke(config);
                pending.add(config);
                iterator.remove();
            } catch (Throwable failure) {
                Throwable cause = rootCause(failure);
                iterator.remove();
                skipped++;
                dev.puzzle.compat.MixinInterfaceRegistry.removeConfig(configName(config));
                System.out.println("[Puzzle] mixin config skipped (select failed): "
                        + configName(config) + " -> " + cause);
            }
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        java.util.List rawPending = pending;
        java.util.Collections.sort(rawPending);
        return skipped;
    }

    private static Throwable rootCause(Throwable failure) {
        Throwable cause = failure;
        while ((cause instanceof java.lang.reflect.InvocationTargetException
                || cause.getClass().getName().equals("java.lang.reflect.InvocationTargetException"))
                && cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    @SuppressWarnings("unchecked")
    private static void prepareQuarantined(Object processor, java.util.List<Object> selected) {
        try {
            java.lang.reflect.Field pendingField = processor.getClass().getDeclaredField("pendingConfigs");
            pendingField.setAccessible(true);
            java.util.List<Object> pending = (java.util.List<Object>) pendingField.get(processor);
            if (pending.isEmpty()) {
                return;
            }
            java.lang.reflect.Field extensionsField = processor.getClass().getDeclaredField("extensions");
            extensionsField.setAccessible(true);
            Object extensions = extensionsField.get(processor);
            Class<?> configClass = Class.forName("org.spongepowered.asm.mixin.transformer.MixinConfig");
            Class<?> extensionsClass = Class.forName(
                    "org.spongepowered.asm.mixin.transformer.ext.Extensions");
            java.lang.reflect.Method prepare = configClass.getDeclaredMethod("prepare", extensionsClass);
            prepare.setAccessible(true);
            java.lang.reflect.Method postInitialise = configClass.getDeclaredMethod("postInitialise", extensionsClass);
            postInitialise.setAccessible(true);
            java.util.List<Object> ready = new java.util.ArrayList<>(pending);
            pending.clear();
            int ok = 0;
            int skipped = 0;
            for (Object config : ready) {
                String cfgName = configName(config);
                // Fabric API ships mixins for a real Fabric runtime; our loader provides the same
                // APIs through shims, so those configs mostly fight the shims instead of adding value.
                if ((cfgName.startsWith("fabric-") || cfgName.startsWith("architectury"))
                        && !cfgName.startsWith("fabric-data-attachment-api-v1")
                        && Boolean.parseBoolean(System.getProperty("puzzle.mixins.skipFabricApi", "false"))) {
                    System.out.println("[Puzzle] mixin config skipped (fabric api): " + cfgName);
                    continue;
                }
                if (cfgName.contains("playerabilitylib")) {
                    // The bundled PlayerAbilityLib predates 1.21.1's ServerPlayer constructor; its
                    // mixins inject a handler that casts ServerPlayer to PlayerAbilityView even
                    // though the interface injection failed. Our PlayerAbilityViewCompat provides
                    // the view through a fallback proxy instead.
                    System.out.println("[Puzzle] mixin config skipped (known-incompatible): " + cfgName);
                    skipped++;
                    continue;
                }
                try {
                    stripMixinClasses(config, null);
                    // Configs whose accessor targets a class Bootstrap already touched cannot be
                    // prepared as-is; drop the accessor up-front so the rest of the config applies.
                    stripKnownEarlyAccessors(config);
                    if ("21".equals(System.getProperty("puzzle.mixins.level", ""))) {
                        try {
                            java.lang.reflect.Field level = configClass.getDeclaredField("compatibilityLevel");
                            level.setAccessible(true);
                            Class<?> clazz = Class.forName("org.spongepowered.asm.mixin.MixinEnvironment$CompatibilityLevel");
                            Object java21 = clazz.getField("JAVA_21").get(null);
                            level.set(config, java21);
                        } catch (Throwable ignored) {
                        }
                    }
                    prepare.invoke(config, extensions);
                    addConfigListeners(processor, config);
                    postInitialise.invoke(config, extensions);
                    selected.add(config);
                    APPLIED_CONFIGS.add(configName(config));
                    ok++;
                } catch (Throwable t) {
                    Throwable cause = rootCause(t);
                    boolean retried = false;
                    if (!retried) {
                        skipped++;
                        dev.puzzle.compat.MixinInterfaceRegistry.removeConfig(configName(config));
                        System.out.println("[Puzzle] mixin config quarantined: "
                                + configName(config) + " -> " + cause);
                    }
                }
            }
            System.out.println("[Puzzle] mixin configs prepared: " + ok
                    + ", quarantined: " + skipped);
        } catch (Throwable t) {
            System.out.println("[Puzzle] mixin config prepare skipped: " + t);
        }
    }

    private static void addConfigListeners(Object processor, Object config) {
        try {
            Class<?> listenerClass = Class.forName("org.spongepowered.asm.mixin.transformer.MixinConfig$IListener");
            java.lang.reflect.Method addListener = config.getClass().getDeclaredMethod("addListener", listenerClass);
            addListener.setAccessible(true);
            try {
                java.lang.reflect.Field coprocessorsField = processor.getClass().getDeclaredField("coprocessors");
                coprocessorsField.setAccessible(true);
                Object coprocessors = coprocessorsField.get(processor);
                if (coprocessors instanceof Iterable<?> iterable) {
                    for (Object coprocessor : iterable) {
                        if (listenerClass.isInstance(coprocessor)) {
                            addListener.invoke(config, coprocessor);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                Class<?> trackerClass = Class.forName(
                        "org.spongepowered.asm.mixin.transformer.MixinInheritanceTracker");
                Object tracker = trackerClass.getField("INSTANCE").get(null);
                if (listenerClass.isInstance(tracker)) {
                    addListener.invoke(config, tracker);
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Removes individual mixin classes from a config before preparing it. Some configs bundle an
     * accessor for a type that Puzzle has already loaded (for example
     * {@code registry.ReferenceAccessor} targeting {@code Holder$Reference}); Mixin then rejects
     * the whole config as "target was loaded too early" even though the rest of it is usable.
     * Tokens come from {@code -Dpuzzle.mixins.strip=classA,classB}.
     */
    private static void stripMixinClasses(Object config, String explicitTokens) {
        String strip = explicitTokens == null ? System.getProperty("puzzle.mixins.strip", "") : explicitTokens;
        if (strip.isBlank()) {
            return;
        }
        try {
            java.util.List<String> tokens = java.util.Arrays.stream(strip.split(","))
                    .map(String::trim).filter(t -> !t.isEmpty()).toList();
            int removed = 0;
            for (String fieldName : java.util.List.of("mixinClasses", "mixinClassesClient", "mixinClassesServer")) {
                java.lang.reflect.Field field = config.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                Object value = field.get(config);
                if (!(value instanceof java.util.List<?> list)) {
                    continue;
                }
                @SuppressWarnings("unchecked")
                java.util.List<String> classes = (java.util.List<String>) list;
                java.util.Iterator<String> iterator = classes.iterator();
                while (iterator.hasNext()) {
                    String className = iterator.next();
                    for (String token : tokens) {
                        if (className.contains(token) || className.contains(token.replace('.', '/'))) {
                            iterator.remove();
                            removed++;
                            break;
                        }
                    }
                }
            }
            if (removed > 0) {
                System.out.println("[Puzzle] mixin config stripped " + removed
                        + " class(es) from " + configName(config));
            }
        } catch (Throwable failure) {
            if (Boolean.getBoolean("puzzle.debug.mixin")) {
                System.out.println("[Puzzle] mixin strip failed: " + failure);
            }
        }
    }

    /** Extracts the offending mixin class from Mixin's "target was loaded too early" failure. */
    /** Accessors that target types loaded before Mixin prepares; dropping them keeps whole configs alive. */
    private static void stripKnownEarlyAccessors(Object config) {
        String name = configName(config);
        if (name.contains("owo")) {
            stripMixinClasses(config, "registry.ReferenceAccessor");
        }
    }

    private static String accessorFromFailure(Throwable cause, String configName) {
        String message = String.valueOf(cause.getMessage());
        String marker = "Critical problem: ";
        int at = message.indexOf(marker);
        if (at < 0) {
            return null;
        }
        String rest = message.substring(at + marker.length());
        int colon = rest.indexOf(':');
        if (colon < 0) {
            return null;
        }
        String owner = rest.substring(0, colon).trim();
        String body = rest.substring(colon + 1).trim();
        String simple = body.indexOf(' ') < 0 ? body : body.substring(0, body.indexOf(' '));
        if (owner.equals(configName) && !simple.isEmpty()) {
            return simple;
        }
        return null;
    }

    private static String configName(Object config) {
        try {
            java.lang.reflect.Method method = config.getClass().getDeclaredMethod("getName");
            method.setAccessible(true);
            return String.valueOf(method.invoke(config));
        } catch (Throwable ignored) {
            return String.valueOf(config);
        }
    }

    /**
     * Extracts the offending config and mixin class from a Mixin apply/prepare exception chain.
     * Returns {@code [configName, relativeMixinClass]} or {@code null} when the failure is not tied
     * to a single mixin.
     */
    public static String[] findFailingMixin(Throwable failure) {
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                "([A-Za-z0-9_.$/-]+\\.(?:mixins|mixin)\\.json):([A-Za-z0-9_.$/-]+)\\s+from mod");
        Throwable cause = failure;
        while (cause != null) {
            String message = String.valueOf(cause.getMessage());
            java.util.regex.Matcher matcher = pattern.matcher(message);
            if (matcher.find()) {
                return new String[]{matcher.group(1), matcher.group(2)};
            }
            cause = cause.getCause();
        }
        return null;
    }

    /**
     * Removes a single failing mixin class from all target mappings of its config so the rest of
     * the class's mixins can still be applied. The processor is retried by the caller after
     * clearing {@code errorState}.
     */
    public static synchronized boolean quarantineMixin(String configName, String relativeMixin) {
        try {
            Object transformer = current;
            if (transformer == null) {
                return false;
            }
            java.lang.reflect.Field processorField = transformer.getClass().getDeclaredField("processor");
            processorField.setAccessible(true);
            Object processor = processorField.get(transformer);
            java.lang.reflect.Field configsField = processor.getClass().getDeclaredField("configs");
            configsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.List<Object> configs = (java.util.List<Object>) configsField.get(processor);
            String suffix = relativeMixin.replace('.', '/');
            boolean removed = false;
            for (Object config : new java.util.ArrayList<>(configs)) {
                if (!configName.equals(configName(config))) {
                    continue;
                }
                boolean removedHere = false;
                java.lang.reflect.Field mixinsField = config.getClass().getDeclaredField("mixins");
                mixinsField.setAccessible(true);
                @SuppressWarnings("unchecked")
                java.util.List<Object> mixins = (java.util.List<Object>) mixinsField.get(config);
                java.lang.reflect.Field pendingField = config.getClass().getDeclaredField("pendingMixins");
                pendingField.setAccessible(true);
                @SuppressWarnings("unchecked")
                java.util.List<Object> pending = (java.util.List<Object>) pendingField.get(config);
                java.lang.reflect.Field mappingField = config.getClass().getDeclaredField("mixinMapping");
                mappingField.setAccessible(true);
                @SuppressWarnings("unchecked")
                java.util.Map<String, java.util.List<Object>> mapping =
                        (java.util.Map<String, java.util.List<Object>>) mappingField.get(config);
                java.util.List<Object> matches = new java.util.ArrayList<>();
                for (Object info : mixins) {
                    if (matchesMixin(info, suffix)) {
                        matches.add(info);
                    }
                }
                for (java.util.List<Object> list : mapping.values()) {
                    java.util.Iterator<Object> it = list.iterator();
                    while (it.hasNext()) {
                        Object info = it.next();
                        if (matchesMixin(info, suffix)) {
                            if (!matches.contains(info)) {
                                matches.add(info);
                            }
                            it.remove();
                            removed = true;
                            removedHere = true;
                        }
                    }
                }
                mapping.entrySet().removeIf(entry -> entry.getValue().isEmpty());
                if (!matches.isEmpty()) {
                    mixins.removeAll(matches);
                    pending.removeAll(matches);
                    removed = true;
                    removedHere = true;
                }
                if (removedHere && mixins.isEmpty()) {
                    configs.remove(config);
                }
            }
            return removed;
        } catch (Throwable failure) {
            if (Boolean.getBoolean("puzzle.debug.mixin")) {
                System.out.println("[Puzzle] mixin quarantine failed: " + failure);
            }
            return false;
        }
    }

    private static boolean matchesMixin(Object info, String suffix) {
        try {
            java.lang.reflect.Method method = info.getClass().getDeclaredMethod("getClassName");
            method.setAccessible(true);
            Object name = method.invoke(info);
            String normalized = String.valueOf(name).replace('.', '/');
            return normalized.equals(suffix) || normalized.endsWith("/" + suffix) || normalized.endsWith(suffix);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Mod-owned mixin plugins live in the game loader; framework classes do not. Try both. */
    private static Class<?> loadWithFallback(String name) throws ClassNotFoundException {
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        ClassLoader own = MixinEngine.class.getClassLoader();
        ClassNotFoundException last = null;
        if (context != null) {
            try {
                return Class.forName(name, true, context);
            } catch (ClassNotFoundException notFound) {
                last = notFound;
            }
        }
        if (own != null && own != context) {
            try {
                return Class.forName(name, true, own);
            } catch (ClassNotFoundException notFound) {
                last = notFound;
            }
        }
        throw last != null ? last : new ClassNotFoundException(name);
    }
}
