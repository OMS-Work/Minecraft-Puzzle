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
package dev.puzzle.kernel.patch;

import dev.puzzle.kernel.ClassTransformer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An immutable set of {@link PatchRule}s for one Minecraft version line. Rules are versioned data:
 * the same rule id can be re-declared per MC line (1.21.1, ...) and the manifest lists every rule
 * with its id, version, stage and provided symbols for reports and link-audit reconciliation.
 */
public final class PatchRuleSet {

    private final String name;
    private final String version;
    private final String mcVersion;
    private final List<PatchRule> rules;

    public PatchRuleSet(String name, String version, String mcVersion, List<PatchRule> rules) {
        this.name = name;
        this.version = version;
        this.mcVersion = mcVersion;
        this.rules = List.copyOf(rules);
    }

    public String name() {
        return name;
    }

    public String version() {
        return version;
    }

    public String mcVersion() {
        return mcVersion;
    }

    public List<PatchRule> rules() {
        return rules;
    }

    /** Pipeline transformers for every rule in this set, in declaration order. */
    public List<ClassTransformer> transformers() {
        List<ClassTransformer> list = new ArrayList<>(rules.size());
        for (PatchRule rule : rules) {
            list.add(rule.transformer());
        }
        return list;
    }

    /** The rule that provides the given symbol, if any. */
    public Optional<PatchRule> ruleProviding(String kind, String owner, String name, String desc) {
        for (PatchRule rule : rules) {
            if (rule.provides(kind, owner, name, desc)) {
                return Optional.of(rule);
            }
        }
        return Optional.empty();
    }

    public boolean provides(String kind, String owner, String name, String desc) {
        return ruleProviding(kind, owner, name, desc).isPresent();
    }

    /** Machine-readable manifest for reports / the link auditor. */
    public Map<String, Object> manifest() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", name);
        out.put("version", version);
        out.put("mcVersion", mcVersion);
        List<Map<String, Object>> ruleList = new ArrayList<>();
        for (PatchRule rule : rules) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", rule.id());
            entry.put("version", rule.version());
            entry.put("coordinate", rule.coordinate());
            entry.put("mcVersion", rule.mcVersion());
            entry.put("stage", rule.stage().name());
            entry.put("priority", rule.priority());
            entry.put("description", rule.description());
            List<Map<String, Object>> provided = new ArrayList<>();
            for (ProvidedMember member : rule.provides()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("kind", member.kind());
                m.put("owner", member.owner());
                m.put("name", member.name());
                m.put("desc", member.desc());
                provided.add(m);
            }
            entry.put("provides", provided);
            ruleList.add(entry);
        }
        out.put("rules", ruleList);
        return out;
    }
}
