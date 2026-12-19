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
package dev.puzzle.mixin_gate;

import dev.puzzle.kernel.mixin.self.SelfHookHits;
import dev.puzzle.kernel.mixin.self.SelfMixinDescriptor;
import dev.puzzle.kernel.mixin.self.SelfMixinRegistry;
import dev.puzzle.kernel.mixin.self.SelfMixinScanner;
import dev.puzzle.kernel.mixin.self.SelfNativeInjector;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SelfInjectorSelfTest {

    public static void main(String[] args) {
        Map<String, Object> report = new LinkedHashMap<>();
        List<Map<String, Object>> assertions = new ArrayList<>();
        report.put("probe", "self-injector-selftest");

        try {
            Path classes = Path.of(System.getProperty("selftest.classes"));
            byte[] targetBytes = Files.readAllBytes(classes.resolve("demo/Target.class"));
            byte[] mixinBytes = Files.readAllBytes(classes.resolve("demo/TargetMixin.class"));

            SelfHookHits.reset();
            SelfMixinRegistry.clear();
            SelfNativeInjector.clearReport();

            SelfMixinDescriptor descriptor = SelfMixinScanner.scan(mixinBytes);
            SelfMixinRegistry.register(descriptor);

            SelfNativeInjector injector = new SelfNativeInjector();
            byte[] transformed = injector.transformClassBytes("demo.Target", targetBytes);
            boolean changed = !Arrays.equals(targetBytes, transformed);

            Map<String, Object> inSummary = summarize(targetBytes);
            Map<String, Object> outSummary = summarize(transformed);

            TestLoader loader = new TestLoader(SelfInjectorSelfTest.class.getClassLoader());
            loader.define("demo.Target", transformed);
            loader.define("demo.TargetMixin", mixinBytes);

            Class<?> target = loader.loadClass("demo.Target");
            Object instance = target.getDeclaredConstructor().newInstance();

            Method compute = target.getMethod("compute", String.class);
            compute.invoke(instance, "selftest");
            int headHits = SelfHookHits.count("inject-head");

            Method getter = target.getMethod("getValue");
            Object value = getter.invoke(instance);

            Method invoker = target.getMethod("callSecret");
            Object secret = invoker.invoke(instance);

            assertions.add(check("transformed bytes differ from input", changed));
            assertions.add(check("HEAD hook fired exactly once", headHits == 1));
            assertions.add(check("generated accessor returns shadowed field",
                    value instanceof Integer && (Integer) value == 7));
            assertions.add(check("generated invoker calls private method",
                    Boolean.TRUE.equals(secret)));

            Map<String, Object> accessor = new LinkedHashMap<>();
            accessor.put("method", "getValue");
            accessor.put("result", value);
            Map<String, Object> invokerReport = new LinkedHashMap<>();
            invokerReport.put("method", "callSecret");
            invokerReport.put("result", secret);

            report.put("changed", changed);
            report.put("hookHits", Map.of("inject-head", headHits));
            report.put("accessor", accessor);
            report.put("invoker", invokerReport);
            report.put("structural", Map.of(
                    "input", inSummary,
                    "output", outSummary,
                    "methodsAdded", outSummary.get("methodCount"),
                    "methodsInput", inSummary.get("methodCount")));
            report.put("unresolved", SelfNativeInjector.unresolvedReport());
        } catch (Throwable t) {
            report.put("error", describe(t));
            assertions.add(check("self-test ran without exception", false));
        }

        boolean passed = true;
        for (Map<String, Object> assertion : assertions) {
            if (!Boolean.TRUE.equals(assertion.get("passed"))) {
                passed = false;
            }
        }
        report.put("assertions", assertions);
        report.put("passed", passed);
        System.out.println(toJson(report));
        System.exit(passed ? 0 : 1);
    }

    // --- assertions -------------------------------------------------------------------------

    private static Map<String, Object> check(String name, boolean ok) {
        Map<String, Object> assertion = new LinkedHashMap<>();
        assertion.put("name", name);
        assertion.put("passed", ok);
        return assertion;
    }

    // --- structural summary -----------------------------------------------------------------

    private static Map<String, Object> summarize(byte[] bytes) {
        Map<String, Object> s = new LinkedHashMap<>();
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int instructions = 0;
        for (MethodNode method : node.methods) {
            instructions += method.instructions.size();
        }
        s.put("methodCount", node.methods.size());
        s.put("fieldCount", node.fields.size());
        s.put("instructionCount", instructions);
        List<String> methods = new ArrayList<>();
        for (MethodNode method : node.methods) {
            methods.add(method.access + " " + method.name + method.desc);
        }
        List<String> fields = new ArrayList<>();
        for (FieldNode field : node.fields) {
            fields.add(field.access + " " + field.name + " " + field.desc);
        }
        s.put("methods", methods);
        s.put("fields", fields);
        return s;
    }

    // --- child loader ------------------------------------------------------------------------

    private static final class TestLoader extends ClassLoader {
        private final Map<String, byte[]> bytes = new HashMap<>();

        TestLoader(ClassLoader parent) {
            super(parent);
        }

        void define(String name, byte[] classBytes) {
            bytes.put(name, classBytes.clone());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve)
                throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded == null && name.startsWith("demo.")) {
                    loaded = findClass(name);
                }
                if (loaded == null) {
                    loaded = super.loadClass(name, resolve);
                }
                if (resolve) {
                    resolveClass(loaded);
                }
                return loaded;
            }
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] classBytes = bytes.get(name);
            if (classBytes == null) {
                throw new ClassNotFoundException(name);
            }
            return defineClass(name, classBytes, 0, classBytes.length);
        }
    }

    // --- reporting helpers -------------------------------------------------------------------

    private static Map<String, Object> describe(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("exception", root.getClass().getName());
        info.put("message", String.valueOf(root.getMessage()));
        return info;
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

    private SelfInjectorSelfTest() {
    }
}
