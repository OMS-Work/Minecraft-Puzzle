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
package dev.puzzle.kernel.mapping;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A namespace-aligned mapping tree read from a tiny v2 file.
 *
 * <p>The set keeps the ordered namespace list, the per-class mappings and the per-member mappings
 * keyed by {@code owner | kind | name | descriptor}. Kernel code must stay platform-free: only
 * {@code org.objectweb.asm} and plain JDK types may appear here.</p>
 */
public final class MappingSet {

    /** One member mapping between the source and target namespace. */
    public record MemberMapping(char kind, String owner, String sourceName, String sourceDesc,
                                String targetName, String targetDesc) {
    }

    private final List<String> namespaces;
    private final Map<String, String> classes;
    private final Map<String, MemberMapping> members;

    private MappingSet(List<String> namespaces, Map<String, String> classes,
                       Map<String, MemberMapping> members) {
        this.namespaces = List.copyOf(namespaces);
        this.classes = Map.copyOf(classes);
        this.members = Map.copyOf(members);
    }

    /** Ordered namespace names from the tiny header. */
    public List<String> namespaces() {
        return namespaces;
    }

    /** Source internal name -> target internal name; unknown classes fall back to the input. */
    public String mapClass(String internalName) {
        if (internalName == null) {
            return null;
        }
        return classes.getOrDefault(internalName, internalName);
    }

    /** Reverse lookup: target internal name -> source internal name; falls back to the input. */
    public String reverseClass(String targetName) {
        for (Map.Entry<String, String> entry : classes.entrySet()) {
            if (entry.getValue().equals(targetName)) {
                return entry.getKey();
            }
        }
        return targetName;
    }

    /** Exact member lookup by owner, kind, source name and source descriptor. */
    public MemberMapping findMember(String owner, char kind, String sourceName, String sourceDesc) {
        return members.get(ownerKey(owner, kind, sourceName, sourceDesc));
    }

    /** All registered mappings (immutable view). */
    public Map<String, MemberMapping> members() {
        return members;
    }

    /** Class mappings (immutable view): source internal -> target internal. */
    public Map<String, String> classes() {
        return classes;
    }

    static String ownerKey(String owner, char kind, String name, String desc) {
        return owner + '|' + kind + '|' + name + '|' + desc;
    }

    /**
     * Reads a tiny v2 file, aligning the source and target namespace columns.
     *
     * @param tiny      tiny v2 file
     * @param sourceNs  namespace used as the source column (e.g. {@code intermediary})
     * @param targetNs  namespace used as the target column (e.g. {@code named})
     */
    public static MappingSet load(Path tiny, String sourceNs, String targetNs) throws IOException {
        Map<String, String> classes = new HashMap<>(1 << 13);
        Map<String, MemberMapping> members = new HashMap<>(1 << 16);
        List<String> namespaces = List.of(sourceNs, targetNs);
        try (BufferedReader reader = Files.newBufferedReader(tiny, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !header.startsWith("tiny\t2")) {
                throw new IOException("not a tiny v2 file: " + tiny);
            }
            String[] headerParts = header.split("\t");
            if (headerParts.length >= 5) {
                namespaces = List.of(headerParts[3], headerParts[4]);
            }
            String owner = null;
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String stripped = line.stripLeading();
                char kind = stripped.charAt(0);
                String[] parts = stripped.split("\t");
                if (kind == 'c' && parts.length >= 3) {
                    owner = parts[1];
                    classes.put(parts[1], parts[2]);
                } else if ((kind == 'm' || kind == 'f') && owner != null && parts.length >= 4) {
                    members.put(ownerKey(owner, kind, parts[2], parts[1]),
                            new MemberMapping(kind, owner, parts[2], parts[1], parts[3], parts[1]));
                }
            }
        }
        return new MappingSet(namespaces, classes, members);
    }
}
