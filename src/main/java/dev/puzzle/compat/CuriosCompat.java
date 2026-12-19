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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.LinkedHashMap;
import java.util.Map;

/** Curios ships its real API implementation inside mixins (CuriosImplMixinHooks + MixinCuriosApi). Puzzle's mixin engine does not apply those, so CuriosApi's static methods end in apiError(). */
public final class CuriosCompat {

    private static final String TARGET = "top/theillusivec4/curios/api/CuriosApi";
    private static final String HOOKS = "top/theillusivec4/curios/mixin/CuriosImplMixinHooks";
    private static final String BRIDGE = "dev/puzzle/bridge/CuriosBridge";
    private static final String API_ERROR_OWNER = "top/theillusivec4/curios/api/CuriosApi";

    /** methodKey = name + desc; value = owner (hooks or bridge). */
    private static final Map<String, String> REWRITE = new LinkedHashMap<>();

    private static void map(String name, String desc, String owner) {
        REWRITE.put(name + desc, owner);
    }

    static {
        map("registerCurio", "(Lnet/minecraft/world/item/Item;Ltop/theillusivec4/curios/api/type/capability/ICurioItem;)V", HOOKS);
        map("getSlots", "(Z)Ljava/util/Map;", HOOKS);
        map("getEntitySlots", "(Lnet/minecraft/world/entity/EntityType;Z)Ljava/util/Map;", HOOKS);
        map("getItemStackSlots", "(Lnet/minecraft/world/item/ItemStack;Z)Ljava/util/Map;", HOOKS);
        map("getItemStackSlots", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Map;", HOOKS);
        map("getCurio", "(Lnet/minecraft/world/item/ItemStack;)Ljava/util/Optional;", HOOKS);
        map("getCuriosInventory", "(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;", HOOKS);
        map("isStackValid", "(Ltop/theillusivec4/curios/api/SlotContext;Lnet/minecraft/world/item/ItemStack;)Z", HOOKS);
        map("getAttributeModifiers", "(Ltop/theillusivec4/curios/api/SlotContext;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/world/item/ItemStack;)Lcom/google/common/collect/Multimap;", HOOKS);
        map("addSlotModifier", "(Lcom/google/common/collect/Multimap;Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)V", HOOKS);
        map("addSlotModifier", "(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;Ljava/lang/String;)V", HOOKS);
        map("withSlotModifier", "(Lnet/minecraft/world/item/component/ItemAttributeModifiers;Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;Lnet/minecraft/world/entity/EquipmentSlotGroup;)Lnet/minecraft/world/item/component/ItemAttributeModifiers;", BRIDGE);
        map("addModifier", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceLocation;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;Ljava/lang/String;)V", HOOKS);
        map("registerCurioPredicate", "(Lnet/minecraft/resources/ResourceLocation;Ljava/util/function/Predicate;)V", HOOKS);
        map("getCurioPredicate", "(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;", HOOKS);
        map("getCurioPredicates", "()Ljava/util/Map;", HOOKS);
        map("testCurioPredicates", "(Ljava/util/Set;Ltop/theillusivec4/curios/api/SlotResult;)Z", HOOKS);
        map("getSlotId", "(Ltop/theillusivec4/curios/api/SlotContext;)Lnet/minecraft/resources/ResourceLocation;", HOOKS);
        map("broadcastCurioBreakEvent", "(Ltop/theillusivec4/curios/api/SlotContext;)V", HOOKS);
    }

    private CuriosCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int rewritten = 0;
        for (MethodNode method : node.methods) {
            if ((method.access & Opcodes.ACC_STATIC) == 0) {
                continue;
            }
            String owner = REWRITE.get(method.name + method.desc);
            if (owner == null || !isStub(method)) {
                continue;
            }
            rewrite(method, owner);
            rewritten++;
        }
        if (rewritten == 0) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: CuriosApi stub methods rerouted to hooks: " + rewritten);
        return writer.toByteArray();
    }

    private static boolean isStub(MethodNode method) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && API_ERROR_OWNER.equals(call.owner)
                    && "apiError".equals(call.name)) {
                return true;
            }
        }
        return false;
    }

    private static void rewrite(MethodNode method, String owner) {
        java.util.List<int[]> args = args(method.desc);
        InsnList body = new InsnList();
        int slot = 0;
        for (int[] arg : args) {
            body.add(new VarInsnNode(arg[0], slot));
            slot += arg[1];
        }
        body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, method.name, method.desc, false));
        body.add(new InsnNode(returnOpcode(method.desc)));
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.instructions.add(body);
        method.maxStack = 8;
        method.maxLocals = slot + 2;
    }

    private static java.util.List<int[]> args(String desc) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        int i = 1;
        while (desc.charAt(i) != ')') {
            char c = desc.charAt(i);
            switch (c) {
                case 'J' -> { out.add(new int[]{Opcodes.LLOAD, 2}); i++; }
                case 'D' -> { out.add(new int[]{Opcodes.DLOAD, 2}); i++; }
                case 'F' -> { out.add(new int[]{Opcodes.FLOAD, 1}); i++; }
                case 'I', 'Z', 'B', 'C', 'S' -> { out.add(new int[]{Opcodes.ILOAD, 1}); i++; }
                case 'L' -> { out.add(new int[]{Opcodes.ALOAD, 1}); i = desc.indexOf(';', i) + 1; }
                case '[' -> {
                    out.add(new int[]{Opcodes.ALOAD, 1});
                    i++;
                    while (desc.charAt(i) == '[') {
                        i++;
                    }
                    if (desc.charAt(i) == 'L') {
                        i = desc.indexOf(';', i) + 1;
                    } else {
                        i++;
                    }
                }
                default -> throw new IllegalArgumentException("desc " + desc);
            }
        }
        return out;
    }

    private static int returnOpcode(String desc) {
        char c = desc.charAt(desc.indexOf(')') + 1);
        return switch (c) {
            case 'V' -> Opcodes.RETURN;
            case 'J' -> Opcodes.LRETURN;
            case 'D' -> Opcodes.DRETURN;
            case 'F' -> Opcodes.FRETURN;
            case 'I', 'Z', 'B', 'C', 'S' -> Opcodes.IRETURN;
            default -> Opcodes.ARETURN;
        };
    }
}
