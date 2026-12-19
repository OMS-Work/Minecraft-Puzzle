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
package dev.puzzle.stub;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runtime hit counter for generated shape stubs.
 *
 * <p>Every generated stub method calls {@link #hit(String, String, String, String)} the first
 * time it is invoked; the tracker counts every call, dedupes the log line (first hit plus a
 * fixed-throttle repeat) so a hot stub cannot flood the console, and keeps a machine-readable
 * snapshot for the self-test / diagnostics. A stub that runs but silently does nothing is the
 * "shape correct, feature missing" failure mode this guard exists to surface (LONGTAIL_PLAN §2.2).</p>
 *
 * <p>Configuration (system properties):</p>
 * <ul>
 *   <li>{@code puzzle.stub.off=true} — disable all stub hit recording.</li>
 *   <li>{@code puzzle.stub.trace=true} — log every hit (no throttle).</li>
 *   <li>{@code puzzle.stub.every=N} — repeat a logged hit every N calls (default 50).</li>
 * </ul>
 */
public final class StubTracker {

    /** One registered stub entry parsed from {@code META-INF/puzzle-stubs.json}. */
    public record StubRecord(String owner, String member, String desc, String source, String note) {
    }

    private static final Map<String, AtomicLong> COUNTS = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_LOGGED = new ConcurrentHashMap<>();
    private static final List<StubRecord> REGISTERED = Collections.synchronizedList(new ArrayList<>());
    private static final ThreadLocal<String> CURRENT_MOD = new ThreadLocal<>();

    private static final long THROTTLE_EVERY;
    private static final boolean DISABLED;
    private static final boolean TRACE;

    static {
        DISABLED = Boolean.getBoolean("puzzle.stub.off");
        TRACE = Boolean.getBoolean("puzzle.stub.trace");
        long every = 50;
        String raw = System.getProperty("puzzle.stub.every");
        if (raw != null) {
            try {
                every = Math.max(1, Long.parseLong(raw.trim()));
            } catch (NumberFormatException ignored) {
                // keep default
            }
        }
        THROTTLE_EVERY = every;
        loadManifest();
    }

    private StubTracker() {
    }

    /** Bind the mod id the loading thread is currently constructing/loading (unset after). */
    public static void setCurrentMod(String modId) {
        if (modId == null || modId.isBlank()) {
            CURRENT_MOD.remove();
        } else {
            CURRENT_MOD.set(modId);
        }
    }

    /** Clear the per-thread current-mod binding (called after mod load completes). */
    public static void clearCurrentMod() {
        CURRENT_MOD.remove();
    }

    private static String currentMod() {
        String mod = CURRENT_MOD.get();
        return mod == null || mod.isBlank() ? "unknown" : mod;
    }

    /**
     * Record a stub invocation. Called by generated stub bytecode; safe to call from any thread.
     *
     * @param owner  stub owner internal name (slash-separated)
     * @param member stub member name ("" for class stub / constructor)
     * @param desc   JVMC descriptor ("" when none)
     * @param note   free-form source note recorded in the stub manifest
     */
    public static void hit(String owner, String member, String desc, String note) {
        if (DISABLED) {
            return;
        }
        String key = owner + "#" + member + desc;
        long count = COUNTS.computeIfAbsent(key, k -> new AtomicLong()).incrementAndGet();
        long last = LAST_LOGGED.getOrDefault(key, 0L);
        boolean shouldLog = TRACE || last == 0 || count % THROTTLE_EVERY == 0;
        if (shouldLog) {
            LAST_LOGGED.put(key, count);
            String stub = owner + "#" + member + desc;
            String suffix = note == null || note.isBlank() ? "" : (" (" + note + ")");
            System.out.println("[Puzzle] stub hit: mod=" + currentMod() + " stub=" + stub
                    + " calls=" + count + suffix);
        }
    }

    /** Total recorded hits for one stub key. */
    public static long count(String owner, String member, String desc) {
        AtomicLong n = COUNTS.get(owner + "#" + member + desc);
        return n == null ? 0 : n.get();
    }

    /** Snapshot: stub key -> recorded call count. */
    public static Map<String, Long> snapshot() {
        Map<String, Long> out = new LinkedHashMap<>();
        COUNTS.forEach((k, v) -> out.put(k, v.get()));
        return Collections.unmodifiableMap(out);
    }

    /** Registered stub records parsed from the generated manifest (immutable list). */
    public static List<StubRecord> registered() {
        return Collections.unmodifiableList(new ArrayList<>(REGISTERED));
    }

    /** Reset counters and logged markers (self-test use only). */
    public static void reset() {
        COUNTS.clear();
        LAST_LOGGED.clear();
    }

    private static void loadManifest() {
        String[] paths = {
                "META-INF/puzzle-stubs.json",
                "/META-INF/puzzle-stubs.json",
        };
        for (String path : paths) {
            try (InputStream in = StubTracker.class.getResourceAsStream(path)) {
                if (in == null) {
                    continue;
                }
                parseManifest(in);
                return;
            } catch (IOException ignored) {
                // fall through to the next path
            }
        }
    }

    private static void parseManifest(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        // Minimal JSON extraction without a dependency: the manifest is generated by
        // tools/gen_shims.py and has a fixed shape. Read entries array of objects with
        // owner/member/desc/source/note string fields.
        String text = sb.toString();
        int entries = text.indexOf("\"stubs\"");
        if (entries < 0) {
            return;
        }
        int bracket = text.indexOf('[', entries);
        if (bracket < 0) {
            return;
        }
        int end = findArrayEnd(text, bracket);
        String body = text.substring(bracket, end + 1);
        int objStart = 0;
        while (true) {
            int start = body.indexOf('{', objStart);
            if (start < 0) {
                break;
            }
            int stop = body.indexOf('}', start);
            if (stop < 0) {
                break;
            }
            String obj = body.substring(start, stop + 1);
            REGISTERED.add(new StubRecord(
                    field(obj, "owner"),
                    field(obj, "member"),
                    field(obj, "desc"),
                    field(obj, "source"),
                    field(obj, "note")));
            objStart = stop + 1;
        }
    }

    /** Scan a JSON array bracket range, ignoring brackets that appear inside string literals. */
    private static int findArrayEnd(String text, int bracket) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = bracket; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return text.length() - 1;
    }

    private static String field(String obj, String name) {
        String key = "\"" + name + "\"";
        int idx = obj.indexOf(key);
        if (idx < 0) {
            return "";
        }
        int colon = obj.indexOf(':', idx);
        if (colon < 0) {
            return "";
        }
        int q1 = obj.indexOf('"', colon + 1);
        if (q1 < 0) {
            return "";
        }
        int q2 = obj.indexOf('"', q1 + 1);
        if (q2 < 0) {
            return "";
        }
        return obj.substring(q1 + 1, q2);
    }
}
