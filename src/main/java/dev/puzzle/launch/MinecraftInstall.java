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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Resolves a vanilla Minecraft installation from a launcher's metadata directory, downloading gaps. */
public record MinecraftInstall(Path versionJson,
                               Path clientJar,
                               Path mappings,
                               List<Path> libraries,
                               List<Path> natives,
                               String assetsIndex,
                               Path assetsDir,
                               String clientMainClass,
                               List<String> clientArgs) {

    private static final String LIBRARY_BASE = "https://libraries.minecraft.net/";

    /** Account values substituted into the version's client arguments. */
    public record Account(String username, String uuid, String accessToken, String userType) {
        public static final Account OFFLINE = new Account("Puzzle",
                "00000000000000000000000000000000", "0", "legacy");
    }

    public static MinecraftInstall resolve(Path meta, Path cache, String version) throws IOException {
        return resolve(meta.resolve("versions").resolve(version).resolve(version + ".json"),
                meta.resolve("versions").resolve(version).resolve(version + ".jar"),
                meta.resolve("libraries"), meta.resolve("assets"), cache, version, Account.OFFLINE);
    }

    public static MinecraftInstall resolve(Path versionJson, Path clientJar, Path librariesRoot,
                                           Path assetsRoot, Path cache, String version,
                                           Account account) throws IOException {
        return resolve(versionJson, clientJar, librariesRoot, assetsRoot, cache, version, account, true);
    }

    /** Resolves from an explicit launcher layout (version json/jar, libraries root, assets root). */
    public static MinecraftInstall resolve(Path versionJson, Path clientJar, Path librariesRoot,
                                           Path assetsRoot, Path cache, String version,
                                           Account account, boolean ignored)
            throws IOException {
        if (!Files.isRegularFile(versionJson)) {
            throw new IOException("version json not found: " + versionJson);
        }
        if (!Files.isRegularFile(clientJar)) {
            throw new IOException("client jar not found: " + clientJar);
        }

        JsonObject root = JsonParser.parseString(Files.readString(versionJson)).getAsJsonObject();
        JsonObject downloads = root.getAsJsonObject("downloads");
        Path mappings = ensureMappings(downloads, cache, version);

        List<Path> libraries = new ArrayList<>();
        List<Path> natives = new ArrayList<>();
        Path libraryCache = cache.resolve("libraries");
        Path nativeCache = cache.resolve("natives");
        Files.createDirectories(nativeCache);

        JsonArray libraryArray = root.getAsJsonArray("libraries");
        for (JsonElement element : libraryArray) {
            JsonObject library = element.getAsJsonObject();
            if (!allowedOnThisOs(library)) {
                continue;
            }
            JsonObject artifact = library.has("downloads") && library.getAsJsonObject("downloads").has("artifact")
                    ? library.getAsJsonObject("downloads").getAsJsonObject("artifact") : null;
            if (artifact != null && artifact.has("path")) {
                String relative = artifact.get("path").getAsString();
                Path local = librariesRoot.resolve(relative);
                if (!Files.isRegularFile(local)) {
                    local = libraryCache.resolve(relative);
                }
                if (!Files.isRegularFile(local)) {
                    download(LIBRARY_BASE + relative, local);
                }
                // Modern versions ship natives as separate artifacts (lwjgl-...-natives-macos.jar).
                if (relative.contains("natives-" + nativeOsToken())) {
                    Path extracted = nativeCache.resolve(local.getFileName().toString().replace(".jar", ""));
                    if (!Files.isDirectory(extracted)) {
                        unzip(local, extracted);
                    }
                    natives.add(extracted);
                } else {
                    libraries.add(local);
                }
            }
            if (library.has("natives")) {
                JsonObject classifiers = library.getAsJsonObject("downloads").getAsJsonObject("classifiers");
                String key = nativeClassifier(library.getAsJsonObject("natives"));
                if (key != null && classifiers.has(key)) {
                    JsonObject nativeArtifact = classifiers.getAsJsonObject(key).getAsJsonObject("artifact");
                    String relative = nativeArtifact.get("path").getAsString();
                    Path local = libraryCache.resolve(relative);
                    if (!Files.isRegularFile(local)) {
                        download(LIBRARY_BASE + relative, local);
                    }
                    String name = Path.of(relative).getFileName().toString();
                    Path extracted = nativeCache.resolve(name.replace(".jar", ""));
                    if (!Files.isDirectory(extracted)) {
                        unzip(local, extracted);
                    }
                    natives.add(extracted);
                }
            }
        }

        JsonObject assetIndex = root.getAsJsonObject("assetIndex");
        String assetsId = assetIndex == null ? version : assetIndex.get("id").getAsString();
        return new MinecraftInstall(versionJson, clientJar, mappings, libraries, natives,
                assetsId, assetsRoot, root.get("mainClass").getAsString(),
                clientArguments(root, version, account));
    }

    private static Path ensureMappings(JsonObject downloads, Path cache, String version) throws IOException {
        // Shared cache: several game directories (tests, server/client) reuse one mapping file.
        Path shared = Path.of(System.getProperty("puzzle.home", "."))
                .resolve(".puzzle-cache").resolve("mappings").resolve("client-" + version + ".txt");
        Path target = cache.resolve("mappings").resolve("client-" + version + ".txt");
        try {
            Path serverShared = shared.resolveSibling("server-" + version + ".txt");
            resolveMapping(downloads, "server_mappings", "server-" + version + ".txt", cache, serverShared);
        } catch (Throwable ignored) {
            // optional
        }
        if (Files.isRegularFile(shared) && Files.size(shared) > 1024) {
            // Adapters look the mappings up inside the game directory, so keep a local copy too.
            if (!Files.isRegularFile(target)) {
                Files.createDirectories(target.getParent());
                Files.copy(shared, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        }
        if (Files.isRegularFile(target) && Files.size(target) > 1024) {
            Files.createDirectories(shared.getParent());
            Files.copy(target, shared, StandardCopyOption.REPLACE_EXISTING);
            return shared;
        }
        Path client = resolveMapping(downloads, "client_mappings", "client-" + version + ".txt", cache, shared);
        try {
            Path serverShared = shared.resolveSibling("server-" + version + ".txt");
            resolveMapping(downloads, "server_mappings", "server-" + version + ".txt", cache, serverShared);
        } catch (Throwable ignored) {
            // server mappings are optional; client-only installs may lack them
        }
        return client;
    }

    private static Path resolveMapping(JsonObject downloads, String key, String fileName, Path cache, Path shared)
            throws IOException {
        Path target = cache.resolve("mappings").resolve(fileName);
        if (Files.isRegularFile(shared) && Files.size(shared) > 1024) {
            if (!Files.isRegularFile(target)) {
                Files.createDirectories(target.getParent());
                Files.copy(shared, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        }
        JsonObject mappingDownload = downloads.getAsJsonObject(key);
        if (mappingDownload == null) {
            return null;
        }
        String url = mappingDownload.get("url").getAsString();
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                Files.createDirectories(shared.getParent());
                download(url, shared);
                return shared;
            } catch (IOException e) {
                System.out.println("[Puzzle] mapping download attempt " + attempt + " failed: " + e);
                try {
                    Thread.sleep(1500L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("interrupted while downloading mappings", interrupted);
                }
            }
        }
        throw new IOException("could not download Mojang mappings after 3 attempts");
    }

    private static boolean allowedOnThisOs(JsonObject library) {
        if (!library.has("rules")) {
            return true;
        }
        boolean allowed = false;
        for (JsonElement element : library.getAsJsonArray("rules")) {
            JsonObject rule = element.getAsJsonObject();
            boolean matches = !rule.has("os") || osMatches(rule.getAsJsonObject("os"));
            String action = rule.get("action").getAsString();
            if (matches && "allow".equals(action)) {
                allowed = true;
            } else if (matches && "disallow".equals(action)) {
                return false;
            }
        }
        return allowed;
    }

    private static boolean requiresLauncherFeature(JsonObject element) {
        if (!element.has("rules")) {
            return false;
        }
        for (JsonElement rule : element.getAsJsonArray("rules")) {
            if (rule.isJsonObject() && rule.getAsJsonObject().has("features")) {
                return true;
            }
        }
        return false;
    }

    private static boolean osMatches(JsonObject os) {
        String name = os.has("name") ? os.get("name").getAsString() : null;
        String current = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        if (name == null) {
            return true;
        }
        return switch (name) {
            case "osx" -> current.contains("mac");
            case "windows" -> current.contains("win");
            case "linux" -> current.contains("linux");
            default -> false;
        };
    }

    private static String nativeOsToken() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        String base = os.contains("mac") ? "macos" : os.contains("win") ? "windows" : "linux";
        boolean arm = arch.contains("aarch64") || arch.contains("arm64");
        return arm ? base + "-arm64" : base;
    }

    private static String nativeClassifier(JsonObject natives) {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        String key = os.contains("mac") ? "natives-macos" : os.contains("win") ? "natives-windows" : "natives-linux";
        if (arch.contains("aarch64") || arch.contains("arm64")) {
            String armKey = key + "-arm64";
            if (natives.has(armKey)) {
                return armKey;
            }
        }
        return natives.has(key) ? key : null;
    }

    private static List<String> clientArguments(JsonObject root, String version, Account account) {
        List<String> args = new ArrayList<>();
        if (!root.has("arguments")) {
            return args;
        }
        for (JsonElement element : root.getAsJsonObject("arguments").getAsJsonArray("game")) {
            if (element.isJsonPrimitive()) {
                // Keep placeholders: Launch substitutes assets/game dir/index after resolution.
                args.add(substitute(element.getAsString(), version, account));
            } else if (element.isJsonObject()) {
                JsonObject object = element.getAsJsonObject();
                if (requiresLauncherFeature(object)) {
                    // e.g. quick-play arguments are gated on launcher features we cannot claim.
                    continue;
                }
                if (allowedOnThisOs(object) && object.has("value")) {
                    JsonElement value = object.get("value");
                    if (value.isJsonArray()) {
                        for (JsonElement part : value.getAsJsonArray()) {
                            args.add(substitute(part.getAsString(), version, account));
                        }
                    } else {
                        args.add(substitute(value.getAsString(), version, account));
                    }
                }
            }
        }
        return args;
    }

    private static String substitute(String value, String version, Account account) {
        return value.replace("${version_name}", version)
                .replace("${version_type}", "Puzzle 0.1.0 开发中（未完成）")
                .replace("${user_type}", account.userType())
                .replace("${auth_player_name}", account.username())
                .replace("${auth_uuid}", account.uuid())
                .replace("${auth_access_token}", account.accessToken())
                .replace("${auth_session}", account.accessToken())
                .replace("${game_assets}", "")
                .replace("${resolution_width}", "854")
                .replace("${resolution_height}", "480");
    }

    public static void download(String url, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(5)).GET().build();
        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode() + " for " + url);
            }
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            try (InputStream in = response.body()) {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[Puzzle] downloaded " + target.getFileName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    private static void unzip(Path zip, Path directory) throws IOException {
        Files.createDirectories(directory);
        try (java.util.zip.ZipFile file = new java.util.zip.ZipFile(zip.toFile())) {
            var entries = file.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                Path out = directory.resolve(entry.getName()).normalize();
                if (!out.startsWith(directory)) {
                    continue;
                }
                Files.createDirectories(out.getParent());
                try (InputStream in = file.getInputStream(entry)) {
                    Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    public String nativePath() {
        StringBuilder sb = new StringBuilder();
        for (Path path : natives) {
            if (sb.length() > 0) {
                sb.append(java.io.File.pathSeparatorChar);
            }
            sb.append(path);
        }
        return sb.toString();
    }

    public static String readText(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
