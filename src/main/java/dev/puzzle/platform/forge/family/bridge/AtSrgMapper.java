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
package dev.puzzle.platform.forge.family.bridge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * SRG → Mojmap member resolver for Forge access transformers.
 *
 * <p>Forge 1.21.1 AT files shipped inside mod jars keep SRG member names
 * ({@code f_337426_} fields, {@code m_338442_} methods, {@code c_xxxx_} classes; Fabric-style
 * {@code field_xxxx}/{@code method_xxxx} accepted as well), while Puzzle's loaded game classes
 * are Mojmap named. The resolver translates owners, member names and descriptors from the SRG
 * side to the Mojmap side using the first available mapping source:</p>
 *
 * <ol>
 *   <li>explicit mapping file from the {@code puzzle.at.mappings} system property or the
 *       {@code PUZZLE_AT_MAPPINGS} environment variable;</li>
 *   <li>version-json referenced {@code client_mappings}/{@code server_mappings} cached locally;</li>
 *   <li>MCPConfig / Forge srg asset (joined tsrg/tiny/srg) on the libraries path;</li>
 *   <li>the AT line's own inline {@code # mojmap name} comment, kept per entry as a hint;</li>
 *   <li>fallback: keep the SRG token verbatim and flag the entry as unmapped (callers record a
 *       diagnostic/warning rather than aborting parsing).</li>
 * </ol>
 *
 * <p>Instances are immutable after construction and safe to share across threads. A missing or
 * unreadable mapping source degrades to an empty resolver: Mojmap-direct entries pass through
 * unchanged, and SRG entries rely on the inline-comment fallback.</p>
 */
public final class AtSrgMapper {

    private static final AtSrgMapper EMPTY = new AtSrgMapper(Map.of(), Map.of(), Map.of());

    private final Map<String, String> classes;
    private final Map<String, String> fields;
    private final Map<String, String> methods;

    private AtSrgMapper(Map<String, String> classes, Map<String, String> fields,
                        Map<String, String> methods) {
        this.classes = classes;
        this.fields = fields;
        this.methods = methods;
    }

    /** Empty resolver: every name passes through unchanged. */
    public static AtSrgMapper empty() {
        return EMPTY;
    }

    /** Mutable builder for seeded / self-test resolvers. */
    public static Builder builder() {
        return new Builder();
    }

    /** Whether this resolver carries no mapping at all. */
    public boolean isEmpty() {
        return classes.isEmpty() && fields.isEmpty() && methods.isEmpty();
    }

    /**
     * Whether the token looks like an SRG / intermediary member name rather than a Mojmap name.
     * Accepted forms: {@code f_337426_}, {@code m_338442_}, {@code c_12345_}, {@code field_1234},
     * {@code method_1234}, {@code comp_1234}.
     */
    public static boolean isSrgName(String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        return name.matches("(f|m|c)_[0-9]+_") || name.matches("(field|method|comp)_[0-9]+");
    }

    /** Map a class internal name through the class table; unknown classes keep the input. */
    public String resolveOwner(String owner) {
        if (owner == null || owner.isEmpty()) {
            return owner;
        }
        return classes.getOrDefault(owner, owner);
    }

    /**
     * Resolve a field member name.
     *
     * @param owner field owner internal name (SRG side)
     * @param name  field name (SRG side or already Mojmap)
     * @param hint  inline {@code # comment} Mojmap name, may be blank
     * @return Mojmap field name; falls back to the hint, then to the original token
     */
    public String resolveField(String owner, String name, String hint) {
        if (!isSrgName(name)) {
            return name;
        }
        String mapped = fields.get(owner + '\0' + name);
        if (mapped != null) {
            return mapped;
        }
        return hint != null && !hint.isBlank() ? hint.trim() : name;
    }

    /**
     * Resolve a method / constructor member name.
     *
     * @param owner    method owner internal name (SRG side)
     * @param name     method name (SRG side or already Mojmap)
     * @param desc     method descriptor (SRG side; class references are mapped separately)
     * @param hint     inline {@code # comment} Mojmap name, may be blank
     * @return Mojmap method name; falls back to the hint, then to the original token
     */
    public String resolveMethod(String owner, String name, String desc, String hint) {
        if (!isSrgName(name)) {
            return name;
        }
        String mapped = methods.get(owner + '\0' + name + '\0' + desc);
        if (mapped != null) {
            return mapped;
        }
        return hint != null && !hint.isBlank() ? hint.trim() : name;
    }

    /**
     * Resolve the class references inside a JVM descriptor through the class table; primitives,
     * arrays and unknown classes keep their form.
     */
    public String resolveDescriptor(String descriptor) {
        if (descriptor == null || descriptor.isEmpty()) {
            return descriptor;
        }
        StringBuilder out = new StringBuilder(descriptor.length());
        int index = 0;
        while (index < descriptor.length()) {
            char c = descriptor.charAt(index);
            if (c == 'L') {
                int end = descriptor.indexOf(';', index);
                if (end < 0) {
                    out.append(descriptor.substring(index));
                    break;
                }
                out.append('L').append(classes.getOrDefault(descriptor.substring(index + 1, end),
                        descriptor.substring(index + 1, end))).append(';');
                index = end + 1;
            } else {
                out.append(c);
                index++;
            }
        }
        return out.toString();
    }

    /**
     * Look up a field directly in the mapping table (no hint fallback).
     *
     * @return Mojmap field name, or {@code null} when the table has no entry
     */
    public String lookupField(String owner, String srgName) {
        return fields.get(owner + '\0' + srgName);
    }

    /**
     * Look up a method directly in the mapping table (no hint fallback).
     *
     * @return Mojmap method name, or {@code null} when the table has no entry
     */
    public String lookupMethod(String owner, String srgName, String desc) {
        return methods.get(owner + '\0' + srgName + '\0' + desc);
    }

    /**
     * Build a resolver from a mapping file on disk. Format is detected from the content:
     * tiny v2, Forge tsrg2, or ProGuard/MCP legacy srg txt. Unreadable / unsupported files
     * yield an empty resolver rather than throwing.
     */
    public static AtSrgMapper fromPath(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return EMPTY;
        }
        try {
            String fileName = path.getFileName().toString();
            if (fileName.endsWith(".jar")) {
                return fromSrgJar(path);
            }
            String first = Files.readString(path, StandardCharsets.UTF_8);
            if (first.startsWith("tiny\t2")) {
                return fromTinyString(first);
            }
            if (first.lines().anyMatch(line -> line.matches("\\S+ -> \\S+:"))) {
                return fromLegacySrg(first);
            }
            // tsrg2: class lines are "src: dst:"; members are indented.
            return fromTsrg2(first);
        } catch (Throwable ignored) {
            return EMPTY;
        }
    }

    /** Scan an MCPConfig / Forge srg jar for the known joined mapping entries. */
    private static AtSrgMapper fromSrgJar(Path jar) {
        String[] entries = {"config/joined.tsrg", "config/joined.tsrg2", "config/mappings.tiny",
                "config/joined.srg"};
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (String entryName : entries) {
                AtSrgMapper mapper = fromZipEntry(zip, entryName);
                if (!mapper.isEmpty()) {
                    return mapper;
                }
            }
        } catch (Throwable ignored) {
            // unreadable jar degrades to an empty resolver
        }
        return EMPTY;
    }

    /**
     * Resolve the first available mapping source: explicit property/env path, then the cached
     * version-json mappings, then MCPConfig / Forge srg assets on the libraries path. Never
     * throws; an empty resolver is returned when no source is present or readable.
     */
    public static AtSrgMapper discover() {
        String explicit = System.getProperty("puzzle.at.mappings", "");
        if (explicit.isBlank()) {
            explicit = System.getenv("PUZZLE_AT_MAPPINGS");
        }
        if (explicit != null && !explicit.isBlank()) {
            AtSrgMapper mapper = fromPath(Path.of(explicit.trim()));
            if (!mapper.isEmpty()) {
                return mapper;
            }
        }
        List<Path> candidates = new ArrayList<>();
        collectVersionJsonMappings(candidates);
        collectMcpConfigMappings(candidates);
        for (Path candidate : candidates) {
            AtSrgMapper mapper = fromPath(candidate);
            if (!mapper.isEmpty()) {
                return mapper;
            }
        }
        return EMPTY;
    }

    private static void collectVersionJsonMappings(List<Path> out) {
        String versionJson = System.getProperty("puzzle.versionJson", "");
        if (versionJson.isBlank()) {
            versionJson = System.getenv("PUZZLE_VERSION_JSON");
        }
        String metaHome = System.getProperty("puzzle.meta", "");
        if (metaHome.isBlank()) {
            metaHome = System.getenv("PUZZLE_META");
        }
        if (versionJson == null || versionJson.isBlank()) {
            return;
        }
        Path jsonPath = Path.of(versionJson);
        if (!Files.isRegularFile(jsonPath)) {
            return;
        }
        // The version json references client/server mappings by URL + sha1; the locally cached
        // copies live under the meta mappings/downloads dirs (or the run-test cache). Walk those
        // for tiny / tsrg / srg txt assets; the version json presence just gates this lookup.
        List<Path> roots = new ArrayList<>();
        if (metaHome != null && !metaHome.isBlank()) {
            roots.add(Path.of(metaHome).resolve(".puzzle/mappings"));
            roots.add(Path.of(metaHome).resolve("downloads"));
        }
        roots.add(Path.of("run-test/.puzzle/mappings"));
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (var walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile).forEach(file -> {
                    String name = file.getFileName().toString();
                    if (name.endsWith(".tiny") || name.endsWith(".txt") || name.endsWith(".tsrg")) {
                        out.add(file);
                    }
                });
            } catch (Throwable ignored) {
                // skip unreadable root
            }
        }
    }

    private static void collectMcpConfigMappings(List<Path> out) {
        String metaHome = System.getProperty("puzzle.meta", "");
        if (metaHome.isBlank()) {
            metaHome = System.getenv("PUZZLE_META");
        }
        if (metaHome == null || metaHome.isBlank()) {
            return;
        }
        Path libraries = Path.of(metaHome).resolve("libraries/de/oceanlabs/mcp/mcp_config");
        if (!Files.isDirectory(libraries)) {
            return;
        }
        try (var walk = Files.walk(libraries)) {
            walk.filter(Files::isRegularFile).filter(file -> file.getFileName().toString().endsWith(".jar"))
                    .forEach(jar -> out.add(jar));
        } catch (Throwable ignored) {
            // skip unreadable root
        }
    }

    private static AtSrgMapper fromTsrg2(String text) {
        Builder builder = builder();
        String owner = null;
        for (String raw : text.split("\\R")) {
            if (raw.isBlank() || raw.startsWith("#")) {
                continue;
            }
            boolean indented = raw.charAt(0) == '\t' || raw.charAt(0) == ' ';
            String line = raw.trim();
            if (!indented) {
                String[] parts = line.split(":\\s*");
                if (parts.length >= 2) {
                    owner = parts[0];
                    builder.mapClass(owner, parts[1]);
                }
                continue;
            }
            if (owner == null) {
                continue;
            }
            if (line.startsWith("(")) {
                int paren = line.indexOf(')');
                String desc = line.substring(0, paren + 1);
                String rest = line.substring(paren + 1).trim();
                String[] member = rest.split("\\s+");
                if (member.length >= 2) {
                    builder.mapMethod(owner, member[0], desc, member[1]);
                }
            } else {
                String[] member = line.split("\\s+");
                if (member.length >= 3) {
                    builder.mapField(owner, member[0], member[2]);
                }
            }
        }
        return builder.build();
    }

    /**
     * ProGuard / MCP legacy srg txt. Class lines are {@code named -> notch:}; member lines are
     * indented {@code Type name -> notch} / {@code Type name(args) -> notch}. The right side is
     * treated as the source (SRG/notch) token and the left member name as the Mojmap target.
     */
    private static AtSrgMapper fromLegacySrg(String text) {
        Builder builder = builder();
        String owner = null;
        for (String raw : text.split("\\R")) {
            if (raw.isBlank() || raw.startsWith("#")) {
                continue;
            }
            String line = raw.trim();
            int arrow = line.indexOf(" -> ");
            if (arrow < 0) {
                continue;
            }
            String left = line.substring(0, arrow).trim();
            String right = line.substring(arrow + 4).replace(":", "").trim();
            if (!line.startsWith("\t") && !line.startsWith("    ")) {
                // class line: left dotted named, right notch/SRG internal
                String named = left.replace('.', '/');
                builder.mapClass(right, named);
                owner = right;
                continue;
            }
            if (owner == null) {
                continue;
            }
            int space = left.indexOf(' ');
            if (space < 0) {
                continue;
            }
            String type = left.substring(0, space);
            String name = left.substring(space + 1).trim();
            if (name.indexOf('(') >= 0) {
                int paren = name.indexOf('(');
                String methodName = name.substring(0, paren);
                String desc = name.substring(paren);
                builder.mapMethod(owner, right, desc, methodName);
            } else {
                builder.mapField(owner, right, name);
            }
        }
        return builder.build();
    }

    /** Mutable builder; one mapping at a time. Not thread-safe. */
    public static final class Builder {
        private final Map<String, String> classes = new HashMap<>();
        private final Map<String, String> fields = new HashMap<>();
        private final Map<String, String> methods = new HashMap<>();

        private Builder() {
        }

        /** Register a class internal-name mapping. */
        public Builder mapClass(String srgOwner, String mojOwner) {
            if (srgOwner != null && mojOwner != null) {
                classes.put(srgOwner, mojOwner);
            }
            return this;
        }

        /** Register a field mapping keyed by owner + SRG field name. */
        public Builder mapField(String owner, String srgName, String mojName) {
            if (owner != null && srgName != null && mojName != null) {
                fields.put(owner + '\0' + srgName, mojName);
            }
            return this;
        }

        /** Register a method mapping keyed by owner + SRG name + descriptor. */
        public Builder mapMethod(String owner, String srgName, String desc, String mojName) {
            if (owner != null && srgName != null && mojName != null) {
                methods.put(owner + '\0' + srgName + '\0' + desc, mojName);
            }
            return this;
        }

        /** Build the immutable resolver. */
        public AtSrgMapper build() {
            return new AtSrgMapper(Map.copyOf(classes), Map.copyOf(fields), Map.copyOf(methods));
        }
    }

    /** Read an srg asset entry from a Forge/MCPConfig jar (best-effort). */
    static AtSrgMapper fromZipEntry(ZipFile zip, String entryName) throws IOException {
        ZipEntry entry = zip.getEntry(entryName);
        if (entry == null) {
            return EMPTY;
        }
        String text = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
        if (text.startsWith("tiny\t2")) {
            return fromTinyString(text);
        }
        if (text.lines().anyMatch(line -> line.trim().matches("\\S+ -> \\S+:"))) {
            return fromLegacySrg(text);
        }
        return fromTsrg2(text);
    }

    private static AtSrgMapper fromTinyString(String text) {
        Builder builder = builder();
        String owner = null;
        for (String raw : text.split("\\R")) {
            if (raw.isBlank() || raw.startsWith("tiny")) {
                continue;
            }
            String[] parts = raw.split("\t");
            char kind = parts[0].charAt(0);
            if (kind == 'c' && parts.length >= 3) {
                owner = parts[1];
                builder.mapClass(owner, parts[2]);
            } else if ((kind == 'm' || kind == 'f') && owner != null && parts.length >= 4) {
                if (kind == 'm') {
                    builder.mapMethod(owner, parts[2], parts[1], parts[3]);
                } else {
                    builder.mapField(owner, parts[2], parts[3]);
                }
            }
        }
        return builder.build();
    }
}
