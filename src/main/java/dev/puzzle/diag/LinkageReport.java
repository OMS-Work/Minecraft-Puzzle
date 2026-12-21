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
package dev.puzzle.diag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Data model for the linkage audit report, serialized to JSON by Gson. */
public final class LinkageReport {

    /** Report schema version; bumped when fields are added (1.1: patchRules + rule + patch-rule-covered). */
    public String reportVersion = "1.1";

    /** ISO-8601 timestamp of report generation. */
    public String generatedAt;

    /** Declarative patch-rule set manifest (kernel-patch) consulted for patch-rule reconciliation. */
    public Map<String, Object> patchRules = new LinkedHashMap<>();

    /** Game (vanilla mojmap) jar the runtime was audited against, if any. */
    public String gameJar;

    /** Audited mod file names (leaf file name, as passed to the auditor). */
    public List<String> mods = new ArrayList<>();

    /** Runtime entries contributed via {@code --runtime} (jar paths / class roots). */
    public List<String> runtimeEntries = new ArrayList<>();

    /** Aggregate counters. */
    public Summary summary = new Summary();

    /** Every unresolved symbol, deduplicated by (mod, kind, owner, name, desc). */
    public List<Missing> missing = new ArrayList<>();

    /** Aggregate counters grouped by category and by mod. */
    public static final class Summary {
        public int totalMissing;
        public Map<String, Integer> byCategory = new LinkedHashMap<>();
        public Map<String, Integer> byMod = new LinkedHashMap<>();
    }

    /** One unresolved symbol reference. */
    public static final class Missing {
        public String mod;
        public String kind;
        public String owner;
        public String name;
        public String desc;
        public String category;
        /** Coverage rule coordinate ({@code id@version}) for {@code patch-rule-covered} entries. */
        public String rule;
        public String attribution;
        public List<String> referencedBy = new ArrayList<>();
    }
}
