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
package dev.puzzle.shim;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import dev.puzzle.api.Entrypoints;
import dev.puzzle.api.Loader;
import dev.puzzle.api.ModInfo;
import dev.puzzle.api.Puzzle;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Minimal Fabric Loader API backed by Puzzle's own mod list. */
public final class FabricLoaderShim extends net.fabricmc.loader.impl.FabricLoaderImpl {

    public static final FabricLoaderShim INSTANCE = new FabricLoaderShim();

    static {
        net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE = INSTANCE;
    }

    private final net.fabricmc.loader.api.ObjectShare objectShare = new net.fabricmc.loader.api.ObjectShare();
    private final net.fabricmc.loader.api.MappingResolver mappingResolver =
            new net.fabricmc.loader.api.MappingResolver() {
                @Override
                public String getCurrentNamespace() {
                    return "named";
                }

                @Override
                public String mapClassName(String namespace, String className) {
                    if (!"intermediary".equals(namespace) || className == null) {
                        return className;
                    }
                    boolean dotted = className.indexOf('.') >= 0;
                    String mapped = dev.puzzle.aw.FabricMappingIndex.mapClass(className.replace('.', '/'));
                    if (mapped == null) {
                        return className;
                    }
                    return dotted ? mapped.replace('/', '.') : mapped;
                }

                @Override
                public String mapMethodName(String namespace, String owner, String name, String descriptor) {
                    if (!"intermediary".equals(namespace) || owner == null || name == null || descriptor == null) {
                        return name;
                    }
                    return dev.puzzle.aw.FabricMappingIndex.mapMethod(
                            owner.replace('.', '/'), name, descriptor.replace('.', '/'));
                }

                @Override
                public String mapFieldName(String namespace, String owner, String name, String descriptor) {
                    if (!"intermediary".equals(namespace) || owner == null || name == null || descriptor == null) {
                        return name;
                    }
                    return dev.puzzle.aw.FabricMappingIndex.mapField(
                            owner.replace('.', '/'), name, descriptor.replace('.', '/'));
                }
            };

    private static volatile Path gameJar;
    private static volatile String gameVersion = "1.21.1";

    private FabricLoaderShim() {
    }

    /** Registers the vanilla jar so API consumers can read resources from it. */
    public static void setGame(Path jar, String version) {
        gameJar = jar;
        if (version != null && !version.isBlank()) {
            gameVersion = version;
        }
    }

    public net.fabricmc.loader.api.ObjectShare objectShare() {
        return objectShare;
    }

    public net.fabricmc.loader.api.MappingResolver mappingResolver() {
        return mappingResolver;
    }

    private static volatile java.util.List<ModInfo> early;

    /** Containers must resolve before the real loader is published (mixin plugin phase). */
    public static void registerModJars(java.util.List<ModInfo> mods) {
        early = java.util.List.copyOf(mods);
    }

    private Loader loader() {
        return Puzzle.getLoader();
    }

    @Override
    public boolean isModLoaded(String id) {
        return loader().isModLoaded(id);
    }

    @Override
    public Optional<ModContainer> getModContainer(String id) {
        if ("minecraft".equals(id) && gameJar != null) {
            return Optional.of(new MinecraftContainer());
        }
        if ("fabricloader".equals(id) || "fabric-loader".equals(id)) {
            return Optional.of(FABRIC_LOADER_CONTAINER);
        }
        java.util.List<ModInfo> live = Puzzle.getLoader().mods();
        if (live.isEmpty()) {
            java.util.List<ModInfo> snapshot = early;
            if (snapshot != null) {
                for (ModInfo mod : snapshot) {
                    if (mod.id().equals(id)) {
                        return Optional.of(new ShimContainer(mod));
                    }
                }
            }
        }
        Optional<ModContainer> found = live.stream()
                .filter(mod -> mod.id().equals(id))
                .findFirst()
                .map(ShimContainer::new);
        if (found.isEmpty()) {
            // NeoForge publishes <id>_runtime for Fabric-first mods (lambdynlights_runtime vs lambdynlights) and some metadata queries the parent id; resolve it instead of returning an empty Optional that…
            String normalized = id.replace('-', '_');
            java.util.List<ModInfo> pool = new java.util.ArrayList<>(live);
            if (early != null) {
                for (ModInfo snapshot : early) {
                    if (pool.stream().noneMatch(mod -> mod.id().equals(snapshot.id()))) {
                        pool.add(snapshot);
                    }
                }
            }
            found = pool.stream()
                    .filter(mod -> mod.id().startsWith(normalized + "_")
                            || mod.id().replace('-', '_').equals(normalized))
                    .findFirst()
                    .map(ShimContainer::new);
        }
        if (id.contains("yumi") || id.contains("lambdyn")) {
            System.out.println("[Puzzle] getModContainer(" + id + ") -> "
                    + (found.isPresent() ? found.get().getMetadata().getId() : "empty")
                    + " live=" + live.size() + " early=" + (early == null ? "null" : early.size()));
        }
        if (found.isEmpty() && Boolean.getBoolean("puzzle.debug.fabricloader")) {
            System.out.println("[Puzzle] getModContainer(" + id + ") miss: live=" + live.size()
                    + " early=" + (early == null ? "null" : early.size())
                    + " earlySample=" + (early == null ? "-" : early.stream().limit(6)
                            .map(ModInfo::id).toList()));
            if (Boolean.getBoolean("puzzle.debug.fabricloader.stack")) {
                new Throwable().printStackTrace(System.out);
            }
        }
        if (found.isEmpty() && !"false".equalsIgnoreCase(System.getProperty("puzzle.fabricloader.nested", "true"))) {
            found = nestedMods().stream()
                    .filter(mod -> mod.id().equals(id))
                    .findFirst()
                    .map(ShimContainer::new);
        }
        if (found.isEmpty() && !"false".equalsIgnoreCase(System.getProperty("puzzle.fabricloader.lenient", "true"))) {
            // Third-party metadata is allowed to reference sibling/virtual ids that this instance does not install (c2me/owo/yumi compatibility probes).
            return Optional.of(new SimpleModContainer(id));
        }
        return found;
    }

    @Override
    public Collection<ModContainer> getAllMods() {
        java.util.List<ModContainer> all = new java.util.ArrayList<>();
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (ModInfo mod : Puzzle.getLoader().mods()) {
            if (ids.add(mod.id())) {
                all.add(new ShimContainer(mod));
            }
        }
        if (!"false".equalsIgnoreCase(System.getProperty("puzzle.fabricloader.nested", "true"))) {
            for (ModInfo mod : nestedMods()) {
                if (ids.add(mod.id())) {
                    all.add(new ShimContainer(mod));
                }
            }
        }
        return all;
    }

    /** Jar-in-jar mods are extracted next to the game dir and are real mods for metadata queries. */
    static java.util.List<ModInfo> nestedMods() {
        if (nestedCache != null) {
            return nestedCache;
        }
        java.util.List<ModInfo> out = new java.util.ArrayList<>();
        try {
            java.util.List<java.nio.file.Path> dirs = new java.util.ArrayList<>();
            java.nio.file.Path game = Puzzle.getLoader().gameDir();
            dirs.add(game.resolve(".puzzle").resolve("jij"));
            dirs.add(game.resolve(".puzzle").resolve("fabric"));
            for (java.nio.file.Path dir : dirs) {
                if (!java.nio.file.Files.isDirectory(dir)) {
                    continue;
                }
                try (var stream = java.nio.file.Files.list(dir)) {
                    for (java.nio.file.Path jar : stream.filter(p -> p.toString().endsWith(".jar")).toList()) {
                        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
                            java.util.zip.ZipEntry entry = zip.getEntry("fabric.mod.json");
                            if (entry == null) {
                                continue;
                            }
                            String json = new String(zip.getInputStream(entry).readAllBytes(),
                                    java.nio.charset.StandardCharsets.UTF_8);
                            var root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                            String id = root.has("id") ? root.get("id").getAsString() : null;
                            if (id == null || id.isBlank()) {
                                continue;
                            }
                            String version = root.has("version") ? root.get("version").getAsString() : "0";
                            String name = root.has("name") ? root.get("name").getAsString() : id;
                            out.add(new ModInfo(id, version, name, "fabric", jar,
                                    java.util.Map.of(), java.util.Map.of()));
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        nestedCache = out;
        return out;
    }

    private static volatile java.util.List<ModInfo> nestedCache;

    private static final ModContainer FABRIC_LOADER_CONTAINER = new FabricLoaderContainer();

    private static final class FabricLoaderContainer implements ModContainer {
        @Override
        public ModMetadata getMetadata() {
            String version = System.getProperty("puzzle.fabricLoaderVersion", "0.17.3");
            return new dev.puzzle.shim.ShimMetadata("fabricloader", "Fabric Loader", version, null);
        }

        @Override
        public List<Path> getRootPaths() {
            try {
                var location = FabricLoaderShim.class.getProtectionDomain().getCodeSource().getLocation();
                return location == null ? List.of() : List.of(Path.of(location.toURI()));
            } catch (Throwable ignored) {
                return List.of();
            }
        }

        @Override
        public Optional<Path> findPath(String path) {
            return Optional.empty();
        }

        @Override
        public net.fabricmc.loader.api.metadata.ModOrigin getOrigin() {
            return new net.fabricmc.loader.api.metadata.ModOrigin() {
                @Override
                public Kind getKind() {
                    return Kind.PATH;
                }

                @Override
                public List<Path> getPaths() {
                    return getRootPaths();
                }
            };
        }
    }

    private static final class MinecraftContainer implements ModContainer {
        @Override
        public ModMetadata getMetadata() {
            return new dev.puzzle.shim.ShimMetadata("minecraft", "Minecraft", gameVersion, gameJar);
        }

        @Override
        public List<Path> getRootPaths() {
            return List.of(gameJar);
        }

        @Override
        public synchronized Optional<Path> findPath(String path) {
            Path jar = gameJar;
            if (jar == null) {
                return Optional.empty();
            }
            String entryName = path.startsWith("/") ? path.substring(1) : path;
            try {
                Path directory = Path.of(System.getProperty("puzzle.home", "."))
                        .resolve(".puzzle-cache").resolve("resources");
                java.nio.file.Files.createDirectories(directory);
                Path target = directory.resolve(entryName.replace('/', '_'));
                if (!java.nio.file.Files.isRegularFile(target) || java.nio.file.Files.size(target) == 0) {
                    try (java.util.jar.JarFile file = new java.util.jar.JarFile(jar.toFile())) {
                        var entry = file.getJarEntry(entryName);
                        if (entry == null) {
                            return Optional.empty();
                        }
                        Path temp = java.nio.file.Files.createTempFile(directory, "resource-", ".tmp");
                        try (var in = file.getInputStream(entry)) {
                            java.nio.file.Files.copy(in, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        }
                        java.nio.file.Files.move(temp, target,
                                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
                    }
                }
                return Optional.of(target);
            } catch (Throwable failure) {
                return Optional.empty();
            }
        }
    }

    private record ShimContainer(ModInfo mod) implements ModContainer {

        @Override
        public List<Path> getRootPaths() {
            return List.of(mod.path());
        }

        @Override
        public synchronized Optional<Path> findPath(String path) {
            Path jar = mod.path();
            if (jar == null) {
                return Optional.empty();
            }
            String entryName = path.startsWith("/") ? path.substring(1) : path;
            if (!java.nio.file.Files.isRegularFile(jar)) {
                Path candidate = jar.resolve(entryName);
                return java.nio.file.Files.isRegularFile(candidate) ? Optional.of(candidate) : Optional.empty();
            }
            try {
                Path directory = Path.of(System.getProperty("puzzle.home", "."))
                        .resolve(".puzzle-cache").resolve("resources").resolve(mod.id().replaceAll("[^a-z0-9_.-]", "_"));
                java.nio.file.Files.createDirectories(directory);
                Path target = directory.resolve(entryName.replace('/', '_'));
                if (!java.nio.file.Files.isRegularFile(target) || java.nio.file.Files.size(target) == 0) {
                    try (java.util.jar.JarFile file = new java.util.jar.JarFile(jar.toFile())) {
                        var entry = file.getJarEntry(entryName);
                        if (entry == null) {
                            return Optional.empty();
                        }
                        Path temp = java.nio.file.Files.createTempFile(directory, "resource-", ".tmp");
                        try (var in = file.getInputStream(entry)) {
                            java.nio.file.Files.copy(in, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        }
                        java.nio.file.Files.move(temp, target,
                                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
                    }
                }
                return Optional.of(target);
            } catch (Throwable failure) {
                return Optional.empty();
            }
        }

        @Override
        public net.fabricmc.loader.api.metadata.ModOrigin getOrigin() {
            return new net.fabricmc.loader.api.metadata.ModOrigin() {
                @Override
                public Kind getKind() {
                    return Kind.PATH;
                }

                @Override
                public List<Path> getPaths() {
                    return List.of(mod.path());
                }
            };
        }

        @Override
        public ModMetadata getMetadata() {
            return new dev.puzzle.shim.ShimMetadata(mod.id(), mod.name(), mod.version(), mod.path());
        }
    }

    @Override
    public Path getGameDir() {
        return loader().gameDir();
    }

    @Override
    public Path getConfigDir() {
        Path dir = loader().gameDir().resolve("config");
        try {
            java.nio.file.Files.createDirectories(dir);
        } catch (Exception ignored) {
        }
        return dir;
    }

    @Override
    public String getGameVersion() {
        return System.getProperty("puzzle.mcVersion", "1.21.1");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type) {
        List<EntrypointContainer<T>> containers = new ArrayList<>();
        if (Boolean.getBoolean("puzzle.debug.yumi")) {
            try {
                Class<?> impl = Class.forName("dev.yumi.mc.core.impl.YumiModsImpl", false,
                        Puzzle.getLoader().gameClassLoader());
                Object instance = impl.getField("INSTANCE").get(null);
                java.lang.reflect.Field map = impl.getDeclaredField("modsMap");
                map.setAccessible(true);
                Object value = map.get(instance);
                if (value instanceof java.util.Map<?, ?> yumi) {
                    System.out.println("[Puzzle] yumi modsMap(" + yumi.size() + "): "
                            + yumi.keySet().stream().limit(8).toList());
                }
            } catch (Throwable ignored) {
            }
        }
        for (ModInfo mod : loader().mods()) {
            for (String value : mod.entrypoints(key)) {
                try {
                    ModContainer container = new SimpleModContainer(canonicalId(mod.id()));
                    Object instance = Entrypoints.instantiate(value, loader().gameClassLoader(),
                            container, mod.entrypointAdapter(key, value));
                    if (type.isInstance(instance)) {
                        if (Boolean.getBoolean("puzzle.debug.yumi")) {
                            System.out.println("[Puzzle] yumi entrypoint " + key + " provider="
                                    + canonicalId(mod.id()) + " class=" + value);
                        }
                        containers.add(new SimpleContainer<>((T) instance, container));
                    }
                } catch (Throwable t) {
                    System.out.println("[Puzzle] entrypoint " + value + " of " + mod.id() + " failed: " + t);
                }
            }
        }
        return containers;
    }

    /** Bridges Fabric and NeoForge mod ids: connector-ported jars are known to NeoForge by the FML-sanitised id ({@code shape_shifter_curse_unofficial}) while Fabric metadata keeps the original ({@code… */
    private static String canonicalId(String id) {
        if (dev.puzzle.api.Puzzle.getLoader() == null) {
            return id;
        }
        if (!id.contains("-")) {
            return id;
        }
        String alternate = id.replace('-', '_');
        try {
            Class<?> modList = Class.forName("net.neoforged.fml.ModList", false,
                    Puzzle.getLoader().gameClassLoader());
            Object instance = modList.getMethod("get").invoke(null);
            Object mods = modList.getMethod("getMods").invoke(instance);
            if (mods instanceof Iterable<?> iterable) {
                for (Object container : iterable) {
                    Object modId = container.getClass().getMethod("getModId").invoke(container);
                    if (alternate.equals(modId)) {
                        return alternate;
                    }
                }
            }
        } catch (Throwable ignored) {
            // no NeoForge side or not initialised yet: keep the Fabric id
        }
        return id;
    }

    private record SimpleContainer<T>(T entrypoint, ModContainer provider) implements EntrypointContainer<T> {
        @Override
        public T getEntrypoint() {
            return entrypoint;
        }

        @Override
        public ModContainer getProvider() {
            return provider;
        }
    }

    private record SimpleModContainer(String id) implements ModContainer {
        @Override
        public ModMetadata getMetadata() {
            return new dev.puzzle.shim.ShimMetadata(id);
        }
    }

    @Override
    public EnvType getEnvironmentType() {
        return "client".equals(System.getProperty("puzzle.side", "server")) ? EnvType.CLIENT : EnvType.SERVER;
    }
}
