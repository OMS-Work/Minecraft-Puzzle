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

import net.fabricmc.tinyremapper.OutputConsumerPath;
import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/** Deobfuscates the vanilla jar to Mojang names once, then caches it. tiny-remapper is used instead of a naive ASM pass because it resolves the class hierarchy, which matters for inherited/overridden… */
public final class GameRemapper {

    public static final String REMAPPER_VERSION = "puzzle-remap-1";

    private GameRemapper() {
    }

    public static Path ensure(MinecraftInstall install, Path cache, String version) throws IOException {
        Path gameDir = cache.resolve("game");
        Files.createDirectories(gameDir);
        Path target = gameDir.resolve("minecraft-" + version + "-mojmap.jar");
        Path stamp = gameDir.resolve("minecraft-" + version + ".stamp");

        String expected = digest(install, version);
        if (Files.isRegularFile(target) && Files.isRegularFile(stamp)
                && expected.equals(Files.readString(stamp, StandardCharsets.UTF_8).trim())) {
            System.out.println("[Puzzle] using cached deobfuscated jar " + target.getFileName());
            return target;
        }

        Path tiny = cache.resolve("mappings").resolve(version + "-official-named.tiny");
        if (!Files.isRegularFile(tiny)) {
            long start = System.currentTimeMillis();
            ProguardToTiny.convert(install.mappings(), tiny);
            System.out.println("[Puzzle] converted Mojang mappings in "
                    + (System.currentTimeMillis() - start) + " ms");
        }

        long start = System.currentTimeMillis();
        System.out.println("[Puzzle] deobfuscating " + install.clientJar().getFileName()
                + " (first launch, this takes a while)");
        TinyRemapper remapper = TinyRemapper.newRemapper()
                .withMappings(TinyUtils.createTinyMappingProvider(tiny, "official", "named"))
                .ignoreConflicts(true)
                .renameInvalidLocals(false)
                .build();
        try {
            remapper.readClassPath(install.libraries().toArray(Path[]::new));
            remapper.readInputs(install.clientJar());
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            Path unsigned = target.resolveSibling(target.getFileName() + ".unsigned");
            Files.deleteIfExists(tmp);
            Files.deleteIfExists(unsigned);
            try (OutputConsumerPath output = new OutputConsumerPath.Builder(tmp)
                    .assumeArchive(true)
                    .build()) {
                output.addNonClassFiles(install.clientJar());
                remapper.apply(output);
            }
            // The vanilla jar is signed; rewritten classes can never match its digests, so the signatures (and the per-entry digest attributes in the manifest) must go.
            dev.puzzle.launch.JarSanitizer.stripSignatures(tmp, unsigned);
            Files.move(unsigned, target, StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(tmp);
        } finally {
            remapper.finish();
        }
        Files.writeString(stamp, expected + "\n", StandardCharsets.UTF_8);
        System.out.println("[Puzzle] deobfuscated in " + (System.currentTimeMillis() - start)
                + " ms -> " + target.getFileName());
        return target;
    }

    private static String digest(MinecraftInstall install, String version) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(REMAPPER_VERSION.getBytes(StandardCharsets.UTF_8));
            digest.update(version.getBytes(StandardCharsets.UTF_8));
            for (Path path : List.of(install.clientJar(), install.mappings())) {
                digest.update(path.getFileName().toString().getBytes(StandardCharsets.UTF_8));
                digest.update(Long.toString(Files.size(path)).getBytes(StandardCharsets.UTF_8));
                digest.update(Long.toString(Files.getLastModifiedTime(path).toMillis()).getBytes(StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    /** Extracts log4j2.xml so the game's logging config applies to the launcher JVM. */
    public static Path extractLog4j(Path gameJar, Path cache) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(gameJar.toFile())) {
            var entry = zip.getEntry("log4j2.xml");
            if (entry == null) {
                return null;
            }
            Path out = cache.resolve("log4j2.xml");
            try (InputStream in = zip.getInputStream(entry)) {
                Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
            }
            return out;
        } catch (IOException e) {
            return null;
        }
    }
}
