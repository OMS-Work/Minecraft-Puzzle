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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Fires Forge's {@code PlayerXpEvent.PickupXp} from the vanilla experience-orb pickup path.
 *
 * <p>Mirroring Forge 52.x: the pickup event fires in {@code ExperienceOrb#playerTouch(Player)}
 * before the orb's XP / repair values are applied to the player. This patch only posts the event
 * at the method head; when a mod listener cancels it, the vanilla XP application is <em>not</em>
 * vetoed yet — same recorded limitation as the other compat event patches. {@code LevelChange} /
 * {@code XpChange} have no injection point in this round (their vanilla paths are not patched).</p>
 */
public final class ForgeXpEventCompat {

    private static final String ORB = "net.minecraft.world.entity.ExperienceOrb";
    private static final String FORGE = "net/minecraftforge/impl/ForgeEvents";

    private static final String PLAYER_TOUCH_DESC =
            "(Lnet/minecraft/world/entity/player/Player;)V";

    private ForgeXpEventCompat() {
    }

    public static boolean appliesTo(String name) {
        return ORB.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"playerTouch".equals(method.name) || !PLAYER_TOUCH_DESC.equals(method.desc)) {
                continue;
            }
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FORGE, "playerPickupXp",
                    "(Lnet/minecraft/world/entity/ExperienceOrb;"
                            + "Lnet/minecraft/world/entity/player/Player;)V", false));
            method.instructions.insert(call);
            method.maxStack = Math.max(method.maxStack, 2);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge XP pickup event wired into " + ORB);
        return writer.toByteArray();
    }
}
