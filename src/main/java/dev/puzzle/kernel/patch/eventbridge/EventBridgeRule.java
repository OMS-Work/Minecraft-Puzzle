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
package dev.puzzle.kernel.patch.eventbridge;

import java.util.List;

/**
 * Declarative event-bridge rule (LONGTAIL_PLAN §2.3): a single wiring from one vanilla injection
 * point to one bridge event-post method, described as data rather than a hand-written compat class.
 *
 * <p>Rule fields:</p>
 * <ul>
 *   <li><b>target</b> — vanilla owner (dotted) + method name + JVMC descriptor, and the HEAD
 *       injection point (the only site in the first batch).</li>
 *   <li><b>bridge</b> — static bridge owner (internal, slash-separated) + method + descriptor;
 *       arguments are pushed according to {@link #args()}.</li>
 *   <li><b>cancellation</b> — whether the bridge returns a cancel boolean, and the fixed return
 *       emitted when the event is canceled.</li>
 * </ul>
 *
 * <p>The kernel holds no platform types: every owner/descriptor is an opaque string. New event
 * families only add one rule plus one probe; no per-family compat class.</p>
 */
public final class EventBridgeRule {

    private final String id;
    private final String version;
    private final String mcVersion;
    private final String description;
    private final List<String> targetOwners;
    private final String targetMethod;
    private final String targetDesc;
    private final String bridgeOwner;
    private final String bridgeMethod;
    private final String bridgeDesc;
    private final List<ArgMapping> args;
    private final boolean cancelable;
    private final CancelAction cancel;

    private EventBridgeRule(String id, String version, String mcVersion, String description,
                            List<String> targetOwners, String targetMethod, String targetDesc,
                            String bridgeOwner, String bridgeMethod, String bridgeDesc,
                            List<ArgMapping> args, boolean cancelable, CancelAction cancel) {
        this.id = id;
        this.version = version;
        this.mcVersion = mcVersion;
        this.description = description;
        this.targetOwners = List.copyOf(targetOwners);
        this.targetMethod = targetMethod;
        this.targetDesc = targetDesc;
        this.bridgeOwner = bridgeOwner;
        this.bridgeMethod = bridgeMethod;
        this.bridgeDesc = bridgeDesc;
        this.args = List.copyOf(args);
        this.cancelable = cancelable;
        this.cancel = cancel;
    }

    /** Declare a non-cancellable HEAD post (bridge returns void). */
    public static EventBridgeRule post(String id, String version, String mcVersion, String description,
                                      List<String> targetOwners, String targetMethod, String targetDesc,
                                      String bridgeOwner, String bridgeMethod, String bridgeDesc,
                                      List<ArgMapping> args) {
        return new EventBridgeRule(id, version, mcVersion, description, targetOwners, targetMethod,
                targetDesc, bridgeOwner, bridgeMethod, bridgeDesc, args, false, null);
    }

    /** Declare a cancellable HEAD bridge: bridge returns {@code Z}; canceled → {@code cancel}. */
    public static EventBridgeRule cancelable(String id, String version, String mcVersion,
                                             String description, List<String> targetOwners, String targetMethod,
                                             String targetDesc, String bridgeOwner, String bridgeMethod,
                                             String bridgeDesc, List<ArgMapping> args, CancelAction cancel) {
        return new EventBridgeRule(id, version, mcVersion, description, targetOwners, targetMethod,
                targetDesc, bridgeOwner, bridgeMethod, bridgeDesc, args, true, cancel);
    }

    public String id() {
        return id;
    }

    public String version() {
        return version;
    }

    public String mcVersion() {
        return mcVersion;
    }

    public String description() {
        return description;
    }

    public List<String> targetOwners() {
        return targetOwners;
    }

    public String targetMethod() {
        return targetMethod;
    }

    public String targetDesc() {
        return targetDesc;
    }

    public String bridgeOwner() {
        return bridgeOwner;
    }

    public String bridgeMethod() {
        return bridgeMethod;
    }

    public String bridgeDesc() {
        return bridgeDesc;
    }

    public List<ArgMapping> args() {
        return args;
    }

    public boolean cancelable() {
        return cancelable;
    }

    public CancelAction cancel() {
        return cancel;
    }

    /** {@code id@version} attribution coordinate. */
    public String coordinate() {
        return id + "@" + version;
    }
}
