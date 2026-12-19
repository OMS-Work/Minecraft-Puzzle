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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge serves block colours from a {@code Map<Block, BlockColor>} field named {@code blockColors} (Aether and PuzzlesLib read it through {@code @Accessor} mixins compiled against that layout),… */
public final class BlockColorsCompat {

    private static final String TARGET = "net.minecraft.client.color.block.BlockColors";
    private static final String INTERNAL = "net/minecraft/client/color/block/BlockColors";
    private static final String ID_MAPPER_DESC = "Lnet/minecraft/core/IdMapper;";
    private static final String MAP_DESC = "Ljava/util/Map;";
    private static final String RENAMED = "puzzle$idMapper";

    private BlockColorsCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean renamed = false;
        for (FieldNode field : node.fields) {
            if ("blockColors".equals(field.name) && ID_MAPPER_DESC.equals(field.desc)) {
                field.name = RENAMED;
                renamed = true;
            }
        }
        if (!renamed) {
            return bytes;
        }
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode field && INTERNAL.equals(field.owner)
                        && "blockColors".equals(field.name) && ID_MAPPER_DESC.equals(field.desc)) {
                    field.name = RENAMED;
                }
            }
        }
        node.visitField(Opcodes.ACC_PRIVATE, "blockColors", MAP_DESC,
                "Ljava/util/Map<Lnet/minecraft/world/level/block/Block;Lnet/minecraft/client/color/block/BlockColor;>;",
                null).visitEnd();
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name) && "()V".equals(method.desc)) {
                AbstractInsnNode ret = method.instructions.getLast();
                while (ret != null && ret.getOpcode() != Opcodes.RETURN) {
                    ret = ret.getPrevious();
                }
                InsnList init = new InsnList();
                init.add(new VarInsnNode(Opcodes.ALOAD, 0));
                init.add(new TypeInsnNode(Opcodes.NEW, "java/util/LinkedHashMap"));
                init.add(new InsnNode(Opcodes.DUP));
                init.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/util/LinkedHashMap",
                        "<init>", "()V", false));
                init.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "blockColors", MAP_DESC));
                if (ret != null) {
                    method.instructions.insertBefore(ret, init);
                } else {
                    method.instructions.add(init);
                    method.instructions.add(new InsnNode(Opcodes.RETURN));
                }
                break;
            }
        }
        boolean bridged = false;
        for (MethodNode method : node.methods) {
            if (!"register".equals(method.name)
                    || !"(Lnet/minecraft/client/color/block/BlockColor;[Lnet/minecraft/world/level/block/Block;)V".equals(method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/BlockColorsCompat", "register",
                    "(Ljava/lang/Object;Ljava/lang/Object;[Ljava/lang/Object;)V",
                    false));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            bridged = true;
            break;
        }
        if (!bridged) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: BlockColors map view added");
        return writer.toByteArray();
    }

    /** Vanilla {@code register} semantics plus the NeoForge map mirror. */
    public static void register(Object self, Object color, Object[] blocks) {
        if (self == null || color == null || blocks == null) {
            return;
        }
        try {
            ClassLoader loader = self.getClass().getClassLoader();
            java.lang.reflect.Field mapperField = self.getClass().getDeclaredField(RENAMED);
            mapperField.setAccessible(true);
            Object mapper = mapperField.get(self);
            java.lang.reflect.Field mapField = self.getClass().getDeclaredField("blockColors");
            mapField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.Map<Object, Object> map = (java.util.Map<Object, Object>) mapField.get(self);
            Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries", false, loader);
            Object blockRegistry = registries.getField("BLOCK").get(null);
            java.lang.reflect.Method getId = blockRegistry.getClass().getMethod("getId", Object.class);
            java.lang.reflect.Method addMapping = mapper.getClass().getMethod("addMapping",
                    Object.class, int.class);
            for (Object block : blocks) {
                if (block == null) {
                    continue;
                }
                int id = (Integer) getId.invoke(blockRegistry, block);
                addMapping.invoke(mapper, color, id);
                if (map != null) {
                    map.put(block, color);
                }
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] compat: BlockColors.register failed: " + failure);
        }
    }
}
