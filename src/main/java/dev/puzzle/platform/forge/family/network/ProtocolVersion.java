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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 协议版本握手（中立比对，不引用平台/原版类型）。
 *
 * <p>Forge {@code clientAcceptedVersions} / {@code serverAcceptedVersions} 记录本端接受的版本；
 * 跨端连接时把对端版本与之比对。接受表达式支持三种可在逗号列表中组合的形式：</p>
 * <ul>
 *   <li>精确值：{@code 1.21.1}（逐段数值比较）；</li>
 *   <li>通配：{@code *} 接受任意远端版本；</li>
 *   <li>区间（Maven 风格）：{@code [1,2)}、{(,2]}、{(1,)}、{[1,)}、{[1,2]}、{(1,2)}，
 *       两端留空表示该侧不限。</li>
 * </ul>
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

    /**
     * Match a remote version against an accepted-version expression (exact, wildcard, interval or
     * comma list).
     */
    public static boolean matches(String accepted, String remoteVersion) {
        if (accepted == null || accepted.isBlank()) {
            return false;
        }
        if (remoteVersion == null || remoteVersion.isBlank()) {
            return false;
        }
        String trimmedAccepted = accepted.trim();
        if (WILDCARD.equals(trimmedAccepted)) {
            return true;
        }
        for (String token : splitTopLevel(trimmedAccepted)) {
            if (token.isBlank()) {
                continue;
            }
            if (matchesToken(token.trim(), remoteVersion.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Split an accepted-version expression on commas that sit outside Maven interval brackets.
     * Interval bounds themselves contain commas (e.g. {@code [1,2)}), so a plain {@code split}
     * would break the expression apart.
     */
    private static List<String> splitTopLevel(String expression) {
        List<String> tokens = new ArrayList<>();
        int depth = 0;
        StringBuilder current = new StringBuilder();
        for (char c : expression.toCharArray()) {
            if (c == '[' || c == '(') {
                depth++;
                current.append(c);
            } else if (c == ']' || c == ')') {
                depth--;
                current.append(c);
            } else if (c == ',' && depth == 0) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        tokens.add(current.toString());
        return tokens;
    }

    private static boolean matchesToken(String token, String remote) {
        if (WILDCARD.equals(token)) {
            return true;
        }
        if (isInterval(token)) {
            return matchesInterval(token, remote);
        }
        return compare(token, remote) == 0;
    }

    private static boolean isInterval(String token) {
        if (token.length() < 3) {
            return false;
        }
        char first = token.charAt(0);
        char last = token.charAt(token.length() - 1);
        return (first == '[' || first == '(') && (last == ']' || last == ')');
    }

    private static boolean matchesInterval(String token, String remote) {
        boolean lowInclusive = token.charAt(0) == '[';
        boolean highInclusive = token.charAt(token.length() - 1) == ']';
        String body = token.substring(1, token.length() - 1);
        int comma = body.indexOf(',');
        if (comma < 0) {
            return compare(body.trim(), remote) == 0;
        }
        String low = body.substring(0, comma).trim();
        String high = body.substring(comma + 1).trim();

        if (!low.isEmpty() && !WILDCARD.equals(low)) {
            int cmp = compare(remote, low);
            boolean above = lowInclusive ? cmp >= 0 : cmp > 0;
            if (!above) {
                return false;
            }
        }
        if (!high.isEmpty() && !WILDCARD.equals(high)) {
            int cmp = compare(remote, high);
            boolean below = highInclusive ? cmp <= 0 : cmp < 0;
            if (!below) {
                return false;
            }
        }
        return true;
    }

    /** Numeric segment-wise comparison of two dotted version strings. */
    public static int compare(String a, String b) {
        int[] left = segments(a);
        int[] right = segments(b);
        int length = Math.max(left.length, right.length);
        for (int i = 0; i < length; i++) {
            int l = i < left.length ? left[i] : 0;
            int r = i < right.length ? right[i] : 0;
            if (l != r) {
                return Integer.compare(l, r);
            }
        }
        return 0;
    }

    private static int[] segments(String version) {
        String cleaned = version == null ? "" : version.trim();
        List<Integer> parts = new ArrayList<>();
        for (String segment : cleaned.split("\\.")) {
            String digits = segment.replaceAll("[^0-9]", "");
            if (digits.isEmpty()) {
                parts.add(0);
            } else {
                parts.add(Integer.parseInt(digits));
            }
        }
        if (parts.isEmpty()) {
            parts.add(0);
        }
        int[] result = new int[parts.size()];
        for (int i = 0; i < parts.size(); i++) {
            result[i] = parts.get(i);
        }
        return result;
    }

    /** Human-readable description of why two versions are incompatible (for disconnect screens). */
    public static String describeMismatch(String accepted, String remote) {
        return "protocol version mismatch: remote=" + (remote == null ? "unknown" : remote)
                + ", accepted=" + (accepted == null ? "unspecified" : accepted);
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
