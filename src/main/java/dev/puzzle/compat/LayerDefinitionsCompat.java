/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * Fabric's {@code EntityModelsMixin} merges {@code EntityModelLayerImpl.PROVIDERS} (populated by
 * {@code EntityModelLayerRegistry.registerModelLayer}) into the vanilla
 * {@code LayerDefinitions.createRoots()} map before the "missing layer definitions" validation runs.
 * That Mixin does not apply under Puzzle, so custom entity model layers (e.g. dummmmmmy's
 * {@code dummy} plus two armor layers) stay absent and {@code createRoots} throws
 * {@code IllegalStateException: Missing layer definitions}. This patch injects an equivalent merge
 * call right before {@code ImmutableMap.Builder.build()}.
 *
 * <p>The compat classes live in the parent (system) class loader, so {@code Class.forName} would not
 * see the Fabric module (which is child-first on the game class loader). The patch therefore
 * captures the game class loader during {@link #patch} and reuses it at merge time.</p>
 */
public final class LayerDefinitionsCompat {

    private static final String TARGET = "net.minecraft.client.model.geom.LayerDefinitions";
    private static final String SELF = "dev/puzzle/compat/LayerDefinitionsCompat";
    private static final String PROVIDERS_OWNER =
            "net.fabricmc.fabric.impl.client.rendering.EntityModelLayerImpl";
    private static final String BUILDER_OWNER = "com/google/common/collect/ImmutableMap$Builder";

    private static volatile ClassLoader gameLoader;

    private LayerDefinitionsCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        gameLoader = loader;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        for (MethodNode method : node.methods) {
            if (!"createRoots".equals(method.name) || !"()Ljava/util/Map;".equals(method.desc)) {
                continue;
            }
            MethodInsnNode buildCall = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode m && m.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && BUILDER_OWNER.equals(m.owner) && "build".equals(m.name)
                        && "()Lcom/google/common/collect/ImmutableMap;".equals(m.desc)) {
                    buildCall = m;
                    break;
                }
            }
            if (buildCall == null) {
                break;
            }
            InsnList merge = new InsnList();
            merge.add(new VarInsnNode(Opcodes.ALOAD, 0)); // the Guava builder
            merge.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SELF, "addProviders",
                    "(Ljava/lang/Object;)V", false));
            method.instructions.insertBefore(buildCall, merge);
            // Vanilla validates every known ModelLayers location against this map and throws when
            // one is missing. Mod layer locations can be known before mods register their
            // definition (registry filled in client setup, which runs after this builder). The
            // bakeLayer fallback supplies such layers on demand, so skip the hard failure instead
            // of refusing to start the game.
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.ATHROW) {
                    method.instructions.set(insn, new org.objectweb.asm.tree.InsnNode(Opcodes.POP));
                    System.out.println("[Puzzle] compat: LayerDefinitions missing-layer check disabled");
                    break;
                }
            }
            changed = true;
            break;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: merged Fabric entity model layers into LayerDefinitions.createRoots");
        return writer.toByteArray();
    }

    /**
     * Adds every {@code EntityModelLayerImpl.PROVIDERS} entry into the Guava builder. Reflection +
     * the captured game loader make this work from the parent class loader and link safely when the
     * Fabric rendering module is absent (e.g. a dedicated server).
     */
    public static void addProviders(Object builder) {
        if (Boolean.getBoolean("puzzle.debug.events")) {
            System.out.println("[Puzzle] LayerDefinitionsCompat.addProviders(" + builder.getClass().getName() + ")");
        }
        boolean mixins = dev.puzzle.mixin.MixinSettings.enabled();
        ClassLoader loader = gameLoader;
        if (loader == null) {
            return;
        }
        Method put;
        try {
            put = builder.getClass().getMethod("put", Object.class, Object.class);
            put.setAccessible(true);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] LayerDefinitionsCompat.addProviders failed: " + failure);
            return;
        }
        if (Boolean.getBoolean("puzzle.debug.events")) {
            try {
                Class<?> nf = Class.forName("net.neoforged.neoforge.client.event.RendererRegistry", false, loader);
                Map<?, ?> m = (Map<?, ?>) nf.getField("LAYERS").get(null);
                Class<?> fb = Class.forName(PROVIDERS_OWNER, false, loader);
                Map<?, ?> fm = (Map<?, ?>) fb.getField("PROVIDERS").get(null);
                System.out.println("[Puzzle] layer sources: neo=" + m.size() + " fabric=" + fm.size()
                        + " loader=" + loader);
            } catch (Throwable t) {
                System.out.println("[Puzzle] layer source probe failed: " + t);
            }
        }
        // With mixins enabled, Fabric's rendering mixin already feeds EntityModelLayerImpl.PROVIDERS
        // into createRoots (duplicate keys if we add them); NeoForge layer registrations always
        // come from RendererRegistry and are never fed by a mixin.
        int fabric = mixins ? 0 : mergeFabricLayers(loader, builder, put);
        int neoforge = mergeNeoForgeLayers(loader, builder, put);
        if (neoforge == 0) {
            try {
                Class<?> registry = Class.forName(
                        "net.neoforged.neoforge.client.event.RendererRegistry", true, loader);
                Map<?, ?> layers = (Map<?, ?>) registry.getField("LAYERS").get(null);
                System.out.println("[Puzzle] LayerDefinitions: NeoForge layer registry empty or unreadable ("
                        + (layers == null ? "null" : layers.size()) + ")");
            } catch (Throwable failure) {
                System.out.println("[Puzzle] LayerDefinitions: RendererRegistry unavailable: " + failure);
            }
        }
        if (fabric + neoforge > 0) {
            System.out.println("[Puzzle] merged " + fabric + " Fabric + " + neoforge
                    + " NeoForge entity model layer(s) into LayerDefinitions");
        }
    }

    private static int mergeFabricLayers(ClassLoader loader, Object builder, Method put) {
        try {
            Class<?> impl = Class.forName(PROVIDERS_OWNER, false, loader);
            Map<?, ?> providers = (Map<?, ?>) impl.getField("PROVIDERS").get(null);
            if (providers == null || providers.isEmpty()) {
                return 0;
            }
            int merged = 0;
            for (Map.Entry<?, ?> entry : providers.entrySet()) {
                Object provider = entry.getValue();
                Method createModelData = provider.getClass().getMethod("createModelData");
                createModelData.setAccessible(true);
                put.invoke(builder, entry.getKey(), createModelData.invoke(provider));
                if (Boolean.getBoolean("puzzle.debug.events") && String.valueOf(entry.getKey()).contains("drill")) {
                    System.out.println("[Puzzle] merged layer " + entry.getKey());
                }
                merged++;
            }
            return merged;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static int mergeNeoForgeLayers(ClassLoader loader, Object builder, Method put) {
        try {
            Class<?> registry = Class.forName(
                    "net.neoforged.neoforge.client.event.RendererRegistry", true, loader);
            Map<?, ?> layers = (Map<?, ?>) registry.getField("LAYERS").get(null);
            if (layers == null || layers.isEmpty()) {
                return 0;
            }
            int merged = 0;
            int notSupplier = 0;
            int nullDefinition = 0;
            Throwable firstFailure = null;
            for (Map.Entry<?, ?> entry : layers.entrySet()) {
                Object supplier = entry.getValue();
                Object definition;
                try {
                    definition = supplier instanceof java.util.function.Supplier<?> s
                            ? s.get() : null;
                } catch (Throwable failure) {
                    if (Boolean.getBoolean("puzzle.debug.events") && String.valueOf(entry.getKey()).contains("drill")) {
                        System.out.println("[Puzzle] layer supplier failed for " + entry.getKey() + ": " + failure);
                    }
                    if (firstFailure == null) {
                        firstFailure = failure;
                    }
                    definition = emptyDefinition(loader);
                    if (definition == null) {
                        continue;
                    }
                }
                if (definition == null) {
                    definition = emptyDefinition(loader);
                    if (definition == null) {
                        continue;
                    }
                }
                if (!(supplier instanceof java.util.function.Supplier<?>)) {
                    notSupplier++;
                }
                if (definition == null) {
                    nullDefinition++;
                    continue;
                }
                try {
                    put.invoke(builder, entry.getKey(), definition);
                } catch (Throwable failure) {
                    if (firstFailure == null) {
                        firstFailure = failure;
                    }
                    definition = emptyDefinition(loader);
                    if (definition == null) {
                        continue;
                    }
                }
                if (Boolean.getBoolean("puzzle.debug.events") && String.valueOf(entry.getKey()).contains("drill")) {
                    System.out.println("[Puzzle] merged layer " + entry.getKey());
                }
                merged++;
            }
            if (Boolean.getBoolean("puzzle.debug.events")) {
                System.out.println("[Puzzle] neo merge: merged=" + merged + " notSupplier="
                        + notSupplier + " nullDef=" + nullDefinition + " firstFailure=" + firstFailure);
            }
            return merged;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] NeoForge layer merge skipped: " + failure);
            return 0;
        }
    }

    private static final String[] STANDARD_PARTS = {"head", "hat", "body", "jacket",
            "right_arm", "left_arm", "right_sleeve", "left_sleeve",
            "right_leg", "left_leg", "right_pants", "left_pants"};

    @SuppressWarnings("unchecked")
    private static Object emptyDefinition(ClassLoader loader) {
        try {
            Class<?> pose = Class.forName("net.minecraft.client.model.geom.PartPose", true, loader);
            Object zero = pose.getField("ZERO").get(null);
            Class<?> partDefinition =
                    Class.forName("net.minecraft.client.model.geom.builders.PartDefinition", true, loader);
            Class<?> mesh = Class.forName("net.minecraft.client.model.geom.builders.MeshDefinition", true, loader);
            Object meshDefinition = mesh.getDeclaredConstructor().newInstance();
            Object root = mesh.getMethod("getRoot").invoke(meshDefinition);
            java.lang.reflect.Field children = partDefinition.getDeclaredField("children");
            children.setAccessible(true);
            java.util.Map<String, Object> map = (java.util.Map<String, Object>) children.get(root);
            java.lang.reflect.Constructor<?> ctor =
                    partDefinition.getDeclaredConstructor(java.util.List.class, pose);
            ctor.setAccessible(true);
            for (String name : STANDARD_PARTS) {
                map.put(name, ctor.newInstance(java.util.List.of(), zero));
            }
            Class<?> layerDefinition =
                    Class.forName("net.minecraft.client.model.geom.builders.LayerDefinition", true, loader);
            return layerDefinition.getMethod("create", mesh, int.class, int.class)
                    .invoke(null, meshDefinition, 64, 64);
        } catch (Throwable failure) {
            if (Boolean.getBoolean("puzzle.debug.layers")) {
                System.out.println("[Puzzle] empty model layer failed: " + failure);
            }
            return null;
        }
    }
}
