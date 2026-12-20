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
package dev.puzzle.launch;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Stage 1 of the loader: prepares a vanilla installation (deobfuscated + cached), then starts the game JVM in a controlled working directory. */
public final class Launch {

    public static void main(String[] args) throws Exception {
        Options options = Options.parse(args);
        Path home = Path.of(System.getProperty("puzzle.home", ".")).toAbsolutePath().normalize();
        Path gameDir = options.gameDir.toAbsolutePath().normalize();
        Files.createDirectories(gameDir);
        Path cache = gameDir.resolve(".puzzle");

        MinecraftInstall install = options.versionJson != null
                ? MinecraftInstall.resolve(options.versionJson,
                        options.clientJar != null ? options.clientJar
                                : options.versionJson.resolveSibling(
                                        options.versionJson.getFileName().toString()
                                                .replace(".json", ".jar")),
                        resolveLibrariesDir(options),
                        resolveAssetsDir(options, gameDir),
                        cache, options.mcVersion,
                        new MinecraftInstall.Account(options.username, options.uuid,
                                options.accessToken, options.userType))
                : MinecraftInstall.resolve(metaDirectory(), cache, options.mcVersion);
        Path gameJar = GameRemapper.ensure(install, cache, options.mcVersion);
        Path log4j = GameRemapper.extractLog4j(gameJar, cache);

        if (options.prepareOnly) {
            System.out.println("[Puzzle] prepared: version=" + options.mcVersion
                    + " libraries=" + install.libraries().size()
                    + " natives=" + install.natives().size()
                    + " assets=" + install.assetsDir());
            return;
        }

        if (options.target == Target.SERVER && options.acceptEula) {
            Files.writeString(gameDir.resolve("eula.txt"), "eula=true\n", StandardCharsets.UTF_8);
            System.out.println("[Puzzle] eula.txt written (--accept-eula)");
        }

        List<String> classpath = new ArrayList<>();
        classpath.add(loaderClasspathEntry(home, options).toString());
        Path libs = home.resolve("libs");
        if (Files.isDirectory(libs)) {
            try (var stream = Files.list(libs)) {
                stream.filter(p -> p.toString().endsWith(".jar")).sorted()
                        .forEach(p -> classpath.add(p.toString()));
            }
        }
        for (Path library : install.libraries()) {
            classpath.add(library.toString());
        }

        String mainClass = options.target == Target.SERVER ? "net.minecraft.server.Main" : install.clientMainClass();
        if (options.target == Target.CLIENT && mainClass != null
                && (mainClass.startsWith("net.fabricmc.") || mainClass.startsWith("net.neoforged.")
                        || mainClass.startsWith("cpw.mods.bootstraplauncher.")
                        || mainClass.startsWith("cpw.mods.modlauncher."))) {
            // Version JSONs from Fabric/NeoForge/Forge launchers point at their own bootstrap class
            // (e.g. Fabric's KnotClient or NeoForge's BootstrapLauncher), which Puzzle replaces with
            // its built-in loaders.
            System.out.println("[Puzzle] client main class " + mainClass
                    + " replaced by net.minecraft.client.main.Main");
            mainClass = "net.minecraft.client.main.Main";
        }
        List<String> gameArgs = new ArrayList<>();
        if (options.target == Target.SERVER) {
            gameArgs.add("--nogui");
        } else {
            for (String arg : install.clientArgs()) {
                String resolved = arg
                        .replace("${assets_root}", install.assetsDir().toString())
                        .replace("${game_directory}", gameDir.toString())
                        .replace("${assets_index_name}", install.assetsIndex());
                if (!resolved.contains("${")) {
                    gameArgs.add(resolved);
                }
            }
            System.out.println("[Puzzle] client assets: " + install.assetsDir()
                    + " index " + install.assetsIndex());
        }
        gameArgs.addAll(options.gameArgs);

        List<String> command = new ArrayList<>();
        command.add(ProcessHandle.current().info().command().orElse(javaBinary()));
        command.addAll(options.jvmArgs);
        if (System.getenv("PUZZLE_MIXIN_DEBUG") != null) {
            command.add("-Dmixin.debug=true");
            command.add("-Dmixin.debug.verbose=true");
        }
        command.add("-Dpuzzle.home=" + home);
        command.add("-Dpuzzle.gameDir=" + gameDir);
        if (options.target == Target.CLIENT) {
            if (System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("mac")) {
                // GLFW on macOS must run on the process' first thread.
                command.add("-XstartOnFirstThread");
            }
            command.add("-Djava.library.path=" + install.nativePath());
            command.add("-Dminecraft.launcher.brand=Puzzle");
            command.add("-Dminecraft.launcher.version=0.1.0");
        }
        if (log4j != null) {
            command.add("-Dlog4j.configurationFile=" + log4j);
        }
        command.add("-cp");
        command.add(String.join(File.pathSeparator, classpath));
        command.add("dev.puzzle.boot.Bootstrap");
        command.add("--game-jar");
        command.add(gameJar.toString());
        command.add("--mods");
        command.add(options.modsDir.toAbsolutePath().normalize().toString());
        command.add("--main-class");
        command.add(mainClass);
        command.add("--target");
        command.add(options.target.name().toLowerCase(Locale.ROOT));
        command.add("--");
        command.addAll(gameArgs);

        System.out.println("[Puzzle] target=" + options.target + " mc=" + options.mcVersion
                + " gameDir=" + gameDir);
        System.out.println("[Puzzle] WIP: 0.1.0 是未完成的开发中版本，仅供测试，请勿用于日常游戏 / incomplete build");
        System.out.println("[Puzzle] starting game JVM (" + install.libraries().size() + " libraries)");
        Process process = new ProcessBuilder(command)
                .directory(gameDir.toFile())
                .inheritIO()
                .start();
        Runtime.getRuntime().addShutdownHook(new Thread(process::destroy));
        System.exit(process.waitFor());
    }

    private static String javaBinary() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    private static Path loaderClasspathEntry(Path home, Options options) {
        Path jar = home.resolve("puzzle.jar");
        return Files.isRegularFile(jar) ? jar : home.resolve("build/classes");
    }

    private static Path metaDirectory() {
        String fromEnv = System.getenv("PUZZLE_META");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return Path.of(fromEnv);
        }
        String fromProperty = System.getProperty("puzzle.meta");
        if (fromProperty != null && !fromProperty.isBlank()) {
            return Path.of(fromProperty);
        }
        return Path.of(System.getProperty("user.home"),
                "Library", "Application Support", "ModrinthApp", "meta");
    }

    private static Path metaRootFromVersion(Path versionJson) {
        Path parent = versionJson.toAbsolutePath().normalize().getParent();
        if (parent == null || parent.getParent() == null) {
            return null;
        }
        Path versions = parent.getParent();
        return "versions".equals(String.valueOf(versions.getFileName())) ? versions.getParent() : null;
    }

    private static Path resolveLibrariesDir(Options options) {
        if (options.librariesDir != null) {
            return options.librariesDir;
        }
        Path metaRoot = metaRootFromVersion(options.versionJson);
        if (metaRoot != null && Files.isDirectory(metaRoot.resolve("libraries"))) {
            return metaRoot.resolve("libraries");
        }
        return metaDirectory().resolve("libraries");
    }

    private static Path resolveAssetsDir(Options options, Path gameDir) throws IOException {
        if (options.assetsDir != null) {
            return options.assetsDir;
        }
        String assetIndex = versionAssetIndex(options.versionJson);
        List<Path> candidates = new ArrayList<>();
        candidates.add(gameDir.resolve("assets"));
        Path metaRoot = metaRootFromVersion(options.versionJson);
        if (metaRoot != null) {
            candidates.add(metaRoot.resolve("assets"));
        }
        candidates.add(metaDirectory().resolve("assets"));
        if (assetIndex != null) {
            for (Path candidate : candidates) {
                if (Files.isRegularFile(candidate.resolve("indexes").resolve(assetIndex + ".json"))) {
                    return candidate;
                }
            }
        }
        for (Path candidate : candidates) {
            if (Files.isDirectory(candidate.resolve("indexes"))) {
                return candidate;
            }
        }
        return candidates.get(0);
    }

    private static String versionAssetIndex(Path versionJson) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(versionJson, StandardCharsets.UTF_8)).getAsJsonObject();
        return root.has("assetIndex") && root.getAsJsonObject("assetIndex").has("id")
                ? root.getAsJsonObject("assetIndex").get("id").getAsString() : null;
    }

    enum Target {
        SERVER, CLIENT
    }

    static final class Options {
        String mcVersion = "1.21.1";
        Path gameDir = Path.of(".");
        Path modsDir = Path.of("mods");
        Path versionJson;
        Path clientJar;
        Path librariesDir;
        Path assetsDir;
        Target target = Target.SERVER;
        boolean acceptEula;
        boolean prepareOnly;
        String username = "Puzzle";
        String uuid = "00000000000000000000000000000000";
        String accessToken = "0";
        String userType = "legacy";
        final List<String> jvmArgs = new ArrayList<>();
        final List<String> gameArgs = new ArrayList<>();

        static Options parse(String[] args) throws IOException {
            Options options = new Options();
            int i = 0;
            while (i < args.length) {
                String arg = args[i];
                switch (arg) {
                    case "--target" -> options.target = Target.valueOf(args[++i].toUpperCase(Locale.ROOT));
                    case "--game-dir" -> options.gameDir = Path.of(args[++i]);
                    case "--mods" -> options.modsDir = Path.of(args[++i]);
                    case "--version-json" -> options.versionJson = Path.of(args[++i]);
                    case "--client-jar" -> options.clientJar = Path.of(args[++i]);
                    case "--libraries-dir" -> options.librariesDir = Path.of(args[++i]);
                    case "--assets-dir" -> options.assetsDir = Path.of(args[++i]);
                    case "--mc" -> options.mcVersion = args[++i];
                    case "--accept-eula" -> options.acceptEula = true;
                    case "--prepare-only" -> options.prepareOnly = true;
                    case "--username" -> options.username = args[++i];
                    case "--uuid" -> options.uuid = args[++i];
                    case "--access-token" -> options.accessToken = args[++i];
                    case "--user-type" -> options.userType = args[++i];
                    case "--jvm-args" -> {
                        for (String part : args[++i].split("\\s+")) {
                            if (!part.isBlank()) {
                                options.jvmArgs.add(part);
                            }
                        }
                    }
                    case "--" -> {
                        i++;
                        while (i < args.length) {
                            options.gameArgs.add(args[i++]);
                        }
                    }
                    default -> throw new IOException("unknown option: " + arg
                            + "\nusage: puzzle [--target server|client] [--game-dir DIR] [--mods DIR]"
                            + " [--mc VERSION] [--version-json FILE] [--client-jar FILE]"
                            + " [--libraries-dir DIR] [--assets-dir DIR]"
                            + " [--accept-eula] [--prepare-only] [--username NAME] [--uuid UUID]"
                            + " [--access-token TOKEN] [--user-type msa|legacy]"
                            + " [--jvm-args \"-Xmx2G\"] [-- game args...]");
                }
                i++;
            }
            return options;
        }
    }
}
