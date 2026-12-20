/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** CCA injects {@code toComponentPacket(...)} into {@code Entity} through its mixin. */
final class EntityCcaPacketCompat {
    private static final String ENTITY = "net.minecraft.world.entity.Entity";

    private EntityCcaPacketCompat() {
    }

    static boolean appliesTo(String name) {
        return ENTITY.equals(name.replace('/', '.'));
    }

    static byte[] patch(String className, byte[] input, ClassLoader loader) {
        if (dev.puzzle.mixin.MixinSettings.enabled()) {
            return input; // CCA's own mixin provides the bridge when mixins are active
        }
        // Never add a method whose signature points at a class that is not on the classpath: reflection over Entity and any subclass (event-bus subscriber scanning, etc.) resolves declared method descriptors…
        try {
            Class.forName("org.ladysnake.cca.api.v3.component.ComponentKey", false, loader);
        } catch (Throwable absent) {
            return input;
        }
        ClassNode node = new ClassNode();
        new ClassReader(input).accept(node, 0);
        add(node, "(Lorg/ladysnake/cca/api/v3/component/ComponentKey;ZLnet/minecraft/network/RegistryFriendlyByteBuf;)Lorg/ladysnake/cca/internal/base/ComponentUpdatePayload;");
        add(node, "(Lorg/ladysnake/cca/api/v3/component/ComponentKey;ZLnet/minecraft/network/RegistryFriendlyByteBuf;)Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;");
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void add(ClassNode node, String desc) {
        for (MethodNode m : node.methods) {
            if (m.name.equals("toComponentPacket") && m.desc.equals(desc)) {
                return;
            }
        }
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "toComponentPacket", desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(m);
        System.out.println("[Puzzle] compat: Entity.toComponentPacket bridge added");
    }
}
