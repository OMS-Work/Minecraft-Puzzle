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
package dev.puzzle.plus;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Puzzle+ first-launch translation tables. */
public final class CrossVersionMappings {

    private static final String INTERMEDIARY_BASE = "https://maven.fabricmc.net/net/fabricmc/intermediary/";
    private static final String MANIFEST = "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS).build();

    private CrossVersionMappings() {
    }

    /** Returns a tiny v2 file mapping {@code sourceVersion} intermediary names to current Mojang names. */
    public static Path ensure(Path mappingsDir, String sourceVersion, String targetVersion) throws IOException {
        Files.createDirectories(mappingsDir);
        Path cache = mappingsDir.resolve("plus");
        Files.createDirectories(cache);
        Path target = mappingsDir.resolve("plus-" + sourceVersion + "-to-" + targetVersion + "-v2.tiny");
        Path stamp = mappingsDir.resolve("plus-" + sourceVersion + "-to-" + targetVersion + ".stamp");
        Path targetMojang = mappingsDir.resolve("client-" + targetVersion + ".txt");
        if (Files.isRegularFile(target) && Files.isRegularFile(stamp) && Files.getLastModifiedTime(target).toMillis()
                >= Files.getLastModifiedTime(targetMojang).toMillis()) {
            return target;
        }
        long start = System.currentTimeMillis();
        Path sourceMojang = mojangMappings(cache, sourceVersion);
        Path intermediary = intermediary(cache, sourceVersion);
        compose(intermediary, List.of(sourceMojang), targetMojang, target);
        Files.writeString(stamp, sourceVersion + "->" + targetVersion, StandardCharsets.UTF_8);
        System.out.println("[Puzzle+] composed cross-version mappings " + sourceVersion + " -> " + targetVersion
                + " in " + (System.currentTimeMillis() - start) + " ms");
        return target;
    }

    // --- downloads ---------------------------------------------------------------

    private static Path mojangMappings(Path cache, String version) throws IOException {
        Path out = cache.resolve("client-" + version + ".txt");
        if (Files.isRegularFile(out) && Files.size(out) > 1 << 20) {
            return out;
        }
        JsonObject manifest = JsonParser.parseString(get(MANIFEST)).getAsJsonObject();
        String jsonUrl = null;
        for (JsonElement element : manifest.getAsJsonArray("versions")) {
            JsonObject entry = element.getAsJsonObject();
            if (version.equals(entry.get("id").getAsString())) {
                jsonUrl = entry.get("url").getAsString();
                break;
            }
        }
        if (jsonUrl == null) {
            throw new IOException("unknown Minecraft version " + version);
        }
        JsonObject versionJson = JsonParser.parseString(get(jsonUrl)).getAsJsonObject();
        String client = versionJson.getAsJsonObject("downloads").getAsJsonObject("client_mappings")
                .get("url").getAsString();
        download(client, out);
        maybeServerMappings(versionJson, cache, version);
        return out;
    }

    private static void maybeServerMappings(JsonObject versionJson, Path cache, String version) {
        try {
            String server = versionJson.getAsJsonObject("downloads").getAsJsonObject("server_mappings")
                    .get("url").getAsString();
            Path out = cache.resolve("server-" + version + ".txt");
            if (!Files.isRegularFile(out) || Files.size(out) < 1 << 20) {
                download(server, out);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Path intermediary(Path cache, String version) throws IOException {
        Path jar = cache.resolve("intermediary-" + version + "-v2.jar");
        Path tiny = cache.resolve("intermediary-" + version + "-v2.tiny");
        if (Files.isRegularFile(tiny) && Files.size(tiny) > 4096) {
            return tiny;
        }
        download(INTERMEDIARY_BASE + version + "/intermediary-" + version + "-v2.jar", jar);
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry("mappings/mappings.tiny");
            if (entry == null) {
                throw new IOException("intermediary jar has no mappings/mappings.tiny");
            }
            try (InputStream in = zip.getInputStream(entry)) {
                Files.copy(in, tiny, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        return tiny;
    }

    private static String get(String url) throws IOException {
        try {
            HttpResponse<String> response = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", "Puzzle+/1.0").build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode() + " for " + url);
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    private static void download(String url, Path target) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            HttpResponse<Path> response = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", "Puzzle+/1.0").build(), HttpResponse.BodyHandlers.ofFile(tmp));
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode() + " for " + url);
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    // --- composition -------------------------------------------------------------

    private record Clazz(String official, String intermediary, List<Member> members) {
    }

    private record Member(char kind, String officialDesc, String officialName, String intermediaryName) {
    }

    private record Proguard(Map<String, String> obfToNamed, Map<String, String> members) {
    }


    /** Builds a table from source-version intermediary member names to target {@code {name, desc}} pairs. */
    static Map<String, String[]> selectors(Path tiny) {
        Map<String, String[]> out = new HashMap<>();
        if (!Files.isRegularFile(tiny)) {
            return out;
        }
        Map<String, String> classes = new HashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(tiny, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("c\t")) {
                    String[] parts = line.split("\t");
                    if (parts.length >= 3) {
                        classes.put(parts[1], parts[2]);
                    }
                }
            }
        } catch (IOException failure) {
            return out;
        }
        try (BufferedReader reader = Files.newBufferedReader(tiny, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("\t") || line.length() < 2) {
                    continue;
                }
                char kind = line.charAt(1);
                if (kind != 'm' && kind != 'f') {
                    continue;
                }
                String[] parts = line.substring(1).split("\t");
                if (parts.length < 4) {
                    continue;
                }
                String desc = rename(parts[1], classes);
                out.put(parts[2], new String[]{parts[3], desc});
            }
        } catch (IOException failure) {
            return out;
        }
        return out;
    }

    private static String rename(String desc, Map<String, String> classes) {
        StringBuilder out = new StringBuilder(desc.length() + 8);
        int i = 0;
        while (i < desc.length()) {
            char c = desc.charAt(i);
            if (c == 'L') {
                int end = desc.indexOf(';', i);
                if (end < 0) {
                    out.append(desc.substring(i));
                    break;
                }
                String internal = desc.substring(i + 1, end);
                out.append('L').append(classes.getOrDefault(internal, internal)).append(';');
                i = end + 1;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    /** Classes removed from the target release that Puzzle+ supplies itself. */
    private static final Set<String> SHIMMED = Set.of(
            "net/minecraft/advancements/critereon/AbstractCriterionTriggerInstance");

    private static void compose(Path intermediaryTiny, List<Path> sourceProguardFiles, Path targetProguard,
                                Path out) throws IOException {
        Proguard source = parseProguard(sourceProguardFiles);
        Proguard target = parseProguard(List.of(targetProguard));

        Set<String> targetClasses = new HashSet<>(target.obfToNamed.values());
        Set<String> targetMembers = new HashSet<>();
        Map<String, Set<String>> targetByName = new HashMap<>();
        for (Map.Entry<String, String> entry : target.members.entrySet()) {
            String[] key = entry.getKey().split("\\|", 4);
            if (key.length < 4) {
                continue;
            }
            String owner = target.obfToNamed.get(key[0]);
            if (owner == null) {
                continue;
            }
            String mapped = owner + '|' + key[1] + '|' + entry.getValue() + '|' + key[3];
            targetMembers.add(mapped);
            targetByName.computeIfAbsent(owner + '|' + key[1] + '|' + entry.getValue(), k -> new HashSet<>())
                    .add(key[3]);
        }

        Map<String, Set<String>> sourceByName = new HashMap<>();
        for (Map.Entry<String, String> entry : source.members.entrySet()) {
            String[] key = entry.getKey().split("\\|", 4);
            if (key.length < 4) {
                continue;
            }
            sourceByName.computeIfAbsent(key[0] + '|' + key[1] + '|' + key[2], k -> new HashSet<>())
                    .add(entry.getValue());
        }

        Map<String, String> classMap = new HashMap<>();
        List<String> missingClasses = new ArrayList<>();
        List<Clazz> classes = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(intermediaryTiny, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !header.startsWith("tiny\t2")) {
                throw new IOException("not a tiny v2 file: " + intermediaryTiny);
            }
            String line;
            Clazz current = null;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (line.startsWith("\t")) {
                    String[] parts = line.substring(1).split("\t");
                    if (current != null && parts.length >= 4 && (parts[0].equals("m") || parts[0].equals("f"))) {
                        current.members().add(new Member(parts[0].charAt(0), parts[1], parts[2], parts[3]));
                    }
                    continue;
                }
                String[] parts = line.split("\t");
                if (parts.length >= 3 && parts[0].equals("c")) {
                    current = new Clazz(parts[1], parts[2], new ArrayList<>());
                    classes.add(current);
                }
            }
        }

        Map<String, List<String>> targetBySimpleName = new HashMap<>();
        for (String targetName : targetClasses) {
            int slash = targetName.lastIndexOf('/');
            targetBySimpleName.computeIfAbsent(slash < 0 ? targetName : targetName.substring(slash + 1),
                    k -> new ArrayList<>()).add(targetName);
        }
        for (Clazz clazz : classes) {
            if (!source.obfToNamed.containsKey(clazz.official())) {
                continue;
            }
            String named = source.obfToNamed.get(clazz.official());
            String resolved = null;
            if (targetClasses.contains(named) || SHIMMED.contains(named)) {
                resolved = named;
            } else {
                // Classes are sometimes moved between packages across versions (ClientboundCustomPayloadPacket moved from protocol.game to protocol.common in 1.20.2).
                int slash = named.lastIndexOf('/');
                List<String> candidates = targetBySimpleName.get(slash < 0 ? named : named.substring(slash + 1));
                if (candidates != null && candidates.size() == 1) {
                    resolved = candidates.get(0);
                }
            }
            if (resolved != null) {
                classMap.put(named, resolved);
            } else if (!named.startsWith("net.fabricmc.") && !named.startsWith("net.minecraftforge.")) {
                missingClasses.add(clazz.intermediary() + " " + named);
            }
        }

        Files.createDirectories(out.getParent());
        Path tmp = out.resolveSibling(out.getFileName() + ".tmp");
        int emitted = 0;
        int skipped = 0;
        Path report = out.resolveSibling(out.getFileName().toString().replace("-v2.tiny", "-missing.txt"));
        Files.writeString(report, String.join("\n", missingClasses) + "\n", StandardCharsets.UTF_8);
        try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            Map<String, String> officialToIntermediary = new HashMap<>();
            for (Clazz c : classes) {
                officialToIntermediary.put(c.official(), c.intermediary());
            }
            writer.write("tiny\t2\t0\tintermediary\tnamed\n");
            for (Clazz clazz : classes) {
                String named = source.obfToNamed.get(clazz.official());
                if (named == null || !classMap.containsKey(named)) {
                    continue;
                }
                writer.write("c\t" + clazz.intermediary() + "\t" + classMap.get(named) + "\n");
                for (Member member : clazz.members()) {
                    String namedDesc = rewriteDescriptor(member.officialDesc(), source.obfToNamed);
                    String sourceName = source.members.get(ownerKey(clazz.official(), member.kind(),
                            member.officialName(), namedDesc));
                    if (sourceName == null) {
                        Set<String> byName = sourceByName.get(clazz.official() + '|' + member.kind() + '|'
                                + member.officialName());
                        if (byName == null || byName.size() != 1) {
                            skipped++;
                            continue;
                        }
                        sourceName = byName.iterator().next();
                    }
                    String desc = rewriteDescriptor(member.officialDesc(), source.obfToNamed);
                    String targetDesc = rewriteDescriptor(desc, classMap);
                    String ownerTarget = classMap.get(named);
                    String key = ownerTarget + '|' + member.kind() + '|' + sourceName + '|' + targetDesc;
                    if (!targetMembers.contains(key)) {
                        Set<String> byName = targetByName.get(ownerTarget + '|' + member.kind() + '|' + sourceName);
                        if (byName == null || byName.size() != 1) {
                            skipped++;
                            continue;
                        }
                        targetDesc = byName.iterator().next();
                    }
                    String intermediaryDesc = rewriteDescriptor(member.officialDesc(), officialToIntermediary);
                    writer.write('\t' + String.valueOf(member.kind()) + '\t' + intermediaryDesc + '\t'
                            + member.intermediaryName() + '\t' + sourceName + "\n");
                    if (member.kind() == 'f' && member.intermediaryName().startsWith("comp_")) {
                        writer.write("\tm\t()" + intermediaryDesc + '\t' + member.intermediaryName()
                                + '\t' + sourceName + "\n");
                    }
                    emitted++;
                }
            }
        }
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("[Puzzle+] cross-version table " + out.getFileName() + ": " + emitted
                + " member(s), " + skipped + " unmapped");
    }

    private static Map<String, String> inverse(Map<String, String> map) {
        Map<String, String> out = new HashMap<>(map.size());
        for (Map.Entry<String, String> entry : map.entrySet()) {
            out.put(entry.getValue(), entry.getKey());
        }
        return out;
    }

    private static String ownerKey(String owner, char kind, String name, String desc) {
        return owner + '|' + kind + '|' + name + '|' + desc;
    }

    private static Proguard parseProguard(List<Path> files) throws IOException {
        Map<String, String> classes = new HashMap<>(1 << 14);
        Map<String, String> members = new HashMap<>(1 << 17);
        for (Path file : files) {
            if (!Files.isRegularFile(file)) {
                continue;
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                BufferedReader buffered = new BufferedReader(reader);
                String line;
                String owner = null;
                while ((line = buffered.readLine()) != null) {
                    int comment = line.indexOf(" #");
                    if (comment > 0) {
                        line = line.substring(0, comment);
                    }
                    if (line.isBlank() || line.trim().startsWith("#")) {
                        continue;
                    }
                    if (!Character.isWhitespace(line.charAt(0)) && line.endsWith(":")) {
                        int arrow = line.lastIndexOf(" -> ");
                        if (arrow < 0) {
                            continue;
                        }
                        String named = line.substring(0, arrow).trim().replace('.', '/');
                        String obf = line.substring(arrow + 4, line.length() - 1).trim().replace('.', '/');
                        classes.put(obf, named);
                        owner = obf;
                    } else if (owner != null && Character.isWhitespace(line.charAt(0))) {
                        parseMember(line.trim(), owner, members);
                    }
                }
            }
        }
        return new Proguard(classes, members);
    }

    private static void parseMember(String line, String owner, Map<String, String> out) {
        int arrow = line.lastIndexOf(" -> ");
        if (arrow < 0) {
            return;
        }
        String name = line.substring(arrow + 4).trim();
        String left = line.substring(0, arrow).trim().replaceFirst("^\\d+:\\d+:", "");
        while (true) {
            String stripped = left.replaceFirst(
                    "^(?:public|protected|private|static|final|abstract|native|synchronized|transient|volatile|"
                            + "default|bridge|synthetic|varargs)\\s+", "");
            if (stripped.equals(left)) {
                break;
            }
            left = stripped;
        }
        int paren = left.indexOf('(');
        if (paren >= 0) {
            if (name.equals("<init>") || name.equals("<clinit>")) {
                return;
            }
            int space = left.lastIndexOf(' ', paren);
            if (space < 0) {
                return;
            }
            String method = left.substring(space + 1, paren);
            String ret = left.substring(0, space).trim();
            String args = left.substring(paren + 1, left.lastIndexOf(')'));
            out.put(owner + "|m|" + name + "|(" + descriptorList(args) + ")" + type(ret), method);
        } else {
            int space = left.lastIndexOf(' ');
            if (space < 0) {
                return;
            }
            String type = left.substring(0, space).trim();
            String field = left.substring(space + 1);
            out.put(owner + "|f|" + name + "|" + type(type), field);
        }
    }

    private static String descriptorList(String args) {
        if (args.isBlank()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String arg : args.split(",")) {
            out.append(type(arg));
        }
        return out.toString();
    }

    private static String type(String name) {
        String trimmed = name.trim();
        int arrays = 0;
        while (trimmed.endsWith("[]")) {
            arrays++;
            trimmed = trimmed.substring(0, trimmed.length() - 2);
        }
        String base = switch (trimmed) {
            case "void" -> "V";
            case "boolean" -> "Z";
            case "byte" -> "B";
            case "char" -> "C";
            case "short" -> "S";
            case "int" -> "I";
            case "long" -> "J";
            case "float" -> "F";
            case "double" -> "D";
            default -> "L" + trimmed.replace('.', '/') + ";";
        };
        return "[".repeat(arrays) + base;
    }

    private static String rewriteDescriptor(String desc, Map<String, String> classMap) {
        StringBuilder out = new StringBuilder(desc.length() + 16);
        int i = 0;
        while (i < desc.length()) {
            char c = desc.charAt(i);
            if (c != 'L') {
                out.append(c);
                i++;
                continue;
            }
            int end = desc.indexOf(';', i);
            if (end < 0) {
                out.append(desc.substring(i));
                break;
            }
            String inner = desc.substring(i + 1, end);
            String mapped = classMap.get(inner);
            out.append('L').append(mapped == null ? inner : mapped).append(';');
            i = end + 1;
        }
        return out.toString();
    }
}
