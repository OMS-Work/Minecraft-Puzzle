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
package dev.puzzle.transform;

import dev.puzzle.adapter.ModDescriptor;
import dev.puzzle.api.transform.AsmTransformer;
import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/** Discovers mod-provided {@link AsmTransformer}s from {@code META-INF/services}. */
public final class ModAsmTransformers {

    public static final String SERVICE_FILE = "META-INF/services/dev.puzzle.api.transform.AsmTransformer";
    public static final String COREMOD_SERVICE = "META-INF/services/net.neoforged.neoforgespi.coremod.ICoreMod";
    public static final String FORGE_COREMOD_SERVICE = "META-INF/services/net.minecraftforge.forgespi.coremod.ICoreMod";

    private ModAsmTransformers() {
    }

    public static List<ClassTransformer> discover(List<ModDescriptor> mods, List<Path> nested,
                                                  ClassLoader loader) {
        Map<String, String> providers = new LinkedHashMap<>();
        Map<String, String> coreMods = new LinkedHashMap<>();
        Map<String, String> forgeCoreMods = new LinkedHashMap<>();
        for (ModDescriptor mod : mods) {
            collect(mod.jar(), mod.id(), SERVICE_FILE, providers);
            collect(mod.jar(), mod.id(), COREMOD_SERVICE, coreMods);
            collect(mod.jar(), mod.id(), FORGE_COREMOD_SERVICE, forgeCoreMods);
        }
        for (Path jar : nested) {
            collect(jar, "nested", SERVICE_FILE, providers);
            collect(jar, "nested", COREMOD_SERVICE, coreMods);
            collect(jar, "nested", FORGE_COREMOD_SERVICE, forgeCoreMods);
        }
        List<ClassTransformer> result = new ArrayList<>();
        for (Map.Entry<String, String> provider : providers.entrySet()) {
            String className = provider.getKey();
            try {
                Class<?> type = Class.forName(className, true, loader);
                Object instance = type.getDeclaredConstructor().newInstance();
                if (instance instanceof AsmTransformer transformer) {
                    result.add(new Adapter(transformer, provider.getValue()));
                } else {
                    System.out.println("[Puzzle] mod ASM transformer " + className
                            + " does not implement dev.puzzle.api.transform.AsmTransformer");
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] mod ASM transformer failed to load: " + className + " -> " + failure);
            }
        }
        for (Map.Entry<String, String> coreMod : coreMods.entrySet()) {
            String className = coreMod.getKey();
            try {
                Class<?> type = Class.forName(className, true, loader);
                Object instance = type.getDeclaredConstructor().newInstance();
                if (instance instanceof net.neoforged.neoforgespi.coremod.ICoreMod core) {
                    var wrapped = ModLauncherTransformerAdapter.wrap(core, "coremod:" + coreMod.getValue());
                    result.addAll(wrapped);
                } else {
                    System.out.println("[Puzzle] coremod " + className
                            + " does not implement net.neoforged.neoforgespi.coremod.ICoreMod");
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] coremod failed to load: " + className + " -> " + failure);
            }
        }
        for (Map.Entry<String, String> coreMod : forgeCoreMods.entrySet()) {
            String className = coreMod.getKey();
            try {
                Class<?> type = Class.forName(className, true, loader);
                Object instance = type.getDeclaredConstructor().newInstance();
                if (instance instanceof net.minecraftforge.forgespi.coremod.ICoreMod core) {
                    result.addAll(ModLauncherTransformerAdapter.wrapForge(core,
                            "coremod:" + coreMod.getValue()));
                } else {
                    System.out.println("[Puzzle] coremod " + className
                            + " does not implement net.minecraftforge.forgespi.coremod.ICoreMod");
                }
            } catch (Throwable failure) {
                System.out.println("[Puzzle] coremod failed to load: " + className + " -> " + failure);
            }
        }
        if (!result.isEmpty()) {
            System.out.println("[Puzzle] discovered " + result.size() + " mod transformer(s)");
        }
        return result;
    }

    private static void collect(Path jar, String owner, String serviceFile, Map<String, String> providers) {
        if (jar == null || !Files.isRegularFile(jar)) {
            return;
        }
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entry = zip.getEntry(serviceFile);
            if (entry == null) {
                return;
            }
            String text = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
            for (String line : text.split("\\R")) {
                String name = line.trim();
                int comment = name.indexOf('#');
                if (comment >= 0) {
                    name = name.substring(0, comment).trim();
                }
                if (!name.isEmpty()) {
                    providers.putIfAbsent(name, owner);
                }
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] failed to scan " + serviceFile + " in " + jar + ": " + failure);
        }
    }

    private static final class Adapter implements ClassTransformer {
        private final AsmTransformer delegate;
        private final String owner;
        private final String serviceName;

        private Adapter(AsmTransformer delegate, String owner) {
            this.delegate = delegate;
            this.owner = "mod:" + owner;
            String name;
            try {
                name = delegate.name();
            } catch (Throwable ignored) {
                name = delegate.getClass().getSimpleName();
            }
            this.serviceName = name == null || name.isBlank() ? delegate.getClass().getName() : name;
        }

        @Override
        public TransformStage stage() {
            TransformStage stage = delegate.stage();
            return stage == null ? TransformStage.PATCH : stage;
        }

        @Override
        public int priority() {
            return delegate.priority();
        }

        @Override
        public String owner() {
            return owner;
        }

        @Override
        public String name() {
            return serviceName;
        }

        @Override
        public boolean appliesTo(String name) {
            try {
                return delegate.appliesTo(name);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] mod ASM transformer " + serviceName + " appliesTo failed: " + failure);
                return false;
            }
        }

        @Override
        public byte[] transform(String name, byte[] bytes) {
            return delegate.transform(name, bytes);
        }
    }
}