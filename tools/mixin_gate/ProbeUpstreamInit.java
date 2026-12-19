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
 * P3 Mixin decision gate — upstream initialization probe.
 *
 * Verifies on the current JVM / ASM stack:
 * 1. the vendored sponge-mixin 0.8.7 key classes are loadable;
 * 2. MixinBootstrap / MixinEnvironment can actually initialize (a missing service provider or
 * an incompatible ASM level surfaces here as an exact Throwable, recorded as gate evidence);
 * 3. MixinExtras 0.4.1 bootstrap and sugar/injection annotation classes are loadable.
 *
 * Output: one JSON object on stdout. Exit code 0 when the probe ran to completion (even if an
 * engine stage reported an error — the JSON carries that evidence), non-zero only on an
 * unrecoverable probe failure.
 */
package dev.puzzle.mixin_gate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProbeUpstreamInit {

    private static final String[] UPSTREAM_CLASSES = {
            "org.spongepowered.asm.mixin.MixinEnvironment",
            "org.spongepowered.asm.mixin.Mixins",
            "org.spongepowered.asm.launch.MixinBootstrap",
            "org.spongepowered.asm.mixin.transformer.IMixinTransformer",
            "org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory",
            "org.spongepowered.asm.mixin.transformer.ext.Extensions",
            "org.spongepowered.asm.mixin.injection.Inject",
            "org.spongepowered.asm.mixin.injection.Redirect",
            "org.spongepowered.asm.mixin.injection.ModifyArg",
            "org.spongepowered.asm.mixin.injection.ModifyArgs",
            "org.spongepowered.asm.mixin.injection.ModifyVariable",
            "org.spongepowered.asm.mixin.injection.ModifyConstant",
            "org.spongepowered.asm.mixin.injection.At",
            "org.spongepowered.asm.mixin.injection.Slice",
            "org.spongepowered.asm.mixin.injection.Coerce",
            "org.spongepowered.asm.mixin.injection.Group",
            "org.spongepowered.asm.mixin.injection.Surrogate",
            "org.spongepowered.asm.mixin.Overwrite",
            "org.spongepowered.asm.mixin.Shadow",
            "org.spongepowered.asm.mixin.Final",
            "org.spongepowered.asm.mixin.Mutable",
            "org.spongepowered.asm.mixin.Unique",
            "org.spongepowered.asm.mixin.Pseudo",
            "org.spongepowered.asm.mixin.gen.Accessor",
            "org.spongepowered.asm.mixin.gen.Invoker",
            "org.spongepowered.asm.service.IMixinService",
            "org.spongepowered.asm.service.IMixinServiceBootstrap",
    };

    private static final String[] EXTRAS_CLASSES = {
            "com.llamalad7.mixinextras.MixinExtrasBootstrap",
            "com.llamalad7.mixinextras.sugar.Local",
            "com.llamalad7.mixinextras.sugar.Share",
            "com.llamalad7.mixinextras.sugar.Cancellable",
            "com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation",
            "com.llamalad7.mixinextras.injector.ModifyExpressionValue",
            "com.llamalad7.mixinextras.injector.ModifyReceiver",
            "com.llamalad7.mixinextras.injector.ModifyReturnValue",
            "com.llamalad7.mixinextras.injector.v2.WrapWithCondition",
            "com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod",
    };

    public static void main(String[] args) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("probe", "mixin-upstream-init");
        report.put("jvm", jvmInfo());
        report.put("asm", asmInfo());
        report.put("upstreamClasses", presence(UPSTREAM_CLASSES));
        report.put("extrasClasses", presence(EXTRAS_CLASSES));
        report.put("initProbe", probeUpstream());
        report.put("extrasProbe", probeExtras());
        report.put("kernelEngineSelection", probeKernelSelection());
        System.out.println(toJson(report));
    }

    private static Map<String, String> jvmInfo() {
        Map<String, String> jvm = new LinkedHashMap<>();
        jvm.put("javaVersion", System.getProperty("java.version"));
        jvm.put("javaVendor", System.getProperty("java.vendor"));
        jvm.put("specVersion", System.getProperty("java.specification.version"));
        return jvm;
    }

    private static Map<String, Object> asmInfo() {
        Map<String, Object> asm = new LinkedHashMap<>();
        boolean asmPresent;
        int asmMajor = -1;
        try {
            Class<?> opcodes = Class.forName("org.objectweb.asm.Opcodes", false,
                    ProbeUpstreamInit.class.getClassLoader());
            asmPresent = true;
            asmMajor = opcodes.getField("ASM9").getInt(null);
        } catch (Throwable t) {
            asmPresent = false;
        }
        asm.put("orgObjectwebAsmPresent", asmPresent);
        asm.put("asm9Constant", asmMajor);
        return asm;
    }

    private static Map<String, Boolean> presence(String[] classes) {
        Map<String, Boolean> out = new LinkedHashMap<>();
        for (String fqcn : classes) {
            try {
                Class.forName(fqcn, false, ProbeUpstreamInit.class.getClassLoader());
                out.put(fqcn, Boolean.TRUE);
            } catch (Throwable t) {
                out.put(fqcn, Boolean.FALSE);
            }
        }
        return out;
    }

    private static Map<String, Object> probeUpstream() {
        Map<String, Object> stage = new LinkedHashMap<>();
        stage.put("serviceAudit", auditServices());
        stage.put("bareBootstrap", attemptBootstrap(null, null));
        // Production boot explicitly selects the Puzzle bootstrap/service through system
        // properties; retry with those set and record whether upstream can initialize that way.
        stage.put("puzzleServiceBootstrap", attemptBootstrap(
                "dev.puzzle.mixin.PuzzleMixinBootstrap", "dev.puzzle.mixin.PuzzleMixinService"));
        return stage;
    }

    private static Map<String, Object> attemptBootstrap(String bootstrapService, String service) {
        Map<String, Object> attempt = new LinkedHashMap<>();
        String current = "bootstrap";
        try {
            if (bootstrapService != null) {
                System.setProperty("mixin.bootstrapService", bootstrapService);
                System.setProperty("mixin.service", service);
            }
            Class<?> bootstrap = Class.forName("org.spongepowered.asm.launch.MixinBootstrap");
            bootstrap.getMethod("init").invoke(null);
            current = "environment";
            Object env = Class.forName("org.spongepowered.asm.mixin.MixinEnvironment")
                    .getMethod("getDefaultEnvironment").invoke(null);
            current = "environmentVersion";
            String version = (String) env.getClass().getMethod("getVersion").invoke(env);
            attempt.put("status", "ok");
            attempt.put("stage", current);
            attempt.put("environmentVersion", version);
        } catch (Throwable t) {
            Throwable root = rootCause(t);
            attempt.put("status", "error");
            attempt.put("stage", current);
            attempt.put("exception", root.getClass().getName());
            attempt.put("message", String.valueOf(root.getMessage()));
            attempt.put("frames", frames(root, 4));
        }
        return attempt;
    }

    /** Enumerates Mixin service candidates the ServiceLoader sees on this classpath. */
    private static List<Map<String, Object>> auditServices() {
        List<Map<String, Object>> audit = new ArrayList<>();
        audit.add(auditServiceLoader("org.spongepowered.asm.service.IMixinService"));
        audit.add(auditServiceLoader("org.spongepowered.asm.service.IMixinServiceBootstrap"));
        return audit;
    }

    private static Map<String, Object> auditServiceLoader(String serviceFqcn) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("service", serviceFqcn);
        List<Map<String, Object>> candidates = new ArrayList<>();
        try {
            Class<?> serviceClass = Class.forName(serviceFqcn, false,
                    ProbeUpstreamInit.class.getClassLoader());
            java.util.ServiceLoader<?> loader = java.util.ServiceLoader.load(serviceClass,
                    ProbeUpstreamInit.class.getClassLoader());
            for (Object candidate : loader) {
                Map<String, Object> info = new LinkedHashMap<>();
                info.put("class", candidate.getClass().getName());
                try {
                    if (serviceFqcn.endsWith("IMixinService")) {
                        Object valid = candidate.getClass().getMethod("isValid").invoke(candidate);
                        info.put("valid", valid);
                    } else {
                        info.put("loaded", Boolean.TRUE);
                    }
                } catch (Throwable t) {
                    info.put("valid", Boolean.FALSE);
                    info.put("exception", t.getClass().getName());
                    info.put("message", String.valueOf(t.getMessage()));
                }
                candidates.add(info);
            }
        } catch (Throwable t) {
            entry.put("loadError", t.getClass().getName() + ": " + t.getMessage());
        }
        entry.put("candidates", candidates);
        return entry;
    }

    private static Map<String, Object> probeExtras() {
        Map<String, Object> stage = new LinkedHashMap<>();
        try {
            Class<?> bootstrap = Class.forName("com.llamalad7.mixinextras.MixinExtrasBootstrap");
            String version = (String) bootstrap.getMethod("getVersion").invoke(null);
            bootstrap.getMethod("init").invoke(null);
            stage.put("status", "ok");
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

    private static Map<String, Object> probeKernelSelection() {
        Map<String, Object> stage = new LinkedHashMap<>();
        try {
            Class<?> engines = Class.forName("dev.puzzle.kernel.mixin.MixinEngines");
            Object engine = engines.getMethod("engine").invoke(null);
            String name = (String) engine.getClass().getMethod("name").invoke(engine);
            String version = (String) engine.getClass().getMethod("version").invoke(engine);
            boolean available = (boolean) engine.getClass().getMethod("available").invoke(engine);
            boolean enabled = (boolean) engine.getClass().getMethod("isEnabled").invoke(engine);
            stage.put("status", "ok");
            stage.put("selectedEngine", name);
            stage.put("version", version);
            stage.put("available", available);
            stage.put("enabled", enabled);
        } catch (Throwable t) {
            Throwable root = rootCause(t);
            stage.put("status", "error");
            stage.put("exception", root.getClass().getName());
            stage.put("message", String.valueOf(root.getMessage()));
        }
        return stage;
    }

    private static Throwable rootCause(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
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
}
