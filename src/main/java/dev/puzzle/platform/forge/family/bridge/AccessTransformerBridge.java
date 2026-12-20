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
 * AccessTransformer 桥接（重构方案 §3.3 / §4.1-2）：解析 Forge AT 语法行并产出不可变的访问变更表
 * （{@link AccessChangeTable}），由 ACCESS 阶段的 {@link AccessChangeTransformer} 应用。
 *
 * <p>Forge AT 行格式：{@code <access[-f|+f]> <owner> [<member>[<descriptor>] | <name>(<descriptor>)]}，
 * 其中 member 与 descriptor 可缺省（整类放宽）；{@code #} 之后为行尾注释；修饰符可带
 * {@code -f}（移除 final，如 {@code public-f}）或 {@code +f}（加 final）后缀。AT 与 AW 各自解析后落到
 * 同一访问变更表（方案 §3.3）。</p>
 *
 * <p>SRG 成员名/描述符经 {@link AtSrgMapper} 解析到 Mojmap：优先外部映射源（显式文件 / 版本 json
 * 缓存 / MCPConfig / Forge srg），其次行内 {@code # mojmap 名} 注释，最后回退保留 SRG 原文并在
 * 诊断中标记 {@code unmapped SRG member}。原始 token 仍由 {@link #owner()}/{@link #name()}/{@link #desc()}
 * 暴露，解析后的 Mojmap 名由 {@link #resolvedOwner()}/{@link #resolvedName()}/{@link #resolvedDesc()} 暴露。</p>
 *
 * <p><b>只放宽、不收窄</b>：与现有兼容层一致，{@code private}/{@code default} 目标仅被解析记录，
 * 不会把成员收窄到更低的访问级别。</p>
 */
public final class AccessTransformerBridge {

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

        /** Whether this access level widens a member (public / protected targets only). */
        public boolean widens() {
            return this == PUBLIC || this == PROTECTED;
        }
    }

    /**
     * One AT entry. Raw SRG-side tokens are kept for attribution; resolved Mojmap-side values are
     * produced by the {@link AtSrgMapper} (with inline-comment fallback).
     */
    public static final class AtEntry {
        private final Access access;
        private final String owner;
        private final String name;
        private final String desc;
        private final String source;
        private final boolean removeFinal;
        private final boolean addFinal;
        private final String comment;
        private final String resolvedOwner;
        private final String resolvedName;
        private final String resolvedDesc;
        private final boolean srgUnmapped;

        private AtEntry(Access access, String owner, String name, String desc, String source,
                        boolean removeFinal, boolean addFinal, String comment, String resolvedOwner,
                        String resolvedName, String resolvedDesc, boolean srgUnmapped) {
            this.access = Objects.requireNonNull(access, "access");
            this.owner = owner == null ? "" : owner.replace('.', '/');
            this.name = name == null ? "" : name;
            this.desc = desc == null ? "" : desc;
            this.source = source == null ? "" : source;
            this.removeFinal = removeFinal;
            this.addFinal = addFinal;
            this.comment = comment == null ? "" : comment;
            this.resolvedOwner = resolvedOwner == null ? this.owner : resolvedOwner;
            this.resolvedName = resolvedName == null ? this.name : resolvedName;
            this.resolvedDesc = resolvedDesc == null ? this.desc : resolvedDesc;
            this.srgUnmapped = srgUnmapped;
        }

        /** Backwards-compatible constructor without final-modifier flags and SRG resolution. */
        public AtEntry(Access access, String owner, String name, String desc, String source) {
            this(access, owner, name, desc, source, false, false, "",
                    owner == null ? "" : owner.replace('.', '/'),
                    name == null ? "" : name, desc == null ? "" : desc, false);
        }

        /** Target access level. */
        public Access access() {
            return access;
        }

        /** Raw owner internal name (SRG side, normalized to {@code /} separators). */
        public String owner() {
            return owner;
        }

        /** Raw member name (SRG side, or already Mojmap). */
        public String name() {
            return name;
        }

        /** Raw JVM descriptor (SRG side); empty for whole-class and field entries. */
        public String desc() {
            return desc;
        }

        /** Original AT line, kept for attribution reports. */
        public String source() {
            return source;
        }

        /** {@code -f} suffix present: clear {@code ACC_FINAL}. */
        public boolean removeFinal() {
            return removeFinal;
        }

        /** {@code +f} suffix present: set {@code ACC_FINAL}. */
        public boolean addFinal() {
            return addFinal;
        }

        /** Inline {@code # mojmap name} comment (trimmed, empty when absent). */
        public String comment() {
            return comment;
        }

        /** Resolved Mojmap owner internal name. */
        public String resolvedOwner() {
            return resolvedOwner;
        }

        /** Resolved Mojmap member name. */
        public String resolvedName() {
            return resolvedName;
        }

        /** Resolved Mojmap JVM descriptor. */
        public String resolvedDesc() {
            return resolvedDesc;
        }

        /**
         * Whether an SRG-shaped member fell through every mapping source (external map missed,
         * inline comment absent) and the original SRG token was kept verbatim.
         */
        public boolean srgUnmapped() {
            return srgUnmapped;
        }

        /** Whole-class entry (no member). */
        public boolean isClassEntry() {
            return name.isEmpty();
        }

        /** Method / constructor entry (JVM descriptor starts with {@code (}). */
        public boolean isMethodEntry() {
            return desc.startsWith("(");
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

        /** Build the immutable access-change table for the accepted entries. */
        public AccessChangeTable toChangeTable() {
            return AccessChangeTable.fromParseResult(this);
        }
    }

    private static volatile AtSrgMapper defaultMapper;

    private static AtSrgMapper defaultMapper() {
        AtSrgMapper mapper = defaultMapper;
        if (mapper == null) {
            synchronized (AccessTransformerBridge.class) {
                mapper = defaultMapper;
                if (mapper == null) {
                    mapper = AtSrgMapper.discover();
                    defaultMapper = mapper;
                }
            }
        }
        return mapper;
    }

    /**
     * Parse a batch of Forge AT lines. Blank lines and {@code #}/ {@code //} comments are skipped;
     * malformed lines are collected as diagnostics rather than aborting the batch. SRG names are
     * resolved through the lazily discovered default mapping source.
     */
    public static ParseResult parse(Iterable<String> lines) {
        return parse(lines, defaultMapper());
    }

    /**
     * Parse a batch of Forge AT lines with an explicit SRG→Mojmap mapper (self-test / seeded
     * resolver). Malformed lines are collected as diagnostics.
     */
    public static ParseResult parse(Iterable<String> lines, AtSrgMapper mapper) {
        List<AtEntry> entries = new ArrayList<>();
        List<String> diagnostics = new ArrayList<>();
        AtSrgMapper effective = mapper == null ? AtSrgMapper.empty() : mapper;
        for (String raw : lines) {
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) {
                continue;
            }
            AtEntry entry = parseLine(line, effective);
            if (entry == null) {
                diagnostics.add("malformed AT line: " + line);
            } else {
                entries.add(entry);
                if (entry.srgUnmapped()) {
                    diagnostics.add("unmapped SRG member: " + entry.owner() + " " + entry.name()
                            + entry.desc() + " (no mapping source and no inline comment; kept verbatim)");
                }
            }
        }
        return new ParseResult(entries, diagnostics);
    }

    /**
     * Parse one AT line: {@code <access[-f|+f]> <owner> [<member> [<descriptor>]]}.
     * Method entries accept either the classic {@code name descriptor} form or the compact
     * {@code name(descriptor)returnType} token used by Forge {@code accesstransformer.cfg} files.
     * Returns {@code null} when the line cannot be parsed. SRG names resolve through the default
     * mapping source.
     */
    public static AtEntry parseLine(String line) {
        return parseLine(line, defaultMapper());
    }

    /**
     * Parse one AT line with an explicit SRG→Mojmap mapper. Returns {@code null} when the line
     * cannot be parsed.
     */
    public static AtEntry parseLine(String line, AtSrgMapper mapper) {
        if (line == null) {
            return null;
        }
        AtSrgMapper effective = mapper == null ? AtSrgMapper.empty() : mapper;
        String source = line.trim();
        int hash = source.indexOf('#');
        String body = (hash >= 0 ? source.substring(0, hash) : source).trim();
        String comment = hash >= 0 ? source.substring(hash + 1).trim() : "";
        if (body.isEmpty()) {
            return null;
        }
        String[] parts = body.split("\\s+");
        if (parts.length < 2) {
            return null;
        }
        String modifier = parts[0];
        boolean removeFinal = false;
        boolean addFinal = false;
        if (modifier.endsWith("-f")) {
            removeFinal = true;
            modifier = modifier.substring(0, modifier.length() - 2);
        } else if (modifier.endsWith("+f")) {
            addFinal = true;
            modifier = modifier.substring(0, modifier.length() - 2);
        }
        Access access = parseAccess(modifier);
        if (access == null) {
            return null;
        }
        String owner = parts[1];
        if (owner.isEmpty()) {
            return null;
        }
        String ownerInternal = owner.replace('.', '/');
        String resolvedOwner = effective.resolveOwner(ownerInternal);

        String name = "";
        String desc = "";
        if (parts.length >= 3) {
            String member = parts[2];
            int paren = member.indexOf('(');
            if (paren >= 0) {
                name = member.substring(0, paren);
                desc = member.substring(paren);
                if (name.isEmpty()) {
                    return null;
                }
            } else {
                name = member;
                if (parts.length >= 4) {
                    desc = parts[3];
                }
            }
        }

        String resolvedName;
        String resolvedDesc;
        boolean srgUnmapped = false;
        if (name.isEmpty()) {
            resolvedName = "";
            resolvedDesc = "";
        } else if (desc.startsWith("(")) {
            boolean srg = AtSrgMapper.isSrgName(name);
            String mapped = effective.lookupMethod(ownerInternal, name, desc);
            if (mapped == null && !comment.isBlank()) {
                mapped = comment;
            }
            srgUnmapped = srg && mapped == null;
            resolvedName = mapped == null ? name : mapped;
            resolvedDesc = effective.resolveDescriptor(desc);
        } else {
            boolean srg = AtSrgMapper.isSrgName(name);
            String mapped = effective.lookupField(ownerInternal, name);
            if (mapped == null && !comment.isBlank()) {
                mapped = comment;
            }
            srgUnmapped = srg && mapped == null;
            resolvedName = mapped == null ? name : mapped;
            resolvedDesc = "";
        }

        return new AtEntry(access, ownerInternal, name, desc, source, removeFinal, addFinal, comment,
                resolvedOwner, resolvedName, resolvedDesc, srgUnmapped);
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
