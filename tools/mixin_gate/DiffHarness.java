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
 *
 * G4 Mixin differential harness — offline probe (real-target stage).
 *
 * One selected engine (default upstream; -Dpuzzle.mixin.engine=self/legacy/experimental/
 * puzzle selects the legacy dev.puzzle.mixin orchestration adapter) is applied to real
 * vanilla class bytes read from the deobfuscated game jar. Per annotation family the probe
 * records:
 *   - annotation class presence in the vendored upstream / MixinExtras jars (real class load);
 *   - engine bootstrap and active transformer availability;
 *   - real target class structural summary (access, superclass, interfaces, method signature
 *     set, field signature set, instruction count) parsed from the actual game jar bytes;
 *   - transformer result: input/output SHA-256, byte lengths, changed flag, and a structural
 *     diff against the input (method/field signature-set equality, instruction-count delta).
 *
 * Honesty rules: anything the bare offline probe cannot reach (a bound GameClassLoader, a
 * registered mod mixin config, real injector matching against a mod target) is recorded
 * SKIP/unsupported with its exact reason — no injection success is fabricated. The self
 * adapter currently resolves the legacy transformer slot; in this offline probe that slot
 * holds the same vendored upstream transformer instance, so self-side bytes mirror upstream.
 * A self-owned native injector is not implemented and is recorded as such.
 *
 * Output: one JSON object on stdout. Exit code 0 when the probe ran to completion (an engine
 * stage may still report error in the JSON), non-zero only on an unrecoverable driver failure.
 */
package dev.puzzle.mixin_gate;

import dev.puzzle.kernel.mixin.IMixinEngine;
import dev.puzzle.kernel.mixin.MixinEngines;
import dev.puzzle.kernel.mixin.self.SelfHookHits;
import dev.puzzle.kernel.mixin.self.SelfInjectEntry;
import dev.puzzle.kernel.mixin.self.SelfMixinDescriptor;
import dev.puzzle.kernel.mixin.self.SelfMixinRegistry;
import dev.puzzle.kernel.mixin.self.SelfNativeInjector;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public final class DiffHarness {

    /** Real vanilla targets read from the deobfuscated game jar. */
    private static final List<String> REAL_TARGETS = List.of(
            "net.minecraft.util.Mth",
            "net.minecraft.world.level.block.state.BlockState"
    );

    private record Feature(String id, String label, String upstreamAnnotation,
                           String target, String kind) {
    }

    private static final List<Feature> FEATURES = List.of(
            new Feature("inject", "@Inject",
                    "org.spongepowered.asm.mixin.injection.Inject",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("redirect", "@Redirect",
                    "org.spongepowered.asm.mixin.injection.Redirect",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("modifyArg", "@ModifyArg",
                    "org.spongepowered.asm.mixin.injection.ModifyArg",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("modifyVariable", "@ModifyVariable",
                    "org.spongepowered.asm.mixin.injection.ModifyVariable",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("modifyConstant", "@ModifyConstant",
                    "org.spongepowered.asm.mixin.injection.ModifyConstant",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("overwrite", "@Overwrite",
                    "org.spongepowered.asm.mixin.Overwrite",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("shadow", "@Shadow",
                    "org.spongepowered.asm.mixin.Shadow",
                    "net.minecraft.world.level.block.state.BlockState", "FIELD"),
            new Feature("accessor", "@Accessor",
                    "org.spongepowered.asm.mixin.gen.Accessor",
                    "net.minecraft.world.level.block.state.BlockState", "FIELD"),
            new Feature("invoker", "@Invoker",
                    "org.spongepowered.asm.mixin.gen.Invoker",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("wrapOperation", "@WrapOperation (MixinExtras)",
                    "com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation",
                    "net.minecraft.util.Mth", "METHOD"),
            new Feature("modifyExpressionValue", "@ModifyExpressionValue (MixinExtras)",
                    "com.llamalad7.mixinextras.injector.ModifyExpressionValue",
                    "net.minecraft.util.Mth", "METHOD")
    );

    /** Per-target transform cache so a real target is transformed at most once per probe run. */
    private static final Map<String, byte[]> TRANSFORM_CACHE = new LinkedHashMap<>();

    /**
     * Real-target bound feature ids per target class. A feature listed here actually registered a
     * native descriptor against the real vanilla target; everything else records passthrough even
     * when its family is marked supported by the synthetic self-test probe.
     */
    private static final Map<String, List<String>> BOUND_FEATURES = new LinkedHashMap<>();

    /** Native injector family support matrix (self-owned injector, round 8). */
    private static final Map<String, String[]> NATIVE_SUPPORT = Map.ofEntries(
            Map.entry("inject", new String[]{"supported", "@Inject HEAD/RETURN/TAIL/INVOKE",
                    "head/return/tail/invoke injection points wired in SelfNativeInjector"}),
            Map.entry("redirect", new String[]{"unsupported", "@Redirect", "not implemented by the self injector"}),
            Map.entry("modifyArg", new String[]{"unsupported", "@ModifyArg", "not implemented by the self injector"}),
            Map.entry("modifyVariable", new String[]{"unsupported", "@ModifyVariable", "not implemented by the self injector"}),
            Map.entry("modifyConstant", new String[]{"unsupported", "@ModifyConstant", "not implemented by the self injector"}),
            Map.entry("overwrite", new String[]{"unsupported", "@Overwrite", "not implemented by the self injector"}),
            Map.entry("shadow", new String[]{"supported", "@Shadow", "shadow member resolved against the target; verified in self-test"}),
            Map.entry("accessor", new String[]{"supported", "@Accessor", "getter/setter emitted onto target; verified in self-test"}),
            Map.entry("invoker", new String[]{"supported", "@Invoker", "wrapper emitted onto target; verified in self-test"}),
            Map.entry("wrapOperation", new String[]{"unsupported", "@WrapOperation (MixinExtras)", "extras sugar not handled by the self injector"}),
            Map.entry("modifyExpressionValue", new String[]{"unsupported", "@ModifyExpressionValue (MixinExtras)", "extras sugar not handled by the self injector"})
    );

    public static void main(String[] args) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("probe", "g4-diff");
        report.put("jvm", jvmInfo());
        report.put("requestedEngine", System.getProperty(MixinEngines.PROPERTY, MixinEngines.ENGINE_UPSTREAM));

        Map<String, Object> bootstrap = probeBootstrap();
        report.put("bootstrap", bootstrap);

        Map<String, Object> transformer = probeTransformer(bootstrap);
        report.put("transformer", transformer);

        Map<String, Object> extras = probeExtras(transformer);
        report.put("extras", extras);

        IMixinEngine engine = MixinEngines.engine();
        Map<String, Object> engineInfo = new LinkedHashMap<>();
        engineInfo.put("selected", engine.name());
        engineInfo.put("version", engine.version());
        engineInfo.put("available", engine.available());
        engineInfo.put("enabled", engine.isEnabled());
        report.put("engine", engineInfo);

        Map<String, byte[]> realTargets = loadRealTargets();
        report.put("realTargets", describeTargets(realTargets));

        Map<String, Object> nativeProbe = probeNative(engine, realTargets);
        report.put("nativeInjector", nativeProbe);

        report.put("features", runFeatures(engine, transformer, realTargets));
        report.put("limitations", limitations());
        System.out.println(toJson(report));
    }

    // --- bootstrap / transformer ------------------------------------------

    private static Map<String, Object> probeBootstrap() {
        Map<String, Object> stage = new LinkedHashMap<>();
        String current = "bootstrap";
        try {
            // Match production: the Puzzle bootstrap/service are selected through these properties
            // before any Mixin class initialises (see MixinEngine.start).
            System.setProperty("mixin.bootstrapService", "dev.puzzle.mixin.PuzzleMixinBootstrap");
            System.setProperty("mixin.service", "dev.puzzle.mixin.PuzzleMixinService");
            // The offline probe has no GameClassLoader; bind a dummy container URI so the service's
            // primary container handle does not NPE when the platform manager adds it.
            bindProbeService();
            Class<?> bootstrap = Class.forName("org.spongepowered.asm.launch.MixinBootstrap");
            bootstrap.getMethod("init").invoke(null);
            current = "environment";
            Object env = Class.forName("org.spongepowered.asm.mixin.MixinEnvironment")
                    .getMethod("getDefaultEnvironment").invoke(null);
            current = "environmentVersion";
            String version = (String) env.getClass().getMethod("getVersion").invoke(env);
            stage.put("status", "ok");
            stage.put("stage", current);
            stage.put("environmentVersion", version);
        } catch (Throwable t) {
            Throwable root = rootCause(t);
            stage.put("status", "error");
            stage.put("stage", current);
            stage.put("exception", root.getClass().getName());
            stage.put("message", String.valueOf(root.getMessage()));
            stage.put("frames", frames(root, 4));
        }
        return stage;
    }

    private static Map<String, Object> probeTransformer(Map<String, Object> bootstrap) {
        Map<String, Object> stage = new LinkedHashMap<>();
        Object transformer = null;
        String source = null;
        Throwable error = null;
        if ("ok".equals(bootstrap.get("status"))) {
            try {
                // PuzzleMixinService.createTransformer() captures the factory offered during
                // MixinBootstrap.init(); the transformer is built after configs are registered.
                Class<?> service = Class.forName("dev.puzzle.mixin.PuzzleMixinService");
                transformer = service.getMethod("createTransformer").invoke(null);
                if (transformer != null) {
                    source = "puzzle-mixin-service";
                    // Mirror the legacy boot: keep the active transformer reachable through the
                    // legacy static bridge so the self adapter resolves the same instance in this
                    // probe. The reflective write is best-effort; absence degrades to SKIP.
                    installLegacyTransformer(transformer);
                    IMixinTransformer live = (IMixinTransformer) transformer;
                    MixinEngines.bindTransformer(() -> live);
                }
            } catch (Throwable t) {
                error = t;
            }
        } else {
            stage.put("note", "bootstrap did not reach environment; transformer unavailable");
        }
        stage.put("bound", transformer != null);
        stage.put("source", source);
        stage.put("className", transformer == null ? null : transformer.getClass().getName());
        if (error != null) {
            Throwable root = rootCause(error);
            stage.put("error", root.getClass().getName());
            stage.put("errorMessage", String.valueOf(root.getMessage()));
            stage.put("frames", frames(root, 4));
        }
        return stage;
    }

    private static Map<String, Object> probeExtras(Map<String, Object> transformer) {
        Map<String, Object> stage = new LinkedHashMap<>();
        try {
            Class<?> bootstrap = Class.forName("com.llamalad7.mixinextras.MixinExtrasBootstrap");
            String version = (String) bootstrap.getMethod("getVersion").invoke(null);
            if (Boolean.TRUE.equals(transformer.get("bound"))) {
                bootstrap.getMethod("init").invoke(null);
                stage.put("status", "ok");
            } else {
                stage.put("status", "skipped");
                stage.put("note", "no active transformer bound; MixinExtras take-control deferred");
            }
            stage.put("version", version);
        } catch (Throwable t) {
            Throwable root = rootCause(t);
            stage.put("status", "error");
            stage.put("exception", root.getClass().getName());
            stage.put("message", String.valueOf(root.getMessage()));
            stage.put("frames", frames(root, 4));
        }
        return stage;
    }

    /** Reflectively binds the probe service with a dummy container URI (no real game loader). */
    private static void bindProbeService() {
        try {
            Class<?> service = Class.forName("dev.puzzle.mixin.PuzzleMixinService");
            for (java.lang.reflect.Method method : service.getMethods()) {
                if (method.getName().equals("bind")) {
                    method.invoke(null, null, java.net.URI.create("memory://g4-probe"), "SERVER");
                }
            }
        } catch (Throwable ignored) {
            // Transformer creation degrades to SKIP if the service cannot be bound.
        }
    }

    /** Reflectively installs {@code transformer} into the legacy {@code MixinEngine.current} slot. */
    private static void installLegacyTransformer(Object transformer) {
        try {
            Class<?> engine = Class.forName("dev.puzzle.mixin.MixinEngine");
            java.lang.reflect.Field current = engine.getDeclaredField("current");
            current.setAccessible(true);
            current.set(null, transformer);
        } catch (Throwable ignored) {
            // Self adapter falls back to its null transformer and reports SKIP.
        }
    }

    /**
     * Registers the built-in self-owned native probe descriptors against the real vanilla
     * targets and transforms them once. Only active when the selected engine is the self
     * adapter; the upstream probe keeps its original passthrough behaviour unchanged.
     */
    private static Map<String, Object> probeNative(IMixinEngine engine,
                                                   Map<String, byte[]> realTargets) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!"self".equals(engine.name())) {
            out.put("active", false);
            out.put("reason", "selected engine is not the self adapter");
            return out;
        }

        SelfHookHits.reset();
        SelfMixinRegistry.clear();
        SelfNativeInjector.clearReport();

        // Mth: HEAD hook on the real public static method clamp(III)I.
        SelfInjectEntry mthInject = new SelfInjectEntry(
                "clamp", "(III)I", SelfInjectEntry.AT_HEAD,
                null, null, null,
                "dev/puzzle/kernel/mixin/self/SelfHookHits", "onClampHead", "(III)V");
        // BlockState: HEAD hook on the real instance method asState().
        SelfInjectEntry stateInject = new SelfInjectEntry(
                "asState", "()Lnet/minecraft/world/level/block/state/BlockState;",
                SelfInjectEntry.AT_HEAD,
                null, null, null,
                "dev/puzzle/kernel/mixin/self/SelfHookHits", "onAsStateHead",
                "(Ljava/lang/Object;)V");

        SelfMixinRegistry.register(new SelfMixinDescriptor(
                "net.minecraft.util.Mth", List.of(mthInject), List.of(), List.of(), List.of()));
        SelfMixinRegistry.register(new SelfMixinDescriptor(
                "net.minecraft.world.level.block.state.BlockState", List.of(stateInject),
                List.of(), List.of(), List.of()));

        BOUND_FEATURES.put("net.minecraft.util.Mth", List.of("inject"));
        BOUND_FEATURES.put("net.minecraft.world.level.block.state.BlockState", List.of("inject"));

        List<Map<String, Object>> evidence = new ArrayList<>();
        for (Map.Entry<String, byte[]> entry : realTargets.entrySet()) {
            String name = entry.getKey();
            byte[] input = entry.getValue();
            byte[] result = engine.transformClassBytes(name, input);
            TRANSFORM_CACHE.put(name, result);
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("target", name);
            ev.put("changed", !java.util.Arrays.equals(input, result));
            ev.put("inputSha256", sha256(input));
            ev.put("outputSha256", sha256(result));
            ev.put("bytesIn", input.length);
            ev.put("bytesOut", result.length);
            ev.put("structuralDiff", structuralDiff(summarize(input), summarize(result)));
            evidence.add(ev);
        }
        out.put("active", true);
        out.put("registeredDescriptors", SelfMixinRegistry.size());
        out.put("boundFeatures", BOUND_FEATURES);
        out.put("realTargetEvidence", evidence);
        out.put("supportedFamilies", NATIVE_SUPPORT);
        out.put("unresolved", SelfNativeInjector.unresolvedReport());
        return out;
    }

    // --- real target loading -------------------------------------------------

    /** Resolves the deobfuscated game jar: -Dpuzzle.gameJar, then PUZZLE_GAME_JAR, then the worktree copy. */
    private static Path gameJar() {
        String prop = System.getProperty("puzzle.gameJar");
        if (prop != null && !prop.isBlank()) {
            return Paths.get(prop);
        }
        String env = System.getenv("PUZZLE_GAME_JAR");
        if (env != null && !env.isBlank()) {
            return Paths.get(env);
        }
        Path candidate = Paths.get("run-test", ".puzzle", "game", "minecraft-1.21.1-mojmap.jar");
        if (Files.exists(candidate)) {
            return candidate;
        }
        return null;
    }

    private static Map<String, byte[]> loadRealTargets() {
        Map<String, byte[]> targets = new LinkedHashMap<>();
        Path jar = gameJar();
        if (jar == null || !Files.exists(jar)) {
            return targets;
        }
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            for (String binaryName : REAL_TARGETS) {
                String entry = binaryName.replace('.', '/') + ".class";
                JarEntry e = jarFile.getJarEntry(entry);
                if (e == null) {
                    continue;
                }
                try (InputStream in = jarFile.getInputStream(e)) {
                    targets.put(binaryName, in.readAllBytes());
                }
            }
        } catch (Throwable ignored) {
            // Missing/unreadable jar degrades to empty target map; features record SKIP.
        }
        return targets;
    }

    private static List<Map<String, Object>> describeTargets(Map<String, byte[]> targets) {
        List<Map<String, Object>> out = new ArrayList<>();
        Path jar = gameJar();
        for (Map.Entry<String, byte[]> entry : targets.entrySet()) {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("className", entry.getKey());
            info.put("jar", jar == null ? null : jar.toString());
            info.put("bytes", entry.getValue().length);
            info.put("sha256", sha256(entry.getValue()));
            info.put("summary", summarize(entry.getValue()));
            out.add(info);
        }
        if (targets.isEmpty()) {
            Map<String, Object> missing = new LinkedHashMap<>();
            missing.put("className", null);
            missing.put("note", "deobfuscated game jar not resolved; real target bytes unavailable offline");
            out.add(missing);
        }
        return out;
    }

    // --- feature evaluation -------------------------------------------------

    private static List<Map<String, Object>> runFeatures(IMixinEngine engine,
                                                          Map<String, Object> transformer,
                                                          Map<String, byte[]> realTargets) {
        List<Map<String, Object>> features = new ArrayList<>();
        for (Feature feature : FEATURES) {
            features.add(evaluateFeature(engine, transformer, feature, realTargets));
        }
        return features;
    }

    private static Map<String, Object> evaluateFeature(IMixinEngine engine,
                                                      Map<String, Object> transformer,
                                                      Feature feature,
                                                      Map<String, byte[]> realTargets) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", feature.id());
        out.put("label", feature.label());
        out.put("upstreamAnnotation", feature.upstreamAnnotation());

        Map<String, Object> presence = new LinkedHashMap<>();
        presence.put("upstream", classPresent(feature.upstreamAnnotation()));
        out.put("presence", presence);

        byte[] input = realTargets.get(feature.target());
        Map<String, Object> target = new LinkedHashMap<>();
        target.put("className", feature.target());
        target.put("kind", feature.kind());
        if (input == null) {
            target.put("available", false);
            target.put("note", "real target class not found in resolved game jar");
        } else {
            target.put("available", true);
            target.put("bytes", input.length);
            target.put("sha256", sha256(input));
            target.put("summary", summarize(input));
        }
        out.put("target", target);

        Map<String, Object> nativeSupport = new LinkedHashMap<>();
        String[] support = NATIVE_SUPPORT.get(feature.id());
        if (support != null) {
            nativeSupport.put("status", support[0]);
            nativeSupport.put("family", support[1]);
            nativeSupport.put("note", support[2]);
        }
        out.put("nativeSupport", nativeSupport);

        Map<String, Object> transform = new LinkedHashMap<>();
        boolean transformerBound = Boolean.TRUE.equals(transformer.get("bound"));
        boolean selfEngine = "self".equals(engine.name());
        boolean bound = selfEngine
                && BOUND_FEATURES.getOrDefault(feature.target(), List.of()).contains(feature.id());
        byte[] result = null;
        Throwable error = null;
        if (!engine.available() || !transformerBound) {
            transform.put("status", "skipped");
            transform.put("note", engine.available()
                    ? "active transformer unavailable in offline probe"
                    : "engine unavailable in offline probe");
        } else if (input == null) {
            transform.put("status", "skipped");
            transform.put("note", "real target bytes unavailable; nothing to transform offline");
        } else if (selfEngine && !bound) {
            // Self engine, but this family has no real-target descriptor registered this round.
            // Its support status comes from the synthetic self-test probe; the offline real-target
            // bytes stay untouched (passthrough) instead of carrying another family's injection.
            result = input;
            transform.put("status", "passthrough");
            transform.put("inputSha256", sha256(input));
            transform.put("outputSha256", sha256(input));
            transform.put("bytesIn", input.length);
            transform.put("bytesOut", input.length);
            transform.put("changed", false);
            transform.put("structuralDiff", structuralDiff(summarize(input), summarize(input)));
            transform.put("note", "family has no real-target descriptor registered this round; "
                    + "support evidence comes from SelfInjectorSelfTest. Offline real vanilla bytes "
                    + "are left unchanged.");
        } else {
            try {
                byte[] cached = TRANSFORM_CACHE.get(feature.target());
                if (cached != null) {
                    result = cached;
                } else {
                    result = engine.transformClassBytes(feature.target(), input);
                    TRANSFORM_CACHE.put(feature.target(), result);
                }
            } catch (Throwable t) {
                error = t;
            }
            if (error != null) {
                transform.put("status", "failed");
                transform.put("throwable", describe(error));
            } else if (result == null) {
                transform.put("status", "skipped");
                transform.put("note", "engine produced no generated class for target");
            } else {
                boolean changed = !java.util.Arrays.equals(input, result);
                Map<String, Object> inSummary = summarize(input);
                Map<String, Object> outSummary = summarize(result);
                transform.put("status", changed ? "applied" : "passthrough");
                transform.put("inputSha256", sha256(input));
                transform.put("outputSha256", sha256(result));
                transform.put("bytesIn", input.length);
                transform.put("bytesOut", result.length);
                transform.put("changed", changed);
                transform.put("structuralDiff", structuralDiff(inSummary, outSummary));
                transform.put("note", "offline probe registers no mod mixin config against the real "
                        + "vanilla target; injector binding is not exercised here. Real mod-set "
                        + "injection coverage is exercised by the in-game conformance probe "
                        + "(probe-mixin). Native injector family support is recorded in nativeSupport.");
            }
        }
        out.put("transform", transform);
        return out;
    }

    // --- structural analysis -------------------------------------------------

    /** Parses a class' real bytecode into a structural signature summary. */
    private static Map<String, Object> summarize(byte[] bytes) {
        Map<String, Object> s = new LinkedHashMap<>();
        if (bytes == null) {
            s.put("present", false);
            return s;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        s.put("present", true);
        s.put("access", node.access);
        s.put("superName", node.superName);
        s.put("interfaces", node.interfaces == null ? List.of() : node.interfaces);

        List<String> methods = new ArrayList<>();
        int instructions = 0;
        for (MethodNode method : node.methods) {
            methods.add(method.access + " " + method.name + method.desc);
            instructions += method.instructions.size();
        }
        List<String> fields = new ArrayList<>();
        for (FieldNode field : node.fields) {
            fields.add(field.access + " " + field.name + " " + field.desc);
        }
        s.put("methods", methods);
        s.put("fields", fields);
        s.put("methodCount", methods.size());
        s.put("fieldCount", fields.size());
        s.put("instructionCount", instructions);
        return s;
    }

    /** Compares two structural summaries: signature-set equality and instruction-count delta. */
    private static Map<String, Object> structuralDiff(Map<String, Object> input, Map<String, Object> output) {
        Map<String, Object> diff = new LinkedHashMap<>();
        if (!Boolean.TRUE.equals(input.get("present")) || !Boolean.TRUE.equals(output.get("present"))) {
            diff.put("available", false);
            return diff;
        }
        @SuppressWarnings("unchecked")
        List<String> inMethods = (List<String>) input.get("methods");
        @SuppressWarnings("unchecked")
        List<String> outMethods = (List<String>) output.get("methods");
        @SuppressWarnings("unchecked")
        List<String> inFields = (List<String>) input.get("fields");
        @SuppressWarnings("unchecked")
        List<String> outFields = (List<String>) output.get("fields");

        List<String> methodsAdded = new ArrayList<>(outMethods);
        methodsAdded.removeAll(inMethods);
        List<String> methodsRemoved = new ArrayList<>(inMethods);
        methodsRemoved.removeAll(outMethods);
        List<String> fieldsAdded = new ArrayList<>(outFields);
        fieldsAdded.removeAll(inFields);
        List<String> fieldsRemoved = new ArrayList<>(inFields);
        fieldsRemoved.removeAll(outFields);

        diff.put("available", true);
        diff.put("methodsEqual", methodsAdded.isEmpty() && methodsRemoved.isEmpty());
        diff.put("fieldsEqual", fieldsAdded.isEmpty() && fieldsRemoved.isEmpty());
        diff.put("methodsAdded", methodsAdded);
        diff.put("methodsRemoved", methodsRemoved);
        diff.put("fieldsAdded", fieldsAdded);
        diff.put("fieldsRemoved", fieldsRemoved);
        int inInsns = (int) input.get("instructionCount");
        int outInsns = (int) output.get("instructionCount");
        diff.put("instructionsIn", inInsns);
        diff.put("instructionsOut", outInsns);
        diff.put("instructionDelta", outInsns - inInsns);
        return diff;
    }

    // --- helpers ------------------------------------------------------------

    private static boolean classPresent(String fqcn) {
        try {
            Class.forName(fqcn, false, DiffHarness.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Map<String, String> jvmInfo() {
        Map<String, String> jvm = new LinkedHashMap<>();
        jvm.put("javaVersion", System.getProperty("java.version"));
        jvm.put("javaVendor", System.getProperty("java.vendor"));
        jvm.put("specVersion", System.getProperty("java.specification.version"));
        return jvm;
    }

    private static List<String> limitations() {
        return List.of(
                "The legacy dev.puzzle.mixin layer owns no own annotation types; its Inject/Redirect/"
                        + "ModifyArg/... semantics are delegated to the vendored upstream Mixin. "
                        + "self-owned coverage is recorded null rather than a second jar presence.",
                "The offline probe does not bind a GameClassLoader, so no mod mixin config is prepared "
                        + "and injector matching against a mod target cannot be exercised here. Per-"
                        + "feature bytes are the active transformer's passthrough on real vanilla class "
                        + "bytes; real mod-set injection comparison belongs to the in-game kernel gate.",
                "Round 8: the self adapter routes registered descriptors through the self-owned "
                        + "native injector (SelfNativeInjector). @Inject HEAD/RETURN/TAIL/INVOKE, "
                        + "@Shadow, @Accessor and @Invoker are implemented; @Redirect, @ModifyArg, "
                        + "@ModifyVariable, @ModifyConstant, @Overwrite and MixinExtras wrappers "
                        + "remain unsupported and are recorded as such, never passed through as a "
                        + "successful injection. Real-target injection is exercised offline against "
                        + "vanilla bytes; behavioral callback firing is asserted by the separate "
                        + "SelfInjectorSelfTest JVM probe.",
                "Where bootstrap or transformer creation fails, the feature is recorded SKIP with the "
                        + "exact throwable; no PASS is fabricated."
        );
    }

    private static Throwable rootCause(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    private static Map<String, Object> describe(Throwable t) {
        Throwable root = rootCause(t);
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("exception", root.getClass().getName());
        info.put("message", String.valueOf(root.getMessage()));
        info.put("frames", frames(root, 4));
        return info;
    }

    private static List<String> frames(Throwable t, int limit) {
        List<String> frames = new ArrayList<>();
        for (StackTraceElement element : t.getStackTrace()) {
            if (frames.size() >= limit) {
                break;
            }
            frames.add(element.getClassName() + "." + element.getMethodName()
                    + (element.isNativeMethod() ? ":native" : ":" + element.getLineNumber()));
        }
        return frames;
    }

    private static String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String toJson(Object value) {
        StringBuilder out = new StringBuilder();
        appendJson(out, value);
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private static void appendJson(StringBuilder out, Object value) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof Map<?, ?> map) {
            out.append('{');
            boolean first = true;
            for (Map.Entry<Object, Object> entry : ((Map<Object, Object>) map).entrySet()) {
                if (!first) {
                    out.append(',');
                }
                first = false;
                appendJson(out, String.valueOf(entry.getKey()));
                out.append(':');
                appendJson(out, entry.getValue());
            }
            out.append('}');
        } else if (value instanceof List<?> list) {
            out.append('[');
            boolean first = true;
            for (Object item : list) {
                if (!first) {
                    out.append(',');
                }
                first = false;
                appendJson(out, item);
            }
            out.append(']');
        } else if (value instanceof Boolean || value instanceof Number) {
            out.append(value);
        } else {
            appendString(out, String.valueOf(value));
        }
    }

    private static void appendString(StringBuilder out, String text) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }

    private DiffHarness() {
    }
}
