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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Adds NeoForge's/Forge's key-conflict-context {@code KeyMapping} constructors plus the Forge
 * key-modifier extension API ({@code hasKeyModifierConflict}, {@code setKeyModifierAndCode},
 * {@code setToDefault}, getters/setters and {@code isActiveAndMatches}).
 *
 * <p>The API methods are straight-line delegates to {@code dev.puzzle.bridge.KeyMappingBridge}
 * (kept in Java so this class never needs branching bytecode, which would require stack-map frames
 * that {@code ClassWriter(0)} does not compute). Two synthetic fields back the Forge state:
 * {@code forge$keyConflictContext} and {@code forge$keyModifier}; null means the Forge default
 * ({@code KeyConflictContext.UNIVERSAL} / {@code KeyModifier.NONE}).</p>
 */
public final class KeyMappingCompat {

    private static final String KM = "net/minecraft/client/KeyMapping";
    private static final String KM_DESC = "L" + KM + ";";
    private static final String INPUT_KEY = "Lcom/mojang/blaze3d/platform/InputConstants$Key;";
    private static final String INPUT_TYPE = "Lcom/mojang/blaze3d/platform/InputConstants$Type;";
    private static final String FORGE_CONFLICT = "Lnet/minecraftforge/client/settings/IKeyConflictContext;";
    private static final String FORGE_MODIFIER = "Lnet/minecraftforge/client/settings/KeyModifier;";
    private static final String BRIDGE = "dev/puzzle/bridge/KeyMappingBridge";

    private static final String CONTEXT_FIELD = "forge$keyConflictContext";
    private static final String MODIFIER_FIELD = "forge$keyModifier";

    private static final String DESC = "(Ljava/lang/String;"
            + "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;"
            + INPUT_TYPE + "ILjava/lang/String;)V";

    private static final String MODIFIER_DESC = "(Ljava/lang/String;"
            + "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;"
            + "Lnet/neoforged/neoforge/client/settings/KeyModifier;"
            + INPUT_TYPE + "ILjava/lang/String;)V";

    private static final String KEY_DESC = "(Ljava/lang/String;"
            + "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;"
            + "Lnet/neoforged/neoforge/client/settings/KeyModifier;"
            + INPUT_KEY + "Ljava/lang/String;)V";

    private static final String KEY_NO_MODIFIER_DESC = "(Ljava/lang/String;"
            + "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;"
            + INPUT_KEY + "Ljava/lang/String;)V";

    private static final String FORGE_DESC = "(Ljava/lang/String;"
            + FORGE_CONFLICT + INPUT_TYPE + "ILjava/lang/String;)V";

    private static final String FORGE_MODIFIER_DESC = "(Ljava/lang/String;"
            + FORGE_CONFLICT + FORGE_MODIFIER + INPUT_TYPE + "ILjava/lang/String;)V";

    private static final String FORGE_KEY_DESC = "(Ljava/lang/String;"
            + FORGE_CONFLICT + FORGE_MODIFIER + INPUT_KEY + "Ljava/lang/String;)V";

    private static final String FORGE_KEY_NO_MODIFIER_DESC = "(Ljava/lang/String;"
            + FORGE_CONFLICT + INPUT_KEY + "Ljava/lang/String;)V";

    private KeyMappingCompat() {
    }

    private static void addKeyConstructor(ClassNode node, String desc) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 4));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "com/mojang/blaze3d/platform/InputConstants$Key", "getType",
                "()Lcom/mojang/blaze3d/platform/InputConstants$Type;", false));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 4));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "com/mojang/blaze3d/platform/InputConstants$Key", "getValue", "()I", false));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 5));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                KM, "<init>", "(Ljava/lang/String;" + INPUT_TYPE + "ILjava/lang/String;)V", false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 6;
        method.maxLocals = 6;
        node.methods.add(method);
    }

    private static void addConstructor(ClassNode node, String desc, int typeSlot, int codeSlot,
                                       int categorySlot) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, typeSlot));
        method.instructions.add(new VarInsnNode(Opcodes.ILOAD, codeSlot));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, categorySlot));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                KM, "<init>", "(Ljava/lang/String;" + INPUT_TYPE + "ILjava/lang/String;)V", false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 5;
        method.maxLocals = 7;
        node.methods.add(method);
    }

    private static void addKeyNoModifierConstructor(ClassNode node, String desc) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "com/mojang/blaze3d/platform/InputConstants$Key", "getType",
                "()Lcom/mojang/blaze3d/platform/InputConstants$Type;", false));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "com/mojang/blaze3d/platform/InputConstants$Key", "getValue", "()I", false));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 4));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                KM, "<init>", "(Ljava/lang/String;" + INPUT_TYPE + "ILjava/lang/String;)V", false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 6;
        method.maxLocals = 5;
        node.methods.add(method);
    }

    private static boolean hasMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasField(ClassNode node, String name) {
        for (FieldNode field : node.fields) {
            if (name.equals(field.name)) {
                return true;
            }
        }
        return false;
    }

    /** Emits {@code return KeyMappingBridge.<name>(this, args...);} as a straight-line delegate. */
    private static void addBridgeDelegate(ClassNode node, String name, String desc) {
        if (hasMethod(node, name, desc)) {
            return;
        }
        Type[] args = Type.getArgumentTypes(desc);
        Type ret = Type.getReturnType(desc);
        StringBuilder bridgeDesc = new StringBuilder("(").append(KM_DESC);
        for (Type arg : args) {
            bridgeDesc.append(arg.getDescriptor());
        }
        bridgeDesc.append(')').append(ret.getDescriptor());

        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        int slot = 0;
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        slot = 1;
        for (Type arg : args) {
            switch (arg.getSort()) {
                case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> {
                    method.instructions.add(new VarInsnNode(Opcodes.ILOAD, slot));
                    slot += 1;
                }
                case Type.FLOAT -> {
                    method.instructions.add(new VarInsnNode(Opcodes.FLOAD, slot));
                    slot += 1;
                }
                case Type.LONG -> {
                    method.instructions.add(new VarInsnNode(Opcodes.LLOAD, slot));
                    slot += 2;
                }
                case Type.DOUBLE -> {
                    method.instructions.add(new VarInsnNode(Opcodes.DLOAD, slot));
                    slot += 2;
                }
                case Type.ARRAY, Type.OBJECT -> {
                    method.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot));
                    slot += 1;
                }
                default -> throw new IllegalArgumentException("unsupported argument sort " + arg);
            }
        }
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, name,
                bridgeDesc.toString(), false));
        method.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        method.maxStack = 1 + args.length + 1;
        method.maxLocals = slot;
        node.methods.add(method);
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.client.KeyMapping".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        // --- Forge/NeoForge constructors ---
        boolean hasDesc = hasMethod(node, "<init>", DESC);
        boolean hasForge = hasMethod(node, "<init>", FORGE_DESC);
        if (!hasDesc) {
            addConstructor(node, DESC, 3, 4, 5);
            addConstructor(node, MODIFIER_DESC, 4, 5, 6);
            addKeyConstructor(node, KEY_DESC);
            addKeyNoModifierConstructor(node, KEY_NO_MODIFIER_DESC);
            changed = true;
        }
        if (!hasForge) {
            addConstructor(node, FORGE_DESC, 3, 4, 5);
            addConstructor(node, FORGE_MODIFIER_DESC, 4, 5, 6);
            addKeyConstructor(node, FORGE_KEY_DESC);
            addKeyNoModifierConstructor(node, FORGE_KEY_NO_MODIFIER_DESC);
            changed = true;
        }

        // --- Forge key-modifier API ---
        if (!hasField(node, CONTEXT_FIELD)) {
            node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, CONTEXT_FIELD, FORGE_CONFLICT, null, null));
            changed = true;
        }
        if (!hasField(node, MODIFIER_FIELD)) {
            node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, MODIFIER_FIELD, FORGE_MODIFIER, null, null));
            changed = true;
        }
        int before = node.methods.size();
        addBridgeDelegate(node, "getKey", "()" + INPUT_KEY);
        addBridgeDelegate(node, "setKeyConflictContext", "(" + FORGE_CONFLICT + ")V");
        addBridgeDelegate(node, "getKeyConflictContext", "()" + FORGE_CONFLICT);
        addBridgeDelegate(node, "getKeyModifier", "()" + FORGE_MODIFIER);
        addBridgeDelegate(node, "getDefaultKeyModifier", "()" + FORGE_MODIFIER);
        addBridgeDelegate(node, "setKeyModifierAndCode", "(" + FORGE_MODIFIER + INPUT_KEY + ")V");
        addBridgeDelegate(node, "setToDefault", "()V");
        addBridgeDelegate(node, "hasKeyModifierConflict", "(" + KM_DESC + ")Z");
        addBridgeDelegate(node, "isConflictContextAndModifierActive", "()Z");
        addBridgeDelegate(node, "isActiveAndMatches", "(" + INPUT_KEY + ")Z");
        if (node.methods.size() != before) {
            changed = true;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: KeyMapping Forge context constructors + modifier API provided");
        return writer.toByteArray();
    }
}
