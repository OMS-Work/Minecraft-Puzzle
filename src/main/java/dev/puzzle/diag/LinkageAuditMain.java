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
package dev.puzzle.diag;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CLI entry point for the linkage auditor.
 *
 * <p>Usage (Windows PowerShell):</p>
 * <pre>
 * java -cp "build\classes;libs\*" dev.puzzle.diag.LinkageAuditMain \
 *   --mods run-test\mods --runtime run-test\.puzzle\game\minecraft-1.21.1-mojmap.jar --runtime build\classes --runtime libs --out linkage-report.json
 * </pre>
 *
 * <p>Usage (Git Bash):</p>
 * <pre>
 * java -cp "build/classes:libs/*" dev.puzzle.diag.LinkageAuditMain \
 *   --mods run-test/mods --runtime run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar --runtime build/classes --runtime libs --out linkage-report.json
 * </pre>
 *
 * <p>Parameters:</p>
 * <ul>
 *   <li>{@code --mods <dir|jar[,jar...]}: mod directory or explicit jar / {@code *.PulMod} list.</li>
 *   <li>{@code --runtime <jar|dir[,jar|dir...]}: runtime classpath entries; repeatable. A directory
 *       is treated both as a class root and as a holder of top-level {@code *.jar} files.</li>
 *   <li>{@code --out <path>}: report JSON destination.</li>
 *   <li>{@code --include-vanilla-members <true|false>}: when false, skip member-level checks on
 *       {@code net.minecraft.*} owners (class existence only). Default {@code true}.</li>
 *   <li>{@code --quiet}: suppress console summary.</li>
 * </ul>
 *
 * <p>Paths are handled through {@link java.nio.file.Path}; splits accept both {@link java.io.File#pathSeparator}
 * and commas, so the same command line works on Windows and Git Bash.</p>
 */
public final class LinkageAuditMain {

    private LinkageAuditMain() {
    }

    public static void main(String[] args) throws IOException {
        List<Path> mods = new ArrayList<>();
        List<Path> runtime = new ArrayList<>();
        Path out = null;
        Path gameJar = null;
        boolean includeVanillaMembers = true;
        boolean quiet = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--mods" -> mods.addAll(splitPaths(next(args, ++i, arg)));
                case "--runtime" -> runtime.addAll(splitPaths(next(args, ++i, arg)));
                case "--out" -> out = Paths.get(next(args, ++i, arg));
                case "--game-jar" -> gameJar = Paths.get(next(args, ++i, arg));
                case "--include-vanilla-members" ->
                        includeVanillaMembers = Boolean.parseBoolean(next(args, ++i, arg));
                case "--quiet" -> quiet = true;
                default -> throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }

        if (out == null) {
            throw new IllegalArgumentException("--out is required");
        }
        if (mods.isEmpty()) {
            throw new IllegalArgumentException("--mods is required");
        }

        List<Path> modFiles = expandMods(mods);
        List<Path> runtimeEntries = expandRuntime(runtime);

        LinkageAuditor auditor = new LinkageAuditor(includeVanillaMembers, quiet);
        LinkageReport report = auditor.audit(modFiles, runtimeEntries, gameJar);

        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        if (out.getParent() != null) {
            Files.createDirectories(out.getParent());
        }
        Files.writeString(out, gson.toJson(report));

        if (!quiet) {
            printSummary(report, out);
        }
    }

    private static List<Path> expandMods(List<Path> inputs) throws IOException {
        List<Path> result = new ArrayList<>();
        for (Path input : inputs) {
            if (Files.isDirectory(input)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(input)) {
                    for (Path entry : stream) {
                        String name = entry.getFileName().toString();
                        if (name.endsWith(".jar") || name.endsWith(".PulMod")) {
                            result.add(entry);
                        }
                    }
                }
            } else {
                result.add(input);
            }
        }
        return result;
    }

    private static List<Path> expandRuntime(List<Path> inputs) {
        return new ArrayList<>(inputs);
    }

    private static List<Path> splitPaths(String value) {
        List<Path> result = new ArrayList<>();
        String[] parts = value.split("[" + java.io.File.pathSeparator + ",]");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(Paths.get(trimmed));
            }
        }
        return result;
    }

    private static String next(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value for " + flag);
        }
        return args[index];
    }

    private static void printSummary(LinkageReport report, Path out) {
        System.out.println("Linkage audit report: " + out.toAbsolutePath());
        System.out.println("  mods: " + report.mods.size());
        System.out.println("  runtime entries: " + report.runtimeEntries.size());
        System.out.println("  total missing: " + report.summary.totalMissing);
        System.out.println("  by category:");
        for (Map.Entry<String, Integer> e : report.summary.byCategory.entrySet()) {
            System.out.println("    " + e.getKey() + ": " + e.getValue());
        }
        System.out.println("  by mod:");
        for (Map.Entry<String, Integer> e : report.summary.byMod.entrySet()) {
            System.out.println("    " + e.getKey() + ": " + e.getValue());
        }
    }
}
