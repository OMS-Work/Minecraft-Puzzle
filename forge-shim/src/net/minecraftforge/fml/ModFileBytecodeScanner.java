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
package net.minecraftforge.fml;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.annotation.ElementType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Jar-bytecode scan for {@code @SubscribeEvent} subscribers, mirrored after the reference
 * {@code ModFileScanData} collection that FML builds from raw jar bytes before classes load.
 *
 * <p>Where the reflection-based {@link ModList#scanModClass(String, Class)} only sees already-loaded
 * classes, this reader walks every {@code .class} entry with an ASM {@link ClassReader} and parses
 * the subscriber annotation straight from the bytecode: the declaring class (superclass /
 * interfaces), the subscriber method name and the {@code priority} / {@code receiveCanceled}
 * annotation values. The reflection path remains as a fallback for classes that are already
 * loaded but not backed by a scanned jar.</p>
 *
 * <p>Limitation: this slice reads annotation descriptors and their plain / enum / boolean values
 * from the class file; it does not resolve generic event type parameters or follow nested jar
 * (JarJar) entries.</p>
 */
public final class ModFileBytecodeScanner {

    /** Descriptor of the {@code @SubscribeEvent} method annotation (RUNTIME retention). */
    private static final String SUBSCRIBE_DESC = "Lnet/minecraftforge/eventbus/api/SubscribeEvent;";

    /** Discovered scan-data entries for one jar: subscriber annotations and their declaring classes. */
    public record ScanResult(List<ModList.AnnotationData> annotations,
            List<ModList.ClassData> classes) {
    }

    private ModFileBytecodeScanner() {
    }

    /** Scans every {@code .class} entry of the given mod jar without loading any class. */
    public static ScanResult scanJar(Path jarPath) throws IOException {
        List<ModList.AnnotationData> annotations = new ArrayList<>();
        List<ModList.ClassData> classes = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jarPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!name.endsWith(".class")) {
                    continue;
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    scanClass(in.readAllBytes(), annotations, classes);
                }
            }
        }
        return new ScanResult(annotations, classes);
    }

    private static void scanClass(byte[] bytes, List<ModList.AnnotationData> annotations,
            List<ModList.ClassData> classes) {
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);

        String className = dotted(node.name);
        String superName = node.superName == null ? "" : dotted(node.superName);
        LinkedHashSet<String> interfaces = new LinkedHashSet<>();
        if (node.interfaces != null) {
            for (String itf : node.interfaces) {
                interfaces.add(dotted(itf));
            }
        }

        boolean hasSubscriber = false;
        for (MethodNode method : node.methods) {
            AnnotationNode subscribe = findSubscribe(method.visibleAnnotations);
            if (subscribe == null) {
                continue;
            }
            hasSubscriber = true;
            Map<String, Object> values = readValues(subscribe);
            annotations.add(new ModList.AnnotationData(
                    "net.minecraftforge.eventbus.api.SubscribeEvent", ElementType.METHOD,
                    className, method.name, values));
        }

        if (hasSubscriber) {
            classes.add(new ModList.ClassData(className, superName, interfaces));
        }
    }

    private static AnnotationNode findSubscribe(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (SUBSCRIBE_DESC.equals(annotation.desc)) {
                return annotation;
            }
        }
        return null;
    }

    /** Reads annotation values; enum constants are recorded by their constant name, matching the reflection path. */
    private static Map<String, Object> readValues(AnnotationNode annotation) {
        Map<String, Object> values = new java.util.LinkedHashMap<>();
        if (annotation.values != null) {
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                String key = (String) annotation.values.get(i);
                Object value = annotation.values.get(i + 1);
                if (value instanceof String[] enumValue) {
                    // ASM stores an enum as { descriptor, constant-name }.
                    values.put(key, enumValue.length > 1 ? enumValue[1] : enumValue[0]);
                } else {
                    values.put(key, value);
                }
            }
        }
        values.putIfAbsent("priority", "NORMAL");
        values.putIfAbsent("receiveCanceled", Boolean.FALSE);
        return values;
    }

    /** Converts an ASM internal name ({@code java/util/List}) to a dotted class name. */
    private static String dotted(String internalName) {
        return internalName == null ? "" : internalName.replace('/', '.');
    }
}
