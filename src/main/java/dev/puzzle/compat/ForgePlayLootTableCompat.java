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
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Fires Forge's {@code LootTableLoadEvent} at the per-table deserialization point in the 1.21.1
 * data-registry reload path ({@code LootDataType#deserialize}).
 *
 * <p>Mirroring Forge 52.x: after the codec parse produces an {@link java.util.Optional} result, the
 * optional is handed to the bridge; a present {@code LootTable} is posted to the event bus.
 * Canceling drops the table (empty optional); a mod replacement through {@code setTable} is
 * registered instead. Non-table datatypes (predicates / modifiers) pass through untouched.</p>
 */
public final class ForgePlayLootTableCompat {

    private static final String LOOT_DATA_TYPE = "net.minecraft.world.level.storage.loot.LootDataType";
    private static final String FORGE = "net/minecraftforge/impl/ForgeEvents";

    private static final String DESERIALIZE_DESC =
            "(Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/serialization/DynamicOps;"
                    + "Ljava/lang/Object;)Ljava/util/Optional;";

    private ForgePlayLootTableCompat() {
    }

    public static boolean appliesTo(String name) {
        return LOOT_DATA_TYPE.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"deserialize".equals(method.name) || !DESERIALIZE_DESC.equals(method.desc)) {
                continue;
            }
            int returns = 0;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() != Opcodes.ARETURN) {
                    continue;
                }
                method.instructions.insertBefore(insn, rewriteReturn());
                returns++;
            }
            if (returns > 0) {
                method.maxStack = Math.max(method.maxStack, 2);
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge LootTableLoadEvent wired into " + LOOT_DATA_TYPE);
        return writer.toByteArray();
    }

    /**
     * Before each {@code ARETURN}: swap the original optional below the name, call the bridge,
     * leave the (possibly replaced) optional on the stack for the original return.
     */
    private static InsnList rewriteReturn() {
        InsnList list = new InsnList();
        list.add(new VarInsnNode(Opcodes.ALOAD, 1));
        list.add(new InsnNode(Opcodes.SWAP));
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "onLoadLootTable",
                "(Lnet/minecraft/resources/ResourceLocation;Ljava/util/Optional;)Ljava/util/Optional;",
                false));
        return list;
    }
}
