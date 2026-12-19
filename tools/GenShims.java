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
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * Reads a loader/API jar (including Fabric fat-jar nested modules) and dumps class signatures as
 * JSON for tools/gen_shims.py. Only signatures are extracted (no code): access flags, superclass,
 * interfaces, fields, methods and their descriptors/generics/exceptions.
 *
 * <p>Usage: {@code java GenShims <jar> <prefix,a,b> <out.json>}. Matching is on slash-separated
 * internal names; the helper walks nested {@code META-INF/jars/*.jar} entries as well.</p>
 *
 * <p>Compile on demand: {@code javac -cp libs/asm-9.8.jar:libs/asm-tree-9.8.jar tools/GenShims.java}.</p>
 */
public final class GenShims {

    private static final List<Map<String, Object>> CLASSES = new ArrayList<>();
    private static String[] prefixes;

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("usage: GenShims <jar> <prefix,a,b> <out.json>");
            System.exit(2);
        }
        prefixes = args[1].split(",");
        String jar = args[0];
        String out = args[2];

        try (ZipFile zip = new ZipFile(jar)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                String name = e.getName();
                if (name.endsWith(".class")) {
                    scan(zip.getInputStream(e), name);
                } else if (isNestedJar(name)) {
                    byte[] inner = zip.getInputStream(e).readAllBytes();
                    scanNested(inner, name);
                }
            }
        }

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("jar", jar);
        root.put("classes", CLASSES);
        writeJson(out, root);
    }

    private static boolean isNestedJar(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".jar") && lower.startsWith("meta-inf/jars/");
    }

    private static void scanNested(byte[] inner, String label) throws IOException {
        try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(inner))) {
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                if (e.getName().endsWith(".class")) {
                    scan(zin, label + "!" + e.getName());
                }
            }
        }
    }

    private static void scan(InputStream in, String label) throws IOException {
        byte[] bytes = in.readAllBytes();
        if (bytes.length < 10 || bytes[0] != (byte) 0xCA) {
            return;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        if (!matches(node.name)) {
            return;
        }
        Map<String, Object> cls = new LinkedHashMap<>();
        cls.put("access", node.access);
        cls.put("name", node.name);
        cls.put("super", node.superName == null ? "" : node.superName);
        cls.put("interfaces", new ArrayList<>(node.interfaces == null ? List.of() : node.interfaces));
        cls.put("enum", (node.access & Opcodes.ACC_ENUM) != 0);
        cls.put("interface", (node.access & Opcodes.ACC_INTERFACE) != 0);
        cls.put("annotation", (node.access & Opcodes.ACC_ANNOTATION) != 0);
        cls.put("abstract", (node.access & Opcodes.ACC_ABSTRACT) != 0);
        cls.put("outer", node.outerClass == null ? "" : node.outerClass);
        cls.put("source", label);

        List<Map<String, Object>> fields = new ArrayList<>();
        if (node.fields != null) {
            for (FieldNode f : node.fields) {
                Map<String, Object> fld = new LinkedHashMap<>();
                fld.put("access", f.access);
                fld.put("name", f.name);
                fld.put("desc", f.desc);
                fld.put("signature", f.signature == null ? "" : f.signature);
                fld.put("constant", f.value);
                fields.add(fld);
            }
        }
        cls.put("fields", fields);

        List<Map<String, Object>> methods = new ArrayList<>();
        if (node.methods != null) {
            for (MethodNode m : node.methods) {
                Map<String, Object> mtd = new LinkedHashMap<>();
                mtd.put("access", m.access);
                mtd.put("name", m.name);
                mtd.put("desc", m.desc);
                mtd.put("signature", m.signature == null ? "" : m.signature);
                List<String> ex = m.exceptions == null ? List.of() : new ArrayList<>(m.exceptions);
                mtd.put("exceptions", ex);
                methods.add(mtd);
            }
        }
        cls.put("methods", methods);
        CLASSES.add(cls);
    }

    private static boolean matches(String internal) {
        for (String p : prefixes) {
            if (!p.isBlank() && internal.startsWith(p.trim())) {
                return true;
            }
        }
        return false;
    }

    private static void writeJson(String path, Map<String, Object> root) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append(jsonString(root.get("jar").toString())).append(": ");
        sb.append(jsonString(root.get("jar").toString())).append(",\n");
        List<?> classes = (List<?>) root.get("classes");
        sb.append("\"classes\": [");
        for (int i = 0; i < classes.size(); i++) {
            sb.append(i == 0 ? "\n" : ",\n");
            sb.append(jsonObject((Map<String, Object>) classes.get(i)));
        }
        sb.append(classes.isEmpty() ? "]\n" : "\n]\n");
        sb.append("}\n");
        java.nio.file.Files.write(java.nio.file.Path.of(path),
                sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String jsonObject(Map<String, Object> obj) {
        StringBuilder sb = new StringBuilder("{\n");
        boolean first = true;
        for (Map.Entry<String, Object> e : obj.entrySet()) {
            if (!first) {
                sb.append(",\n");
            }
            first = false;
            sb.append("  ").append(jsonString(e.getKey())).append(": ");
            Object v = e.getValue();
            if (v instanceof Map) {
                sb.append(jsonObject((Map<String, Object>) v));
            } else if (v instanceof List) {
                sb.append(jsonArray((List<?>) v));
            } else if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else if (v == null) {
                sb.append("null");
            } else {
                sb.append(jsonString(String.valueOf(v)));
            }
        }
        return sb.append("\n}").toString();
    }

    private static String jsonArray(List<?> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Object v = list.get(i);
            sb.append(i == 0 ? "" : ", ");
            if (v instanceof Map) {
                sb.append(jsonObject((Map<String, Object>) v));
            } else if (v instanceof List) {
                sb.append(jsonArray((List<?>) v));
            } else if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else if (v == null) {
                sb.append("null");
            } else {
                sb.append(jsonString(String.valueOf(v)));
            }
        }
        return sb.append("]").toString();
    }

    private static String jsonString(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append("\"").toString();
    }
}
