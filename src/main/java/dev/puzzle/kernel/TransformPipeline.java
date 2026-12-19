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
package dev.puzzle.kernel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The kernel's transform pipeline: an immutable, ordered list of {@link ClassTransformer}s applied
 * left-to-right to a class before {@code defineClass}.
 *
 * <p>Ordering is {@code (stage, priority, registration index)} — stable and deterministic. On top of
 * the original plain chain the pipeline adds the four properties required by the forge-block
 * refactor plan:</p>
 * <ul>
 *   <li><b>Attribution</b> — every apply records which transformers touched the class, with byte
 *       lengths and SHA-256 before/after; {@link #report(String, Throwable)} renders the chain for
 *       crash logs ({@code VerifyError}/{@code ClassFormatError}).</li>
 *   <li><b>Dump</b> — {@code -Dpuzzle.dump.transform=<dir>} writes before/after bytes for each
 *       transformer that changed the class.</li>
 *   <li><b>Conflict detection</b> — duplicate transformer names inside one stage, or two owners
 *       explicitly claiming the same non-zero priority in a stage, are surfaced via
 *       {@link #conflicts()}.</li>
 *   <li><b>Optional caching</b> — {@code -Dpuzzle.transform.cache=true} memoises results by
 *       {@code (className, side, platform, pipeline snapshot, input hash)}. Off by default so the
 *       legacy behaviour is unchanged byte-for-byte.</li>
 * </ul>
 *
 * <p>The pipeline holds no mutable per-apply state (attribution is a bounded concurrent side table),
 * so concurrent class loading is safe as long as the transformers themselves are thread-safe.</p>
 */
public final class TransformPipeline {

    /** One ordered slot in the pipeline. */
    public record Entry(ClassTransformer transformer, TransformStage stage, int priority,
                        String owner, String name, int index) {
    }

    /** Attribution for one transformer application. */
    public record Step(int index, String transformer, String owner, TransformStage stage, int priority,
                       int beforeLength, int afterLength, String beforeSha, String afterSha,
                       boolean changed, boolean failed) {
    }

    /** Reported ordering hazard: two transformers claim the same slot. */
    public record Conflict(TransformStage stage, int priority, String reason, List<String> transformers) {
    }

    private record CacheKey(String className, TransformSide side, String platform, String snapshot,
                            String inputSha) {
    }

    private final String id;
    private final List<Entry> entries;
    private final List<Conflict> conflicts;
    private final String snapshot;
    private final ClassLoader loader;
    private final TransformSide defaultSide;
    private final String defaultPlatform;
    private final boolean cacheEnabled;
    private final boolean dumpEnabled;
    private final Path dumpDir;
    private final ConcurrentHashMap<String, List<Step>> attribution = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<CacheKey, byte[]> cache = new ConcurrentHashMap<>();
    private static final int ATTRIBUTION_LIMIT = 32_768;

    public TransformPipeline(String id, List<ClassTransformer> transformers) {
        this(id, transformers, null, TransformSide.current(), System.getProperty("puzzle.platform", "unknown"));
    }

    public TransformPipeline(String id, List<ClassTransformer> transformers, ClassLoader loader,
                             TransformSide side, String platform) {
        this.id = (id == null || id.isEmpty()) ? "pipeline" : id;
        this.loader = loader;
        this.defaultSide = side == null ? TransformSide.current() : side;
        this.defaultPlatform = (platform == null || platform.isEmpty()) ? "unknown" : platform;
        this.cacheEnabled = Boolean.getBoolean("puzzle.transform.cache");
        String dumpProperty = System.getProperty("puzzle.dump.transform");
        this.dumpEnabled = dumpProperty != null && !dumpProperty.isBlank();
        this.dumpDir = dumpEnabled ? Path.of(dumpProperty) : null;

        List<Entry> built = new ArrayList<>(transformers.size());
        for (ClassTransformer transformer : transformers) {
            Objects.requireNonNull(transformer, "transformer");
            TransformStage stage = transformer.stage() == null ? TransformStage.PATCH : transformer.stage();
            built.add(new Entry(transformer, stage, transformer.priority(), safeOwner(transformer),
                    transformer.name(), built.size()));
        }
        built.sort(Comparator.comparingInt((Entry e) -> e.stage().order())
                .thenComparingInt(Entry::priority)
                .thenComparingInt(Entry::index));
        this.entries = List.copyOf(built);
        this.conflicts = List.copyOf(detectConflicts(this.entries));
        this.snapshot = computeSnapshot(this.entries);
    }

    public TransformPipeline(List<ClassTransformer> transformers) {
        this("pipeline", transformers);
    }

    public static TransformPipeline of(ClassTransformer... transformers) {
        return new TransformPipeline("pipeline", List.of(transformers));
    }

    private static String safeOwner(ClassTransformer transformer) {
        try {
            String owner = transformer.owner();
            return owner == null || owner.isEmpty() ? "kernel" : owner;
        } catch (Throwable ignored) {
            return "kernel";
        }
    }

    private static List<Conflict> detectConflicts(List<Entry> entries) {
        List<Conflict> found = new ArrayList<>();
        Map<String, List<String>> byStageAndName = new LinkedHashMap<>();
        for (Entry e : entries) {
            byStageAndName.computeIfAbsent(e.stage() + "/" + e.name(), k -> new ArrayList<>())
                    .add(e.owner() + ":" + e.name());
        }
        for (Map.Entry<String, List<String>> group : byStageAndName.entrySet()) {
            if (group.getValue().size() > 1) {
                String stageName = group.getKey().substring(0, group.getKey().indexOf('/'));
                found.add(new Conflict(TransformStage.valueOf(stageName), 0,
                        "duplicate transformer name in stage", List.copyOf(group.getValue())));
            }
        }
        Map<String, List<Entry>> bySlot = new LinkedHashMap<>();
        for (Entry e : entries) {
            bySlot.computeIfAbsent(e.stage() + "/" + e.priority(), k -> new ArrayList<>()).add(e);
        }
        for (List<Entry> group : bySlot.values()) {
            if (group.size() < 2 || group.get(0).priority() == 0) {
                continue;
            }
            List<String> owners = new ArrayList<>();
            for (Entry e : group) {
                if (!owners.contains(e.owner())) {
                    owners.add(e.owner());
                }
            }
            if (owners.size() > 1) {
                List<String> labels = new ArrayList<>();
                for (Entry e : group) {
                    labels.add(e.owner() + ":" + e.name());
                }
                found.add(new Conflict(group.get(0).stage(), group.get(0).priority(),
                        "same explicit priority claimed by multiple owners", List.copyOf(labels)));
            }
        }
        return found;
    }

    private static String computeSnapshot(List<Entry> entries) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Entry e : entries) {
                digest.update((e.stage().name() + "|" + e.priority() + "|" + e.owner() + "|" + e.name() + "\n")
                        .getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest(), 0, 8);
        } catch (NoSuchAlgorithmException impossible) {
            return "nohash";
        }
    }

    public String id() {
        return id;
    }

    /** Immutable, already ordered entries. */
    public List<Entry> entries() {
        return entries;
    }

    /** Ordering hazards discovered while sorting; empty for a healthy pipeline. */
    public List<Conflict> conflicts() {
        return conflicts;
    }

    /** Short hash of the ordered transformer list; part of cache keys and reports. */
    public String snapshot() {
        return snapshot;
    }

    public boolean cacheEnabled() {
        return cacheEnabled;
    }

    public byte[] apply(String name, byte[] bytes) {
        TransformContext ctx = new TransformContext(name, loader, defaultSide, defaultPlatform,
                HierarchyResolver.OBJECT_ONLY);
        return apply(ctx, bytes);
    }

    /** Applies the pipeline for an explicit context. */
    public byte[] apply(TransformContext ctx, byte[] in) {
        if (in == null) {
            return null;
        }
        String className = ctx.className();
        CacheKey key = null;
        if (cacheEnabled) {
            key = new CacheKey(className, ctx.side(), ctx.platform(), snapshot, sha256(in));
            byte[] hit = cache.get(key);
            if (hit != null) {
                return hit.clone();
            }
        }
        byte[] current = in;
        List<Step> steps = new ArrayList<>();
        int sequence = 0;
        for (Entry e : entries) {
            boolean applies;
            try {
                applies = e.transformer().appliesTo(className);
            } catch (Throwable failure) {
                record(className, steps);
                throw new TransformException(className, id, e.name(), e.stage(), e.owner(),
                        renderReport(className, ctx, steps, e, failure), failure);
            }
            if (!applies) {
                continue;
            }
            byte[] out;
            try {
                out = e.transformer().transform(ctx, current);
            } catch (Throwable failure) {
                Step failed = new Step(sequence, e.name(), e.owner(), e.stage(), e.priority(),
                        current == null ? 0 : current.length, -1,
                        current == null ? "-" : sha256(current), "-", true, true);
                steps.add(failed);
                record(className, steps);
                throw new TransformException(className, id, e.name(), e.stage(), e.owner(),
                        renderReport(className, ctx, steps, e, failure), failure);
            }
            if (out == null) {
                steps.add(new Step(sequence, e.name(), e.owner(), e.stage(), e.priority(),
                        current.length, 0, sha256(current), "-", true, false));
                record(className, steps);
                current = null;
                break;
            }
            boolean changed = !Arrays.equals(current, out);
            if (changed || Diag.enabled("transform")) {
                String beforeSha = sha256(current);
                String afterSha = changed ? sha256(out) : beforeSha;
                steps.add(new Step(sequence, e.name(), e.owner(), e.stage(), e.priority(),
                        current.length, out.length, beforeSha, afterSha, changed, false));
                if (changed) {
                    dumpStep(className, sequence, e, current, out);
                }
            }
            current = out;
            sequence++;
        }
        if (!steps.isEmpty()) {
            record(className, steps);
        }
        if (cacheEnabled && current != null) {
            cache.put(key, current.clone());
        }
        return current;
    }

    private void record(String className, List<Step> steps) {
        if (steps.isEmpty()) {
            return;
        }
        if (attribution.size() >= ATTRIBUTION_LIMIT) {
            attribution.clear();
        }
        attribution.put(className, List.copyOf(steps));
    }

    /** Attribution recorded for the last apply of {@code className}; empty when untouched. */
    public List<Step> attributionOf(String className) {
        List<Step> steps = attribution.get(className);
        return steps == null ? List.of() : steps;
    }

    /**
     * Renders the attribution report for a class, optionally tied to a linkage/verify failure.
     * Used by the class loader when {@code defineClass} throws.
     */
    public String report(String className, Throwable failure) {
        TransformContext ctx = new TransformContext(className, loader, defaultSide, defaultPlatform,
                HierarchyResolver.OBJECT_ONLY);
        return renderReport(className, ctx, attributionOf(className), null, failure);
    }

    private String renderReport(String className, TransformContext ctx, List<Step> steps,
                                Entry failedEntry, Throwable failure) {
        StringBuilder out = new StringBuilder();
        out.append("[Puzzle] transform attribution · class=").append(className)
                .append(" · pipeline=").append(id)
                .append(" · snapshot=").append(snapshot)
                .append(" · side=").append(ctx.side())
                .append(" · platform=").append(ctx.platform());
        if (failure != null) {
            out.append(" · failure=").append(failure.getClass().getName());
            if (failure.getMessage() != null) {
                out.append(": ").append(failure.getMessage());
            }
        }
        out.append('\n');
        if (steps.isEmpty()) {
            out.append("  (no transformer modified this class)\n");
        }
        for (Step s : steps) {
            out.append("  #").append(s.index())
                    .append(' ').append(s.stage())
                    .append(" p=").append(s.priority())
                    .append(' ').append(s.owner()).append('/').append(s.transformer())
                    .append(' ').append(s.beforeLength()).append("->").append(s.afterLength())
                    .append(" bytes ").append(shortSha(s.beforeSha())).append("->").append(shortSha(s.afterSha()))
                    .append(s.changed() ? " changed" : " unchanged");
            if (s.failed()) {
                out.append(" FAILED");
            }
            out.append('\n');
        }
        if (failedEntry != null) {
            out.append("  failed at: ").append(failedEntry.stage()).append('/').append(failedEntry.owner())
                    .append('/').append(failedEntry.name()).append('\n');
        }
        return out.toString();
    }

    private static String shortSha(String sha) {
        return sha == null || sha.length() <= 12 ? String.valueOf(sha) : sha.substring(0, 12);
    }

    private void dumpStep(String className, int sequence, Entry e, byte[] before, byte[] after) {
        if (!dumpEnabled || dumpDir == null) {
            return;
        }
        try {
            Path dir = dumpDir.resolve(className.replace('.', '/'));
            Files.createDirectories(dir);
            String owner = e.owner().replaceAll("[^A-Za-z0-9._-]", "_");
            String name = e.name().replaceAll("[^A-Za-z0-9._-]", "_");
            String stem = String.format("%02d-%s-%s-%s", sequence, e.stage(), owner, name);
            Files.write(dir.resolve(stem + ".in.class"), before);
            Files.write(dir.resolve(stem + ".out.class"), after);
        } catch (IOException | RuntimeException ignored) {
            // dumping must never break class loading
        }
    }

    /** Writes a final class file after a defineClass failure, when transform dumping is on. */
    public void dumpFailed(String className, byte[] bytes) {
        if (!dumpEnabled || dumpDir == null || bytes == null) {
            return;
        }
        try {
            Path target = dumpDir.resolve("failed").resolve(className.replace('.', '/') + ".class");
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
        } catch (IOException | RuntimeException ignored) {
            // best effort
        }
    }

    public static String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            return "nohash";
        }
    }
}
