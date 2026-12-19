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

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * AccessTransformer 桥接契约骨架（重构方案 §3.3 / §4.1-2）：解析 Forge AT 语法行并产出
 * 不可变的访问变更表，供后续 ACCESS 阶段 transformer 替换现有兼容层。
 *
 * <p>Forge AT 行格式：{@code <access> <owner> <member> <descriptor>}，其中 member 与
 * descriptor 可缺省（整类放宽）。AT 与 AW 各自解析后落到同一访问变更表（方案 §3.3）；
 * 本波次只定义解析/数据契约，<b>不做字节码改写</b>，也不触碰任何原版类。</p>
 */
public final class AccessTransformerBridge {

    private AccessTransformerBridge() {
    }

    /** Target access level of an AT entry. */
    public enum Access {
        PUBLIC(Modifier.PUBLIC),
        PROTECTED(Modifier.PROTECTED),
        PRIVATE(Modifier.PRIVATE),
        PACKAGE_PRIVATE(0);

        private final int flag;

        Access(int flag) {
            this.flag = flag;
        }

        /** JVM access flag constant ({@link Modifier} value); 0 for package-private. */
        public int flag() {
            return flag;
        }
    }

    /**
     * One AT entry.
     *
     * @param access target access level
     * @param owner  class internal name ({@code net/minecraft/world/entity/Entity})
     * @param name   member name, empty for whole-class entries
     * @param desc   JVM descriptor, empty for whole-class entries
     * @param source original AT line, kept for attribution reports
     */
    public record AtEntry(Access access, String owner, String name, String desc, String source) {
        public AtEntry {
            Objects.requireNonNull(access, "access");
            Objects.requireNonNull(owner, "owner");
            owner = owner.replace('.', '/');
            name = name == null ? "" : name;
            desc = desc == null ? "" : desc;
        }
    }

    /** Parsed batch result: accepted entries plus diagnostics for malformed lines. */
    public static final class ParseResult {
        private final List<AtEntry> entries;
        private final List<String> diagnostics;

        ParseResult(List<AtEntry> entries, List<String> diagnostics) {
            this.entries = List.copyOf(entries);
            this.diagnostics = List.copyOf(diagnostics);
        }

        public List<AtEntry> entries() {
            return entries;
        }

        public List<String> diagnostics() {
            return diagnostics;
        }

        public boolean ok() {
            return diagnostics.isEmpty();
        }
    }

    /**
     * Parse a batch of Forge AT lines. Blank lines and {@code #}/ {@code //} comments are skipped;
     * malformed lines are collected as diagnostics rather than aborting the batch.
     */
    public static ParseResult parse(Iterable<String> lines) {
        List<AtEntry> entries = new ArrayList<>();
        List<String> diagnostics = new ArrayList<>();
        for (String raw : lines) {
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) {
                continue;
            }
            AtEntry entry = parseLine(line);
            if (entry == null) {
                diagnostics.add("malformed AT line: " + line);
            } else {
                entries.add(entry);
            }
        }
        return new ParseResult(entries, diagnostics);
    }

    /**
     * Parse one AT line: {@code <access> <owner> <member> <descriptor>} (descriptor optional).
     * Returns {@code null} when the line cannot be parsed.
     */
    public static AtEntry parseLine(String line) {
        if (line == null) {
            return null;
        }
        String[] parts = line.trim().split("\\s+");
        if (parts.length < 2) {
            return null;
        }
        Access access = parseAccess(parts[0]);
        if (access == null) {
            return null;
        }
        String owner = parts[1];
        String name = parts.length >= 3 ? parts[2] : "";
        String desc = parts.length >= 4 ? parts[3] : "";
        if (owner.isEmpty()) {
            return null;
        }
        return new AtEntry(access, owner, name, desc, line.trim());
    }

    private static Access parseAccess(String token) {
        return switch (token.toLowerCase(Locale.ROOT)) {
            case "public" -> Access.PUBLIC;
            case "protected" -> Access.PROTECTED;
            case "private" -> Access.PRIVATE;
            case "default", "package-private" -> Access.PACKAGE_PRIVATE;
            default -> null;
        };
    }
}
