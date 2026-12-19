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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** The NeoForge particle event takes {@code ParticleEngine.SpriteParticleRegistration}, a nested type that is package-private in the Mojang jar, so the shim source cannot name it directly. */
public final class ParticleEventSignatureCompat {
    private static final String TARGET = "net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent";
    private static final String OLD_DESC =
            "(Lnet/minecraft/core/particles/ParticleType;Ljava/lang/Object;)V";
    private static final String NEW_DESC = "(Lnet/minecraft/core/particles/ParticleType;"
            + "Lnet/minecraft/client/particle/ParticleEngine$SpriteParticleRegistration;)V";

    private ParticleEventSignatureCompat() {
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
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("registerSpriteSet".equals(method.name) && OLD_DESC.equals(method.desc)) {
                method.desc = NEW_DESC;
                method.signature = null;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: RegisterParticleProvidersEvent.registerSpriteSet descriptor rewritten");
        return writer.toByteArray();
    }
}
