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
 * G4 Mixin differential harness — offline probe.
 *
 * Runs one selected engine (default upstream; -Dpuzzle.mixin.engine=self/legacy/experimental/
 * puzzle selects the legacy dev.puzzle.mixin orchestration) against a set of synthetic target
 * classes, one per Mixin annotation family, and records per-feature:
 * - annotation class presence in the vendored upstream / MixinExtras jars;
 * - engine bootstrap and active transformer availability;
 * - transformer passthrough result: input/output SHA-256, byte lengths, changed flag, any
 * throwable; the exact failure is preserved instead of being dropped.
 *
 * The Python runner (diff_harness.py) forks this driver once per engine, merges the two fragments,
 * and classifies each feature as consistent / diff / skip / failed. Anything the bare offline
 * probe cannot reach (bound game loader, synthetic mixin config preparation) is recorded SKIP
 * with its reason — no pass is fabricated.
 *
 * Output: one JSON object on stdout. Exit code 0 when the probe ran to completion (an engine
 * stage may still report error in the JSON), non-zero only on an unrecoverable driver failure.
 */
package dev.puzzle.mixin_gate;

import dev.puzzle.kernel.mixin.IMixinEngine;
import dev.puzzle.kernel.mixin.MixinEngines;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DiffHarness {

    /** Synthetic target shape the feature's injector would bind to. */
    private enum TargetKind {
        METHOD,
        FIELD
    }

    private record Feature(String id, String label, String upstreamAnnotation,
                           String selfAnnotation, String target, TargetKind kind) {
    }

    private static final List<Feature> FEATURES = List.of(
            new Feature("inject", "@Inject",
                    "org.spongepowered.asm.mixin.injection.Inject", null,
                    "diff.t0.TargetInject", TargetKind.METHOD),
            new Feature("redirect", "@Redirect",
                    "org.spongepowered.asm.mixin.injection.Redirect", null,
                    "diff.t0.TargetRedirect", TargetKind.METHOD),
            new Feature("modifyArg", "@ModifyArg",
                    "org.spongepowered.asm.mixin.injection.ModifyArg", null,
                    "diff.t0.TargetModifyArg", TargetKind.METHOD),
            new Feature("modifyVariable", "@ModifyVariable",
                    "org.spongepowered.asm.mixin.injection.ModifyVariable", null,
                    "diff.t0.TargetModifyVariable", TargetKind.METHOD),
            new Feature("modifyConstant", "@ModifyConstant",
                    "org.spongepowered.asm.mixin.injection.ModifyConstant", null,
                    "diff.t0.TargetModifyConstant", TargetKind.METHOD),
            new Feature("overwrite", "@Overwrite",
                    "org.spongepowered.asm.mixin.Overwrite", null,
                    "diff.t0.TargetOverwrite", TargetKind.METHOD),
            new Feature("shadow", "@Shadow",
                    "org.spongepowered.asm.mixin.Shadow", null,
                    "diff.t0.TargetShadow", TargetKind.FIELD),
            new Feature("accessor", "@Accessor",
                    "org.spongepowered.asm.mixin.gen.Accessor", null,
                    "diff.t0.TargetAccessor", TargetKind.FIELD),
            new Feature("invoker", "@Invoker",
                    "org.spongepowered.asm.mixin.gen.Invoker", null,
                    "diff.t0.TargetInvoker", TargetKind.METHOD),
            new Feature("wrapOperation", "@WrapOperation (MixinExtras)",
                    "com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation", null,
                    "diff.t0.TargetWrapOperation", TargetKind.METHOD),
            new Feature("modifyExpressionValue", "@ModifyExpressionValue (MixinExtras)",
                    "com.llamalad7.mixinextras.injector.ModifyExpressionValue", null,
                    "diff.t0.TargetModifyExpressionValue", TargetKind.METHOD)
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

        report.put("features", runFeatures(engine, transformer));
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
                    method.invoke(null, null, java.net.URI.create("memory://g4-probe"), "CLIENT");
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
            Field current = engine.getDeclaredField("current");
            current.setAccessible(true);
            current.set(null, transformer);
        } catch (Throwable ignored) {
            // Self adapter falls back to its null transformer and reports SKIP.
        }
    }

    // --- feature evaluation -------------------------------------------------

    private static List<Map<String, Object>> runFeatures(IMixinEngine engine,
                                                         Map<String, Object> transformer) {
        List<Map<String, Object>> features = new ArrayList<>();
        for (Feature feature : FEATURES) {
            features.add(evaluateFeature(engine, transformer, feature));
        }
        return features;
    }

    private static Map<String, Object> evaluateFeature(IMixinEngine engine,
                                                      Map<String, Object> transformer,
                                                      Feature feature) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", feature.id());
        out.put("label", feature.label());
        out.put("upstreamAnnotation", feature.upstreamAnnotation());
        out.put("selfAnnotation", feature.selfAnnotation());

        Map<String, Object> presence = new LinkedHashMap<>();
        presence.put("upstream", classPresent(feature.upstreamAnnotation()));
        presence.put("self", feature.selfAnnotation() == null ? null : classPresent(feature.selfAnnotation()));
        out.put("presence", presence);

        Map<String, Object> target = new LinkedHashMap<>();
        target.put("className", feature.target());
        target.put("kind", feature.kind().name());
        byte[] input = syntheticTarget(feature.target(), feature.kind());
        target.put("bytes", input.length);
        target.put("sha256", sha256(input));
        out.put("target", target);

        Map<String, Object> transform = new LinkedHashMap<>();
        boolean transformerBound = Boolean.TRUE.equals(transformer.get("bound"));
        byte[] result = null;
        Throwable error = null;
        if (!engine.available() || !transformerBound) {
            transform.put("status", "skipped");
            transform.put("note", engine.available()
                    ? "active transformer unavailable in offline probe"
                    : "engine unavailable in offline probe");
        } else {
            try {
                result = engine.transformClassBytes(feature.target(), input);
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
                transform.put("status", changed ? "applied" : "passthrough");
                transform.put("inputSha256", sha256(input));
                transform.put("outputSha256", sha256(result));
                transform.put("bytesIn", input.length);
                transform.put("bytesOut", result.length);
                transform.put("changed", changed);
                transform.put("note", "offline probe: no bound game loader, synthetic mixin config "
                        + "not prepared; bytes are the active transformer's passthrough");
            }
        }
        out.put("transform", transform);
        return out;
    }

    /** Builds a minimal ASM class matching the feature's target shape in memory. */
    private static byte[] syntheticTarget(String className, TargetKind kind) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        String internal = className.replace('.', '/');
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internal, null, "java/lang/Object", null);

        MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(0, 0);
        ctor.visitEnd();

        switch (kind) {
            case METHOD -> {
                MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "targetMethod", "()I", null, null);
                mv.visitCode();
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.IRETURN);
                mv.visitMaxs(0, 0);
                mv.visitEnd();
            }
            case FIELD -> cw.visitField(Opcodes.ACC_PUBLIC, "targetField", "I", null, null);
        }
        return cw.toByteArray();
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
                "The offline probe does not bind a GameClassLoader, so synthetic mixin configs are "
                        + "not prepared and injection success cannot be exercised here. Per-feature "
                        + "bytes are the active transformer's passthrough; a real mod-set injection "
                        + "comparison belongs to the in-game kernel gate.",
                "Where bootstrap or transformer creation fails, the feature is recorded SKIP with "
                        + "the exact throwable; no PASS is fabricated."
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
