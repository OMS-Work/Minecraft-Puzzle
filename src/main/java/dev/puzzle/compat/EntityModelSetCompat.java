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

/** NeoForge lets mods register entity model layers through an event; the Java classes read the vanilla {@code LayerDefinitions.createRoots()} map instead, and some NeoForge-patched lookups can miss… */
public final class EntityModelSetCompat {

    private static final String TARGET = "net.minecraft.client.model.geom.EntityModelSet";
    private static final String SELF = "dev/puzzle/compat/EntityModelSetCompat";

    private static volatile ClassLoader gameLoader;

    private EntityModelSetCompat() {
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
            if (!"bakeLayer".equals(method.name) || !method.desc.startsWith("(Lnet/minecraft/client/model/geom/ModelLayerLocation;)")) {
                continue;
            }
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SELF, "ensure",
                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
            method.instructions.insert(hook);
            changed = true;
            break;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: entity model layer fallback installed on EntityModelSet.bakeLayer");
        return writer.toByteArray();
    }

    /** Supplies a layer definition for {@code bakeLayer} when the vanilla map has none. */
    @SuppressWarnings("unchecked")
    public static void ensure(Object modelSet, Object location) {
        try {
            Class<?> type = modelSet.getClass();
            java.lang.reflect.Field field = type.getDeclaredField("roots");
            field.setAccessible(true);
            java.util.Map<Object, Object> roots = (java.util.Map<Object, Object>) field.get(modelSet);
            if (roots == null) {
                return;
            }
            if (roots.get(location) != null) {
                return;
            }
            ClassLoader loader = gameLoader;
            if (loader == null) {
                return;
            }
            Class<?> registry = Class.forName("net.neoforged.neoforge.client.event.RendererRegistry", false, loader);
            java.util.Map<Object, java.util.function.Supplier<?>> layers =
                    (java.util.Map<Object, java.util.function.Supplier<?>>) registry.getField("LAYERS").get(null);
            java.util.function.Supplier<?> supplier = layers.get(location);
            Object definition = null;
            if (supplier != null) {
                try {
                    definition = supplier.get();
                } catch (Throwable ignored) {
                    // Fall back to the standard skeleton below.
                }
            }
            if (definition == null) {
                definition = emptyDefinition(loader);
            }
            if (definition == null) {
                return;
            }
            try {
                roots.put(location, definition);
            } catch (UnsupportedOperationException immutable) {
                java.util.Map<Object, Object> copy = new java.util.HashMap<>(roots);
                copy.put(location, definition);
                field.set(modelSet, copy);
            }
        } catch (Throwable ignored) {
        }
    }

    private static final String[] STANDARD_PARTS = {"head", "hat", "body", "jacket",
            "right_arm", "left_arm", "right_sleeve", "left_sleeve",
            "right_leg", "left_leg", "right_pants", "left_pants",
            "Head", "Body", "Ears", "Snout", "RightArm", "LeftArm", "RightLeg", "LeftLeg",
            "Hat", "Jacket", "RightSleeve", "LeftSleeve", "RightPants", "LeftPants",
            "Tail", "Wings", "Horn"};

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
