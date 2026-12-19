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
package dev.puzzle.launch;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Converts Mojang's proguard mappings (client.txt / server.txt) into tiny v2, which is what tiny-remapper consumes. The source namespace is "official" (obfuscated), the target "named". */
public final class ProguardToTiny {

    private ProguardToTiny() {
    }

    private record Member(char kind, String obfName, String namedName, String namedDesc) {
    }

    private record Clazz(String obf, String named, List<Member> members) {
    }

    public static void convert(Path proguard, Path tiny) throws IOException {
        Map<String, String> namedToObf = new HashMap<>(1 << 14);
        Map<String, String> obfToNamed = new HashMap<>(1 << 14);
        List<String> classLines = new ArrayList<>();
        List<String> memberLines = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(proguard, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (Character.isWhitespace(line.charAt(0))) {
                    memberLines.add(stripComment(line.trim()));
                } else {
                    classLines.add(stripComment(line));
                }
            }
        }

        for (String line : classLines) {
            int arrow = line.indexOf(" -> ");
            if (arrow <= 0 || !line.endsWith(":")) {
                continue;
            }
            String named = line.substring(0, arrow).trim().replace('.', '/');
            String obf = line.substring(arrow + 4, line.length() - 1).trim().replace('.', '/');
            obfToNamed.put(obf, named);
            namedToObf.put(named, obf);
        }

        List<Clazz> classes = new ArrayList<>(obfToNamed.size());
        String currentObf = null;
        List<Member> currentMembers = new ArrayList<>();
        // Member lines are ordered directly after their class header, so walk the original order.
        try (BufferedReader reader = Files.newBufferedReader(proguard, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (!Character.isWhitespace(line.charAt(0))) {
                    if (currentObf != null) {
                        classes.add(new Clazz(currentObf, obfToNamed.get(currentObf), currentMembers));
                        currentMembers = new ArrayList<>();
                    }
                    String clean = stripComment(line);
                    int arrow = clean.indexOf(" -> ");
                    currentObf = arrow > 0 && clean.endsWith(":")
                            ? clean.substring(arrow + 4, clean.length() - 1).trim().replace('.', '/') : null;
                    continue;
                }
                if (currentObf == null) {
                    continue;
                }
                Member member = parseMember(stripComment(line.trim()), namedToObf);
                if (member != null) {
                    currentMembers.add(member);
                }
            }
        }
        if (currentObf != null) {
            classes.add(new Clazz(currentObf, obfToNamed.get(currentObf), currentMembers));
        }

        Files.createDirectories(tiny.getParent());
        try (Writer writer = Files.newBufferedWriter(tiny, StandardCharsets.UTF_8)) {
            writer.write("tiny\t2\t0\tofficial\tnamed\n");
            for (Clazz clazz : classes) {
                if (clazz.named() == null) {
                    continue;
                }
                writer.write("c\t" + clazz.obf() + "\t" + clazz.named() + "\n");
                for (Member member : clazz.members()) {
                    String descriptor = obfDescriptor(member.namedDesc().replace('.', '/'), namedToObf);
                    if (member.obfName().equals("J") && member.namedName().equals("server")) {
                        System.out.println("[Puzzle] map size=" + namedToObf.size()
                                + " has=" + namedToObf.containsKey("net/minecraft/server/MinecraftServer")
                                + " mapped=" + namedToObf.get("net/minecraft/server/MinecraftServer"));
                        System.out.println("[Puzzle] proguard->tiny server raw=" + member.namedDesc()
                                + " desc=" + descriptor);
                    }
                    writer.write('\t' + String.valueOf(member.kind()) + '\t'
                            + descriptor + '\t' + member.obfName() + '\t' + member.namedName() + "\n");
                }
            }
        }
    }

    private static Member parseMember(String line, Map<String, String> namedToObf) {
        int arrow = line.lastIndexOf(" -> ");
        if (arrow < 0) {
            return null;
        }
        String left = stripModifiers(line.substring(0, arrow).trim());
        String obfName = line.substring(arrow + 4).trim();
        int paren = left.indexOf('(');
        if (paren >= 0) {
            int space = left.lastIndexOf(' ', paren);
            if (space < 0) {
                return null;
            }
            String name = left.substring(space + 1, paren);
            if (name.equals("<init>") || name.equals("<clinit>")) {
                return null;
            }
            String ret = left.substring(0, space).trim();
            String args = left.substring(paren + 1, left.lastIndexOf(')'));
            String desc = "(" + descriptorList(args) + ")" + type(ret);
            return new Member('m', obfName, name, obfDescriptor(desc, namedToObf));
        }
        int space = left.lastIndexOf(' ');
        if (space < 0) {
            return null;
        }
        String type = left.substring(0, space).trim();
        String name = left.substring(space + 1).trim();
        return new Member('f', obfName, name, obfDescriptor(type(type), namedToObf));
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

    private static String obfDescriptor(String namedDesc, Map<String, String> namedToObf) {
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
}
