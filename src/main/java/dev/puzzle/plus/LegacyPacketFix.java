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
package dev.puzzle.plus;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Rewrites removed pre-1.20.2 custom-payload constructors in translated jars: {@code new ClientboundCustomPayloadPacket(ResourceLocation, FriendlyByteBuf)} becomes a factory call returning the packet… */
final class LegacyPacketFix {

    private static final String CLIENTBOUND = "net/minecraft/network/protocol/common/ClientboundCustomPayloadPacket";
    private static final String SERVERBOUND = "net/minecraft/network/protocol/common/ServerboundCustomPayloadPacket";
    private static final String LEGACY_DESC =
            "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/network/FriendlyByteBuf;)V";

    private LegacyPacketFix() {
    }

    static void apply(Path jar) throws IOException {
        if (!Files.isRegularFile(jar)) {
            return;
        }
        Path temp = jar.resolveSibling(jar.getFileName() + ".pktfix");
        int rewritten = 0;
        try (ZipFile in = new ZipFile(jar.toFile());
             ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temp))) {
            var entries = in.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                // Copy every entry verbatim; only class files are rewritten. Writing null for resources used to truncate mixin configs/refmaps/lang files to 0 bytes.
                byte[] bytes = read(in, entry);
                if (bytes != null && entry.getName().endsWith(".class")) {
                    byte[] fixed = fix(bytes);
                    if (fixed != bytes) {
                        rewritten++;
                        bytes = fixed;
                    }
                }
                out.putNextEntry(new ZipEntry(entry.getName()));
                if (bytes != null) {
                    out.write(bytes);
                }
                out.closeEntry();
            }
        }
        Files.move(temp, jar, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        if (rewritten > 0) {
            System.out.println("[Puzzle+] rewrote legacy packet constructors in " + rewritten + " class(es)");
        }
    }

    private static byte[] fix(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESPECIAL
                        || !"<init>".equals(call.name) || !LEGACY_DESC.equals(call.desc)) {
                    continue;
                }
                String helper;
                if (CLIENTBOUND.equals(call.owner)) {
                    helper = "clientbound";
                } else if (SERVERBOUND.equals(call.owner)) {
                    helper = "serverbound";
                } else {
                    continue;
                }
                // Drop the NEW + DUP that produced the packet reference, keeping the two arguments.
                AbstractInsnNode dup = call.getPrevious();
                AbstractInsnNode fresh = dup == null ? null : dup.getPrevious();
                if (dup != null && dup.getOpcode() == Opcodes.DUP && fresh instanceof TypeInsnNode type
                        && type.getOpcode() == Opcodes.NEW && call.owner.equals(type.desc)) {
                    method.instructions.remove(dup);
                    method.instructions.remove(fresh);
                }
                call.setOpcode(Opcodes.INVOKESTATIC);
                call.owner = "dev/puzzle/plus/LegacyPackets";
                call.name = helper;
                call.desc = "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/network/FriendlyByteBuf;)"
                        + "Lnet/minecraft/network/protocol/common/" + (helper.equals("clientbound")
                        ? "ClientboundCustomPayloadPacket" : "ServerboundCustomPayloadPacket") + ";";
                call.itf = false;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] read(ZipFile zip, ZipEntry entry) {
        try (var in = zip.getInputStream(entry)) {
            return in.readAllBytes();
        } catch (IOException failure) {
            return null;
        }
    }
}
