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
package dev.puzzle.kernel.mapping;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Intermediary -> Mojmap lookup built from a composed tiny file.
 *
 * <p>Ported from the Fabric adapter's {@code Lookup}; kept here so the mapping engine has no
 * platform dependency. Multiple fallback indexes are retained to match the original resolver
 * behaviour exactly:</p>
 * <ul>
 *     <li>owner + member name (methods / fields);</li>
 *     <li>owner + descriptor;</li>
 *     <li>owner-less name index, with ambiguous names removed;</li>
 *     <li>reverse class index for descriptors pointing at named classes.</li>
 * </ul>
 *
 * Instances are read-only after construction and safe to share across threads.
 */
public final class MappingLookup {

    private final MappingSet set;
    final Map<String, String> classes;
    final Map<String, String> methods;
    final Map<String, String> methodDescByName;
    final Map<String, String> fields;
    /** Owner-less fallback: inherited members are referenced by the subclass in refmaps. */
    final Map<String, String> methodByName;
    final Set<String> ambiguousMethods;
    final Map<String, String> fieldByName;
    final Set<String> ambiguousFields;
    /** Descriptor-keyed fallback: owner + '|' + descriptor -> mapped member name. */
    final Map<String, String> methodByOwnerDesc;
    final Map<String, String> fieldByOwnerDesc;
    final Map<String, String> classesByName;

    private MappingLookup(MappingSet set, Map<String, String> classes, Map<String, String> methods,
                          Map<String, String> methodDescByName, Map<String, String> fields,
                          Map<String, String> methodByName, Set<String> ambiguousMethods,
                          Map<String, String> fieldByName, Set<String> ambiguousFields,
                          Map<String, String> methodByOwnerDesc, Map<String, String> fieldByOwnerDesc,
                          Map<String, String> classesByName) {
        this.set = set;
        this.classes = classes;
        this.methods = methods;
        this.methodDescByName = methodDescByName;
        this.fields = fields;
        this.methodByName = methodByName;
        this.ambiguousMethods = ambiguousMethods;
        this.fieldByName = fieldByName;
        this.ambiguousFields = ambiguousFields;
        this.methodByOwnerDesc = methodByOwnerDesc;
        this.fieldByOwnerDesc = fieldByOwnerDesc;
        this.classesByName = classesByName;
    }

    /** The underlying namespace-aligned mapping tree. */
    public MappingSet mappingSet() {
        return set;
    }

    /** Loads a composed tiny file ({@code intermediary -> named}). */
    public static MappingLookup load(Path tiny) throws IOException {
        MappingSet set = MappingSet.load(tiny, "intermediary", "named");
        Map<String, String> classes = new HashMap<>(1 << 13);
        Map<String, String> methods = new HashMap<>(1 << 15);
        Map<String, String> methodDescByName = new HashMap<>(1 << 15);
        Map<String, String> fields = new HashMap<>(1 << 14);
        Map<String, String> methodByName = new HashMap<>(1 << 15);
        Set<String> ambiguousMethods = new HashSet<>();
        Map<String, String> fieldByName = new HashMap<>(1 << 14);
        Set<String> ambiguousFields = new HashSet<>();
        Map<String, String> methodByOwnerDesc = new HashMap<>(1 << 15);
        Map<String, String> fieldByOwnerDesc = new HashMap<>(1 << 14);

        for (MappingSet.MemberMapping member : set.members().values()) {
            String owner = member.owner();
            if (member.kind() == 'm') {
                methods.putIfAbsent(owner + '|' + member.sourceName(), member.targetName());
                methodDescByName.putIfAbsent(owner + '|' + member.sourceName(), member.sourceDesc());
                methodByOwnerDesc.putIfAbsent(owner + '|' + member.sourceDesc(), member.targetName());
                index(methodByName, ambiguousMethods, member.sourceName(), member.targetName());
            } else {
                fields.putIfAbsent(owner + '|' + member.sourceName(), member.targetName());
                fieldByOwnerDesc.putIfAbsent(owner + '|' + member.sourceDesc(), member.targetName());
                index(fieldByName, ambiguousFields, member.sourceName(), member.targetName());
            }
        }
        classes.putAll(set.classes());
        Map<String, String> classesByName = new HashMap<>(1 << 13);
        for (Map.Entry<String, String> entry : classes.entrySet()) {
            classesByName.putIfAbsent(entry.getValue(), entry.getKey());
        }
        return new MappingLookup(set, classes, methods, methodDescByName, fields, methodByName,
                ambiguousMethods, fieldByName, ambiguousFields, methodByOwnerDesc, fieldByOwnerDesc,
                classesByName);
    }

    public String intermediaryOwner(String owner) {
        return classesByName.getOrDefault(owner, owner);
    }

    public String fieldByDescriptor(String owner, String descriptor) {
        return fieldByOwnerDesc.get(owner + '|' + descriptor);
    }

    public String toIntermediaryDescriptor(String descriptor) {
        StringBuilder out = new StringBuilder(descriptor.length());
        int i = 0;
        while (i < descriptor.length()) {
            char c = descriptor.charAt(i);
            if (c == 'L') {
                int end = descriptor.indexOf(';', i);
                if (end < 0) {
                    return descriptor;
                }
                String named = descriptor.substring(i + 1, end);
                out.append('L').append(classesByName.getOrDefault(named, named)).append(';');
                i = end + 1;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    public String methodByDescriptor(String owner, String descriptor) {
        return methodByOwnerDesc.get(owner + '|' + descriptor);
    }

    private static void index(Map<String, String> map, Set<String> ambiguous, String name,
                              String mapped) {
        String previous = map.putIfAbsent(name, mapped);
        if (previous != null && !previous.equals(mapped)) {
            ambiguous.add(name);
            map.remove(name);
        }
    }

    public String mapLeftoverMethod(String name) {
        if (name.startsWith("method_") || name.startsWith("comp_")) {
            return methodByName.getOrDefault(name, name);
        }
        return name;
    }

    public String mapLeftoverField(String name) {
        if (name.startsWith("field_") || name.startsWith("comp_")) {
            return fieldByName.getOrDefault(name, name);
        }
        return name;
    }

    public String mapClass(String internal) {
        String direct = classes.get(internal);
        if (direct != null) {
            return direct;
        }
        int dollar = internal.indexOf('$');
        if (dollar > 0) {
            String outer = classes.get(internal.substring(0, dollar));
            if (outer != null) {
                return outer + internal.substring(dollar);
            }
        }
        return internal;
    }

    public String mapMethod(String name) {
        return methodByName.getOrDefault(name, name);
    }

    public String mapField(String name) {
        return fieldByName.getOrDefault(name, name);
    }

    public String mapName(String owner, String name) {
        String mapped = methods.get(owner + '|' + name);
        if (mapped == null) {
            mapped = fields.get(owner + '|' + name);
        }
        if (mapped == null) {
            mapped = ambiguousMethods.contains(name) ? null : methodByName.get(name);
        }
        if (mapped == null) {
            mapped = ambiguousFields.contains(name) ? null : fieldByName.get(name);
        }
        return mapped != null ? mapped : name;
    }

    public String mapDescriptor(String desc) {
        StringBuilder sb = new StringBuilder(desc.length() + 8);
        int i = 0;
        while (i < desc.length()) {
            char c = desc.charAt(i);
            if (c == 'L') {
                int end = desc.indexOf(';', i);
                if (end < 0) {
                    sb.append(desc, i, desc.length());
                    break;
                }
                sb.append('L').append(mapClass(desc.substring(i + 1, end))).append(';');
                i = end + 1;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    /** Maps one mixin reference, keeping its shape; {@code owner} is the mixin target if known. */
    public String mapRef(String ref, String owner) {
        if (ref == null || ref.isEmpty()) {
            return ref;
        }
        if (ref.startsWith("method_") || ref.startsWith("field_")) {
            boolean wildcard = ref.endsWith("*");
            String base = wildcard ? ref.substring(0, ref.length() - 1) : ref;
            String ownerKey = intermediaryOwner(owner);
            String mapped = mapName(ownerKey, base);
            if (mapped != null && !mapped.equals(base)) {
                if (wildcard) {
                    return mapped + "*";
                }
                String desc = methodDescByName.get(ownerKey + '|' + base);
                return desc != null ? mapped + mapDescriptor(desc) : mapped;
            }
        }
        if (ref.indexOf('.') > 0 && ref.indexOf(';') < 0 && ref.indexOf('(') < 0) {
            return mapClass(ref.replace('.', '/')).replace('/', '.');
        }
        // Slashed internal class name (e.g. @Mixin targets = "net/minecraft/class_4019$class_4024").
        if (ref.indexOf('/') > 0 && ref.indexOf(';') < 0 && ref.indexOf('(') < 0) {
            return mapClass(ref);
        }
        String ownerPart = owner;
        String rest = ref;
        boolean explicitOwner = false;
        if (ref.startsWith("L") && ref.indexOf(';') > 0) {
            int semi = ref.indexOf(';');
            ownerPart = ref.substring(1, semi);
            rest = ref.substring(semi + 1);
            explicitOwner = true;
        }
        if (rest.isEmpty()) {
            return "L" + mapClass(ownerPart) + ";";
        }
        int paren = rest.indexOf('(');
        if (paren > 0) {
            String name = rest.substring(0, paren);
            String desc = rest.substring(paren);
            String mappedName = ownerPart != null ? mapName(ownerPart, name) : name;
            String prefix = explicitOwner ? "L" + mapClass(ownerPart) + ";" : "";
            return prefix + mappedName + mapDescriptor(desc);
        }
        int colon = rest.indexOf(':');
        if (colon > 0) {
            String name = rest.substring(0, colon);
            String desc = rest.substring(colon + 1);
            String mappedName = ownerPart != null ? mapName(ownerPart, name) : name;
            String prefix = explicitOwner ? "L" + mapClass(ownerPart) + ";" : "";
            return prefix + mappedName + ':' + mapDescriptor(desc);
        }
        return ownerPart != null ? mapName(ownerPart, rest) : rest;
    }
}
