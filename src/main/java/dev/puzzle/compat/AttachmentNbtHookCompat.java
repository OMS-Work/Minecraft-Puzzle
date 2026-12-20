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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

/**
 * Injects the attachment NBT persistence hooks into the vanilla save / load paths.
 *
 * <p>Real Forge persists capabilities through the object's {@code CapabilityDispatcher}
 * ({@code serializeNBT(HolderLookup.Provider)} / {@code deserializeNBT(HolderLookup.Provider,
 * CompoundTag)}), which the entity / block entity / item stack save and load methods call. This
 * compat mirrors those entry points: the save-path method ends with a call to
 * {@code CapabilityAttachBridge#writeAttachments(Object, Tag, HolderLookup.Provider)}, which exports
 * the owner's attachment snapshot through the family {@code AttachmentSerializer} contract and
 * writes it into a {@link net.minecraft.nbt.CompoundTag} subtag; the load-path method ends with a
 * call to {@code readAttachments(Object, Tag, HolderLookup.Provider)}, which restores the snapshot
 * onto the (new) owner.</p>
 *
 * <p>Target methods (1.21.1 mojmap signatures verified with {@code javap}):</p>
 * <ul>
 *   <li>{@code Entity#saveWithoutId(CompoundTag) → CompoundTag} (write); {@code Entity#load(CompoundTag)
 *       → void} (read);</li>
 *   <li>{@code BlockEntity#saveAdditional(CompoundTag, Provider) → void} (write); {@code
 *       BlockEntity#loadAdditional(CompoundTag, Provider) → void} (read);</li>
 *   <li>{@code ItemStack#save(Provider, Tag) → Tag} (write; the static {@code parse(Provider, Tag)}
 *       factory cannot be hooked to read back — the read side is restored through
 *       {@code CapabilityAttachBridge#readItemStack}).</li>
 * </ul>
 *
 * <p>Idempotent: a method that already carries the bridge NBT call is skipped. Frames are computed
 * through {@link FrameSafeWriter} against the game class loader.</p>
 */
public final class AttachmentNbtHookCompat {

    private static final String BRIDGE = "net/minecraftforge/impl/CapabilityAttachBridge";
    private static final String BRIDGE_NBT_DESC =
            "(Ljava/lang/Object;Lnet/minecraft/nbt/Tag;Lnet/minecraft/core/HolderLookup$Provider;)V";

    private static final String ENTITY = "net/minecraft/world/entity/Entity";
    private static final String BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";

    private enum Mode {
        WRITE, READ
    }

    /** One save/load injection point: method name + descriptor, tag arg index, registry arg index. */
    private record Hook(Mode mode, String method, String desc, int tagArg, int registryArg) {
    }

    private static final Map<String, List<Hook>> TARGETS = new LinkedHashMap<>();

    static {
        List<Hook> entity = new ArrayList<>();
        entity.add(new Hook(Mode.WRITE, "saveWithoutId",
                "(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;", 1, -1));
        entity.add(new Hook(Mode.READ, "load",
                "(Lnet/minecraft/nbt/CompoundTag;)V", 1, -1));
        TARGETS.put(ENTITY, entity);

        List<Hook> blockEntity = new ArrayList<>();
        blockEntity.add(new Hook(Mode.WRITE, "saveAdditional",
                "(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V", 1, 2));
        blockEntity.add(new Hook(Mode.READ, "loadAdditional",
                "(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V", 1, 2));
        TARGETS.put(BLOCK_ENTITY, blockEntity);

        List<Hook> itemStack = new ArrayList<>();
        itemStack.add(new Hook(Mode.WRITE, "save",
                "(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/Tag;)Lnet/minecraft/nbt/Tag;",
                2, 1));
        TARGETS.put(ITEM_STACK, itemStack);
    }

    private AttachmentNbtHookCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGETS.containsKey(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        String internal = name.replace('.', '/');
        List<Hook> hooks = TARGETS.get(internal);
        if (hooks == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            Hook hook = matchHook(hooks, method);
            if (hook == null || alreadyHooked(method)) {
                continue;
            }
            AbstractInsnNode ret = findLastReturn(method);
            if (ret == null) {
                continue;
            }
            InsnList injection = new InsnList();
            injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
            injection.add(new VarInsnNode(Opcodes.ALOAD, hook.tagArg()));
            if (hook.registryArg() >= 0) {
                injection.add(new VarInsnNode(Opcodes.ALOAD, hook.registryArg()));
            } else {
                injection.add(new InsnNode(Opcodes.ACONST_NULL));
            }
            String bridgeMethod = hook.mode() == Mode.WRITE ? "writeAttachments" : "readAttachments";
            injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, bridgeMethod,
                    BRIDGE_NBT_DESC, false));
            method.instructions.insertBefore(ret, injection);
            patched++;
        }
        if (patched == 0) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: attachment NBT hook installed in " + internal
                + " (" + patched + " method)");
        return writer.toByteArray();
    }

    private static Hook matchHook(List<Hook> hooks, MethodNode method) {
        for (Hook hook : hooks) {
            if (hook.method().equals(method.name) && hook.desc().equals(method.desc)) {
                return hook;
            }
        }
        return null;
    }

    private static boolean alreadyHooked(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null;
             insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESTATIC
                    && BRIDGE.equals(call.owner)) {
                return true;
            }
        }
        return false;
    }

    private static AbstractInsnNode findLastReturn(MethodNode method) {
        AbstractInsnNode last = null;
        ListIterator<AbstractInsnNode> it = method.instructions.iterator();
        while (it.hasNext()) {
            AbstractInsnNode insn = it.next();
            if (insn.getOpcode() == Opcodes.RETURN) {
                last = insn;
            }
        }
        return last;
    }
}
