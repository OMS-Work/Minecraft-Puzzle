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
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Removes {@code @Inject} / {@code @ModifyVariable} annotations from translated mixin classes. */
public final class StripInjectAnnotations {

    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";

    private StripInjectAnnotations() {
    }

    public static int apply(Path jar) throws Exception {
        if (!Files.isRegularFile(jar)) {
            return 0;
        }
        List<byte[]> rewritten = new ArrayList<>();
        List<String> names = new ArrayList<>();
        int changed = 0;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                names.add(entry.getName());
                if (entry.isDirectory()) {
                    rewritten.add(new byte[0]);
                    continue;
                }
                byte[] data;
                try (InputStream in = zip.getInputStream(entry)) {
                    data = in.readAllBytes();
                }
                if (!entry.getName().endsWith(".class")) {
                    rewritten.add(data);
                    continue;
                }
                String text = new String(data, StandardCharsets.ISO_8859_1);
                if (!text.contains(INJECT) && !text.contains(MODIFY_VARIABLE)) {
                    rewritten.add(data);
                    continue;
                }
                byte[] stripped = strip(data);
                if (stripped == null) {
                    rewritten.add(data);
                } else {
                    rewritten.add(stripped);
                    changed++;
                }
            }
        }
        if (changed == 0) {
            return 0;
        }
        Path tmp = jar.resolveSibling(jar.getFileName() + ".tmp");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(tmp))) {
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                ZipEntry entry = new ZipEntry(name);
                byte[] data = rewritten.get(i);
                out.putNextEntry(entry);
                if (data != null) {
                    out.write(data);
                }
                out.closeEntry();
            }
        }
        Files.move(tmp, jar, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return changed;
    }

    private static byte[] strip(byte[] data) {
        try {
            ClassNode node = new ClassNode();
            new ClassReader(data).accept(node, 0);
            boolean changed = false;
            for (MethodNode method : node.methods) {
                changed |= remove(method.visibleAnnotations);
                changed |= remove(method.invisibleAnnotations);
            }
            if (!changed) {
                return null;
            }
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(writer.toByteArray());
            return out.toByteArray();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean remove(List<AnnotationNode> annotations) {
        if (annotations == null || annotations.isEmpty()) {
            return false;
        }
        return annotations.removeIf(annotation -> INJECT.equals(annotation.desc)
                || MODIFY_VARIABLE.equals(annotation.desc));
    }
}
