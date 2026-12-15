/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter.fabric;

import dev.puzzle.adapter.AdapterContext;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Composes Fabric's intermediary mappings with Mojang's proguard mappings and emits a single
 * tiny v2 file ({@code intermediary -> named}). That lets the loader use one remapping engine
 * (tiny-remapper, with hierarchy fixups) for both the game and Fabric mods.
 */
public final class FabricMappings {

    private FabricMappings() {
    }

    private record Member(char kind, String officialDesc, String officialName, String intermediaryName) {
    }

    private record Clazz(String official, String intermediary, List<Member> members) {
    }

    public static Path ensure(AdapterContext context) throws IOException {
        Path dir = context.mappingsDir();
        Files.createDirectories(dir);
        Path target = dir.resolve("fabric-" + context.minecraftVersion() + "-intermediary-named.tiny");
        Path intermediary = dir.resolve("intermediary-" + context.minecraftVersion() + "-v2.tiny");
        Path mojang = context.mojangMappings();

        if (!Files.isRegularFile(mojang)) {
            throw new IOException("Mojang mappings not found at " + mojang
                    + " - start the game once with the vanilla launcher so Puzzle can cache them");
        }
        extractBundled(intermediary, context.minecraftVersion());

        if (Files.isRegularFile(target) && Files.size(target) > Files.size(intermediary) / 2) {
            return target;
        }
        long start = System.currentTimeMillis();
        java.util.List<Path> proguards = new ArrayList<>();
        proguards.add(mojang);
        Path serverMappings = mojang.resolveSibling("server-" + context.minecraftVersion() + ".txt");
        if (Files.isRegularFile(serverMappings)) {
            proguards.add(serverMappings);
        }
        compose(intermediary, proguards, target);
        System.out.println("[Puzzle] composed Fabric mappings in " + (System.currentTimeMillis() - start)
                + " ms -> " + target.getFileName());
        return target;
    }

    private static void extractBundled(Path target, String version) throws IOException {
        if (Files.isRegularFile(target) && Files.size(target) > 1024) {
            return;
        }
        try (InputStream in = FabricMappings.class.getResourceAsStream(
                "/assets/puzzle/intermediary-" + version + "-v2.tiny")) {
            if (in == null) {
                throw new IOException("bundled intermediary mappings missing for " + version);
            }
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void compose(Path intermediaryTiny, java.util.List<Path> proguardFiles, Path target)
            throws IOException {
        // --- proguard: obf -> named ------------------------------------------------
        Map<String, String> obfToNamed = new HashMap<>(1 << 14);
        Map<String, String> namedToObf = new HashMap<>(1 << 14);
        List<String> lines = new ArrayList<>(1 << 17);
        for (Path proguard : proguardFiles) {
            try (BufferedReader reader = Files.newBufferedReader(proguard, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    lines.add(line);
                }
            }
        }
        for (String raw : lines) {
            if (Character.isWhitespace(raw.charAt(0))) {
                continue;
            }
            String line = stripComment(raw);
            int arrow = line.indexOf(" -> ");
            if (arrow <= 0 || !line.endsWith(":")) {
                continue;
            }
            String named = line.substring(0, arrow).trim().replace('.', '/');
            String obf = line.substring(arrow + 4, line.length() - 1).trim().replace('.', '/');
            obfToNamed.put(obf, named);
            namedToObf.put(named, obf);
        }
        Map<String, String> members = new HashMap<>(1 << 16);
        String owner = null;
        for (String raw : lines) {
            if (!Character.isWhitespace(raw.charAt(0))) {
                String line = stripComment(raw);
                int arrow = line.indexOf(" -> ");
                owner = arrow > 0 && line.endsWith(":")
                        ? line.substring(arrow + 4, line.length() - 1).trim().replace('.', '/') : null;
            } else if (owner != null) {
                parseProguardMember(stripComment(raw.trim()), owner, namedToObf, members);
            }
        }

        // --- intermediary tiny -----------------------------------------------------
        List<Clazz> classes = new ArrayList<>(1 << 13);
        Map<String, String> officialToIntermediary = new HashMap<>(1 << 14);
        try (BufferedReader reader = Files.newBufferedReader(intermediaryTiny, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !header.startsWith("tiny\t2")) {
                throw new IOException("not a tiny v2 file: " + intermediaryTiny);
            }
            String line;
            Clazz current = null;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String stripped = line.stripLeading();
                char kind = stripped.charAt(0);
                String[] parts = stripped.split("\t");
                if (kind == 'c' && parts.length >= 3) {
                    current = new Clazz(parts[1], parts[2], new ArrayList<>());
                    classes.add(current);
                    officialToIntermediary.put(parts[1], parts[2]);
                } else if ((kind == 'm' || kind == 'f') && current != null && parts.length >= 4) {
                    current.members().add(new Member(kind, parts[1], parts[2], parts[3]));
                }
            }
        }

        // Loose index: descriptor spaces can disagree between the two mapping sources,
        // so keep a name-only fallback (used only when the exact lookup misses).
        Map<String, String> loose = new HashMap<>(members.size());
        Map<String, String> ambiguousLoose = new HashMap<>();
        for (Map.Entry<String, String> entry : members.entrySet()) {
            String[] key = entry.getKey().split("\\|", 4);
            if (key.length < 3) {
                continue;
            }
            String looseKey = key[0] + '|' + key[1] + '|' + key[2];
            String previous = loose.putIfAbsent(looseKey, entry.getValue());
            if (previous != null && !previous.equals(entry.getValue())) {
                ambiguousLoose.put(looseKey, previous);
            }
        }

        // --- emit ------------------------------------------------------------------
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            writer.write("tiny\t2\t0\tintermediary\tnamed\n");
            for (Clazz clazz : classes) {
                String named = obfToNamed.get(clazz.official());
                if (named == null) {
                    continue;
                }
                writer.write("c\t" + clazz.intermediary() + "\t" + named + "\n");
                for (Member member : clazz.members()) {
                    String rawDesc = member.officialDesc();
                    String convertedDesc = descriptor(rawDesc, namedToObf);
                    String namedMember = members.get(ownerKey(clazz.official(), member.kind(),
                            member.officialName(), convertedDesc));
                    if (namedMember == null) {
                        namedMember = members.get(ownerKey(clazz.official(), member.kind(),
                                member.officialName(), rawDesc));
                    }
                    if (namedMember == null) {
                        String looseKey = clazz.official() + '|' + member.kind() + '|' + member.officialName();
                        if (!ambiguousLoose.containsKey(looseKey)) {
                            namedMember = loose.get(looseKey);
                        }
                    }
                    if (namedMember == null) {
                        continue;
                    }
                    String intermediaryDesc = mapDescriptor(member.officialDesc(), officialToIntermediary);
                    writer.write('\t' + String.valueOf(member.kind()) + '\t' + intermediaryDesc + '\t'
                            + member.intermediaryName() + '\t' + namedMember + "\n");
                    // Record accessors: intermediary exposes comp_* only as a field; Fabric mods call it
                    // as a no-arg method, so synthesize the matching method mapping.
                    if (member.kind() == 'f' && member.intermediaryName().startsWith("comp_")) {
                        writer.write("\tm\t()" + intermediaryDesc + '\t' + member.intermediaryName()
                                + '\t' + namedMember + "\n");
                    }
                }
            }
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void parseProguardMember(String line, String owner, Map<String, String> namedToObf,
                                            Map<String, String> out) {
        int arrow = line.lastIndexOf(" -> ");
        if (arrow < 0) {
            return;
        }
        String left = stripModifiers(line.substring(0, arrow).trim());
        String obfName = line.substring(arrow + 4).trim();
        int paren = left.indexOf('(');
        if (paren >= 0) {
            int space = left.lastIndexOf(' ', paren);
            if (space < 0) {
                return;
            }
            String name = left.substring(space + 1, paren);
            if (name.equals("<init>") || name.equals("<clinit>")) {
                return;
            }
            String ret = left.substring(0, space).trim();
            String args = left.substring(paren + 1, left.lastIndexOf(')'));
            String desc = "(" + descriptorList(args) + ")" + type(ret);
            out.put(ownerKey(owner, 'm', obfName, descriptor(desc, namedToObf)), name);
        } else {
            int space = left.lastIndexOf(' ');
            if (space < 0) {
                return;
            }
            String type = left.substring(0, space).trim();
            String name = left.substring(space + 1).trim();
            out.put(ownerKey(owner, 'f', obfName, descriptor(type(type), namedToObf)), name);
        }
    }

    private static String ownerKey(String owner, char kind, String name, String desc) {
        return owner + '|' + kind + '|' + name + '|' + desc;
    }

    private static String stripComment(String line) {
        int hash = line.indexOf(" #");
        return hash > 0 ? line.substring(0, hash) : line;
    }

    private static String stripModifiers(String text) {
        String s = text.replaceFirst("^\\d+:\\d+:", "");
        s = s.replaceAll("^(?:public|protected|private|static|final|abstract|native|synchronized|transient|volatile|default|strictfp|bridge|synthetic|varargs)\\s+", "");
        return s;
    }

    private static String descriptorList(String args) {
        if (args.isBlank()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String arg : args.split(",")) {
            sb.append(type(arg.trim()));
        }
        return sb.toString();
    }

    private static String type(String javaType) {
        String t = javaType.trim();
        int generic = t.indexOf('<');
        if (generic > 0) {
            t = t.substring(0, generic);
        }
        int dims = 0;
        while (t.endsWith("[]")) {
            dims++;
            t = t.substring(0, t.length() - 2);
        }
        String base = switch (t) {
            case "void" -> "V";
            case "boolean" -> "Z";
            case "byte" -> "B";
            case "char" -> "C";
            case "short" -> "S";
            case "int" -> "I";
            case "long" -> "J";
            case "float" -> "F";
            case "double" -> "D";
            default -> "L" + t.replace('.', '/') + ";";
        };
        return "[".repeat(dims) + base;
    }

    private static String descriptor(String namedDesc, Map<String, String> namedToObf) {
        StringBuilder sb = new StringBuilder(namedDesc.length());
        int i = 0;
        while (i < namedDesc.length()) {
            char c = namedDesc.charAt(i);
            if (c == 'L') {
                int end = namedDesc.indexOf(';', i);
                if (end < 0) {
                    sb.append(namedDesc, i, namedDesc.length());
                    break;
                }
                String name = namedDesc.substring(i + 1, end);
                sb.append('L').append(namedToObf.getOrDefault(name, name)).append(';');
                i = end + 1;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    private static String mapDescriptor(String desc, Map<String, String> classMap) {
        StringBuilder sb = new StringBuilder(desc.length());
        int i = 0;
        while (i < desc.length()) {
            char c = desc.charAt(i);
            if (c == 'L') {
                int end = desc.indexOf(';', i);
                if (end < 0) {
                    sb.append(desc, i, desc.length());
                    break;
                }
                String name = desc.substring(i + 1, end);
                sb.append('L').append(classMap.getOrDefault(name, name)).append(';');
                i = end + 1;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }
}
