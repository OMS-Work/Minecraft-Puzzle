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
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Adds the handful of NeoForge members that patched vanilla item classes are missing. */
public final class ItemCodecCompat {

    private static final String INGREDIENT = "net/minecraft/world/item/crafting/Ingredient";
    private static final String CUSTOM = "net/neoforged/neoforge/common/crafting/ICustomIngredient";
    private static final String BRIDGE = "net/neoforged/neoforge/common/crafting/IngredientBridge";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String SWORD = "net/minecraft/world/item/SwordItem";
    private static final String TIER = "Lnet/minecraft/world/item/Tier;";
    private static final String MODIFIERS = "Lnet/minecraft/world/item/component/ItemAttributeModifiers;";
    private static final String CODEC = "Lcom/mojang/serialization/Codec;";
    private static final String MAP_CODEC = "Lcom/mojang/serialization/MapCodec;";
    private static final String STREAM_CODEC = "Lnet/minecraft/network/codec/StreamCodec;";
    private static final String VALUE = INGREDIENT + "$Value";
    private static final String ITEM_VALUE = INGREDIENT + "$ItemValue";
    private static final String TAG_VALUE = INGREDIENT + "$TagValue";
    private static final String STREAM = "Ljava/util/stream/Stream;";

    private ItemCodecCompat() {
    }

    public static boolean appliesTo(String name) {
        String internal = name.replace('.', '/');
        return INGREDIENT.equals(internal) || SWORD.equals(internal)
                || VALUE.equals(internal) || ITEM_VALUE.equals(internal) || TAG_VALUE.equals(internal);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internal = name.replace('.', '/');
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed;
        if (INGREDIENT.equals(internal)) {
            changed = ingredient(node);
        } else if (SWORD.equals(internal)) {
            changed = sword(node);
        } else {
            changed = ingredientValue(node);
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Preserve deferred tag resolution and the custom predicate instead of flattening to stacks. */
    private static boolean ingredient(ClassNode node) {
        if (node.interfaces.contains(BRIDGE) || node.fields.stream().anyMatch(f -> f.name.equals("LIST_CODEC_NONEMPTY"))) {
            return false;
        }
        node.interfaces.add(BRIDGE);
        node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "puzzle$custom", "L" + CUSTOM + ";", null, null));
        MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(L" + CUSTOM + ";)V", null, null);
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/stream/Stream", "empty", "()Ljava/util/stream/Stream;", true);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, INGREDIENT, "<init>", "(Ljava/util/stream/Stream;)V", false);
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitVarInsn(Opcodes.ALOAD, 1);
        ctor.visitFieldInsn(Opcodes.PUTFIELD, INGREDIENT, "puzzle$custom", "L" + CUSTOM + ";");
        ctor.visitInsn(Opcodes.RETURN);
        node.methods.add(ctor);
        MethodNode getter = new MethodNode(Opcodes.ACC_PUBLIC, "getCustomIngredient", "()L" + CUSTOM + ";", null, null);
        getter.visitVarInsn(Opcodes.ALOAD, 0);
        getter.visitFieldInsn(Opcodes.GETFIELD, INGREDIENT, "puzzle$custom", "L" + CUSTOM + ";");
        getter.visitInsn(Opcodes.ARETURN);
        node.methods.add(getter);
        MethodNode hash = new MethodNode(Opcodes.ACC_PUBLIC, "hashCode", "()I", null, null);
        hash.visitVarInsn(Opcodes.ALOAD, 0);
        hash.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "hash", "(L" + INGREDIENT + ";)I", true);
        hash.visitInsn(Opcodes.IRETURN);
        node.methods.add(hash);
        node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                "MAP_CODEC_NONEMPTY", MAP_CODEC, null, null));
        addIngredientMethods(node);

        for (MethodNode method : node.methods) {
            if (method.name.equals("<clinit>")) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn instanceof FieldInsnNode put && put.getOpcode() == Opcodes.PUTSTATIC
                            && (put.name.equals("CODEC") || put.name.equals("CODEC_NONEMPTY"))) {
                        method.instructions.insertBefore(put, new MethodInsnNode(Opcodes.INVOKESTATIC,
                                BRIDGE, "extend", "(" + CODEC + ")" + CODEC, true));
                    } else if (insn.getOpcode() == Opcodes.RETURN) {
                        method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                                BRIDGE, "ingredientMapCodec", "()" + MAP_CODEC, true));
                        method.instructions.insertBefore(insn, new FieldInsnNode(Opcodes.PUTSTATIC,
                                INGREDIENT, "MAP_CODEC_NONEMPTY", MAP_CODEC));
                        method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC,
                                BRIDGE, "contentsStreamCodec", "()" + STREAM_CODEC, true));
                        method.instructions.insertBefore(insn, new FieldInsnNode(Opcodes.PUTSTATIC,
                                INGREDIENT, "CONTENTS_STREAM_CODEC", STREAM_CODEC));
                        addListCodec(node, method, insn, "LIST_CODEC", false);
                        addListCodec(node, method, insn, "LIST_CODEC_NONEMPTY", true);
                    }
                }
            } else if (method.name.equals("equals")) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn instanceof MethodInsnNode call && call.owner.equals("java/util/Arrays")
                            && call.name.equals("equals")) {
                        method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 0));
                        method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 2));
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "equal",
                                "([Ljava/lang/Object;[Ljava/lang/Object;L" + BRIDGE + ";L" + BRIDGE + ";)Z", true));
                    }
                }
            } else if (method.name.equals("getItems") || method.name.equals("isEmpty")
                    || (method.name.equals("test") && method.desc.equals("(" + STACK + ")Z"))) {
                customPredicate(method);
            }
        }
        return true;
    }

    private static void addIngredientMethods(ClassNode node) {
        addDelegate(node, "isCustom", "()Z", "custom", "(L" + INGREDIENT + ";)Z");
        addDelegate(node, "isSimple", "()Z", "simple", "(L" + INGREDIENT + ";)Z");
        addDelegate(node, "hasNoItems", "()Z", "noItems", "(L" + INGREDIENT + ";)Z");
        if (node.methods.stream().noneMatch(m -> m.name.equals("getValues"))) {
            MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getValues",
                    "()[L" + VALUE + ";", null, null);
            method.visitVarInsn(Opcodes.ALOAD, 0);
            method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "valuesRaw",
                    "(L" + INGREDIENT + ";)[Ljava/lang/Object;", true);
            method.visitTypeInsn(Opcodes.CHECKCAST, "[L" + VALUE + ";");
            method.visitInsn(Opcodes.ARETURN);
            node.methods.add(method);
        }
        if (node.methods.stream().noneMatch(m -> m.name.equals("fromValues"))) {
            MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "fromValues",
                    "(" + STREAM + ")L" + INGREDIENT + ";", null, null);
            method.visitVarInsn(Opcodes.ALOAD, 0);
            method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "fromValues",
                    "(" + STREAM + ")L" + INGREDIENT + ";", true);
            method.visitInsn(Opcodes.ARETURN);
            node.methods.add(method);
        }
    }

    private static void addDelegate(ClassNode node, String name, String desc, String bridgeName, String bridgeDesc) {
        if (node.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.equals(desc))) {
            return;
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, bridgeName, bridgeDesc, true);
        method.visitInsn(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN));
        node.methods.add(method);
    }

    /** NeoForge exposes Ingredient.Value as public and adds MapCodec fields. */
    private static boolean ingredientValue(ClassNode node) {
        if (node.fields.stream().anyMatch(f -> f.name.equals("MAP_CODEC"))) {
            return false;
        }
        node.access |= Opcodes.ACC_PUBLIC;
        node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                "MAP_CODEC", MAP_CODEC, null, null));
        MethodNode clinit = null;
        for (MethodNode method : node.methods) {
            if (method.name.equals("<clinit>")) {
                clinit = method;
            }
        }
        if (clinit == null) {
            return false;
        }
        AbstractInsnNode ret = null;
        for (AbstractInsnNode insn : clinit.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.RETURN) {
                ret = insn;
            }
        }
        if (ret == null) {
            return false;
        }
        clinit.instructions.insertBefore(ret, new FieldInsnNode(Opcodes.GETSTATIC, node.name, "CODEC", CODEC));
        clinit.instructions.insertBefore(ret, new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/mojang/serialization/MapCodec", "assumeMapUnsafe", "(" + CODEC + ")" + MAP_CODEC, false));
        clinit.instructions.insertBefore(ret, new FieldInsnNode(Opcodes.PUTSTATIC, node.name, "MAP_CODEC", MAP_CODEC));
        return true;
    }

    private static void customPredicate(MethodNode method) {
        InsnList code = new InsnList();
        LabelNode vanilla = new LabelNode();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, INGREDIENT, "puzzle$custom", "L" + CUSTOM + ";"));
        code.add(new JumpInsnNode(Opcodes.IFNULL, vanilla));
        if (method.name.equals("isEmpty")) {
            code.add(new InsnNode(Opcodes.ICONST_0));
            code.add(new InsnNode(Opcodes.IRETURN));
        } else {
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new FieldInsnNode(Opcodes.GETFIELD, INGREDIENT, "puzzle$custom", "L" + CUSTOM + ";"));
            if (method.name.equals("test")) {
                code.add(new VarInsnNode(Opcodes.ALOAD, 1));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "test",
                        "(L" + CUSTOM + ";" + STACK + ")Z", true));
                code.add(new InsnNode(Opcodes.IRETURN));
            } else {
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "items",
                        "(L" + CUSTOM + ";)[" + STACK, true));
                code.add(new InsnNode(Opcodes.ARETURN));
            }
        }
        code.add(vanilla);
        code.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        method.instructions.insert(code);
    }

    private static void addListCodec(ClassNode node, MethodNode clinit, AbstractInsnNode end,
                                     String name, boolean nonEmpty) {
        node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                name, CODEC, null, null));
        clinit.instructions.insertBefore(end, new FieldInsnNode(Opcodes.GETSTATIC, INGREDIENT, "CODEC_NONEMPTY", CODEC));
        clinit.instructions.insertBefore(end, new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/mojang/serialization/Codec", "list", "(" + CODEC + ")" + CODEC, true));
        if (nonEmpty) {
            clinit.instructions.insertBefore(end, new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/minecraft/util/ExtraCodecs", "nonEmptyList", "(" + CODEC + ")" + CODEC, false));
        }
        clinit.instructions.insertBefore(end, new FieldInsnNode(Opcodes.PUTSTATIC, INGREDIENT, name, CODEC));
    }

    /** NeoForge adds a float based {@code SwordItem.createAttributes} overload. */
    private static boolean sword(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (method.name.equals("createAttributes") && method.desc.equals("(" + TIER + "FF)" + MODIFIERS)) {
                return false;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "createAttributes",
                "(" + TIER + "FF)" + MODIFIERS, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.F2I));
        method.instructions.add(new VarInsnNode(Opcodes.FLOAD, 2));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SWORD, "createAttributes",
                "(" + TIER + "IF)" + MODIFIERS, false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(method);
        return true;
    }
}
