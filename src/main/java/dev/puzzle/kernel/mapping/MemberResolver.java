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
package dev.puzzle.kernel.mapping;

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Inheritance-aware member resolution combined with the namespace lookup.
 *
 * <p>Resolution order matches the original Fabric adapter: first locate the declaration along the
 * superclass/interface chain (bridge/synthetic filtered), then map the member name through the
 * lookup, falling back to the owner-less name index. The resolver itself holds no mutable state;
 * it is safe to use concurrently as long as the backing {@link HierarchyIndex} is not modified
 * during the call.</p>
 */
public final class MemberResolver {

    /** One resolved member: the declaring owner, the original name/descriptor and the mapped name. */
    public record ResolvedMember(String owner, char kind, String name, String desc, String mappedName,
                                 String inheritedFrom, boolean bridgeOrSynthetic) {
    }

    private final HierarchyIndex hierarchy;
    private final MappingLookup lookup;

    public MemberResolver(HierarchyIndex hierarchy, MappingLookup lookup) {
        this.hierarchy = hierarchy;
        this.lookup = lookup;
    }

    public HierarchyIndex hierarchyIndex() {
        return hierarchy;
    }

    public MappingLookup lookup() {
        return lookup;
    }

    /** Resolves a method: hierarchy lookup first, then lookup-name mapping with owner-less fallback. */
    public ResolvedMember resolveMethod(String owner, String name, String desc) {
        HierarchyIndex.LocatedMethod located = hierarchy.findMethod(owner, name, desc);
        String declaringOwner = owner;
        boolean bridge = false;
        if (located != null) {
            ClassNode declaring = located.declaringClass();
            if (declaring != null && declaring.name != null) {
                declaringOwner = declaring.name;
            }
            bridge = located.method() != null
                    && HierarchyIndex.isBridgeOrSynthetic(located.method().access);
        }
        String mapped = lookup.mapName(declaringOwner, name);
        if (mapped == null || mapped.equals(name)) {
            mapped = lookup.mapMethod(name);
        }
        return new ResolvedMember(declaringOwner, 'm', name, desc, mapped,
                declaringOwner.equals(owner) ? null : declaringOwner, bridge);
    }

    /** Resolves a field: hierarchy lookup first, then lookup-name mapping with owner-less fallback. */
    public ResolvedMember resolveField(String owner, String name, String desc) {
        HierarchyIndex.LocatedField located = hierarchy.findField(owner, name, desc);
        String declaringOwner = owner;
        boolean bridge = false;
        if (located != null) {
            ClassNode declaring = located.declaringClass();
            if (declaring != null && declaring.name != null) {
                declaringOwner = declaring.name;
            }
            bridge = located.field() != null
                    && HierarchyIndex.isBridgeOrSynthetic(located.field().access);
        }
        String mapped = lookup.mapName(declaringOwner, name);
        if (mapped == null || mapped.equals(name)) {
            mapped = lookup.mapField(name);
        }
        return new ResolvedMember(declaringOwner, 'f', name, desc, mapped,
                declaringOwner.equals(owner) ? null : declaringOwner, bridge);
    }

    /** Convenience accessor for the resolved method node when the hierarchy knows it. */
    public MethodNode resolvedMethodNode(String owner, String name, String desc) {
        HierarchyIndex.LocatedMethod located = hierarchy.findMethod(owner, name, desc);
        return located == null ? null : located.method();
    }

    /** Convenience accessor for the resolved field node when the hierarchy knows it. */
    public FieldNode resolvedFieldNode(String owner, String name) {
        HierarchyIndex.LocatedField located = hierarchy.findField(owner, name, null);
        return located == null ? null : located.field();
    }
}
