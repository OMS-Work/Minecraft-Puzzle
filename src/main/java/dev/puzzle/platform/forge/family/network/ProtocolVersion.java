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
package dev.puzzle.platform.forge.family.network;

import java.util.Objects;

/**
 * 协议版本握手（中立比对，不引用平台/原版类型）。
 *
 * <p>Forge {@code clientAcceptedVersions} / {@code serverAcceptedVersions} 记录本端接受的版本；
 * 跨端连接时把对端版本与之比对。最小实现：精确相等匹配，通配符 {@code "*"} 接受任意版本；
 * 版本范围表达式（如 {@code "[1,2)"}）待接入真实平台协商后补全。</p>
 */
public final class ProtocolVersion {

    /** Wildcard accepted-version marker (matches any remote version). */
    public static final String WILDCARD = "*";

    private final String localVersion;
    private final String clientAccepted;
    private final String serverAccepted;

    private ProtocolVersion(String localVersion, String clientAccepted, String serverAccepted) {
        this.localVersion = localVersion;
        this.clientAccepted = clientAccepted;
        this.serverAccepted = serverAccepted;
    }

    /** Build a handshake record for the channel's advertised local version. */
    public static ProtocolVersion advertise(String localVersion, String clientAccepted, String serverAccepted) {
        Objects.requireNonNull(localVersion, "localVersion");
        return new ProtocolVersion(localVersion,
                clientAccepted == null ? localVersion : clientAccepted,
                serverAccepted == null ? localVersion : serverAccepted);
    }

    /** Local advertised version. */
    public String localVersion() {
        return localVersion;
    }

    /** Accepted versions on the client side. */
    public String clientAccepted() {
        return clientAccepted;
    }

    /** Accepted versions on the server side. */
    public String serverAccepted() {
        return serverAccepted;
    }

    /**
     * Whether the remote version is accepted by the side this endpoint runs on.
     *
     * @param side          this endpoint's logical side
     * @param remoteVersion version advertised by the other endpoint
     */
    public boolean accepts(LogicalSide side, String remoteVersion) {
        String accepted = side == LogicalSide.SERVER ? serverAccepted : clientAccepted;
        return matches(accepted, remoteVersion);
    }

    /** Minimal version match: wildcard accepts all; otherwise exact equality. */
    public static boolean matches(String accepted, String remoteVersion) {
        if (accepted == null || remoteVersion == null) {
            return false;
        }
        return WILDCARD.equals(accepted) || accepted.equals(remoteVersion);
    }

    /**
     * Reject a mismatched handshake with a clear message.
     *
     * @throws IllegalStateException if the remote version is not accepted
     */
    public void assertAccepted(LogicalSide side, String remoteVersion) {
        if (!accepts(side, remoteVersion)) {
            throw new IllegalStateException(
                    "protocol version mismatch: local=" + localVersion
                            + " accepted(" + side + ")=" + acceptedFor(side)
                            + " remote=" + remoteVersion);
        }
    }

    private String acceptedFor(LogicalSide side) {
        return side == LogicalSide.SERVER ? serverAccepted : clientAccepted;
    }
}
