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
package org.apache.maven.artifact.versioning;

/** Minimal artifact version implementation compatible with Maven's version ordering. */
public class DefaultArtifactVersion implements ArtifactVersion {
    private String version;
    private int major;
    private int minor;
    private int incremental;
    private int buildNumber;
    private String qualifier = "";
    private int comparisonVersion = -1;

    public DefaultArtifactVersion() {
    }

    public DefaultArtifactVersion(String version) {
        parseVersion(version);
    }

    @Override
    public void parseVersion(String version) {
        this.version = version;
        if (version == null) {
            return;
        }
        String[] parts = version.replace('-', '.').replace('_', '.').split("\\.");
        int index = 0;
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (index == 0) {
                major = leadingInt(part);
                if (!allDigits(part)) {
                    qualifier = part.substring(trailingDigitsStart(part));
                }
                index = 1;
            } else if (index == 1) {
                if (allDigits(part)) {
                    minor = parseInt(part);
                } else {
                    qualifier = part;
                }
                index = 2;
            } else if (index == 2) {
                if (allDigits(part)) {
                    incremental = parseInt(part);
                } else {
                    qualifier = part;
                }
                index = 3;
            } else if (index == 3) {
                if (allDigits(part)) {
                    buildNumber = parseInt(part);
                } else {
                    qualifier = part;
                }
                index = 4;
            } else {
                qualifier = qualifier.isEmpty() ? part : qualifier + "." + part;
            }
        }
        if (qualifier == null) {
            qualifier = "";
        }
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean allDigits(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    private static int leadingInt(String value) {
        int end = 0;
        while (end < value.length() && Character.isDigit(value.charAt(end))) {
            end++;
        }
        return end == 0 ? 0 : parseInt(value.substring(0, end));
    }

    private static int trailingDigitsStart(String value) {
        int start = 0;
        while (start < value.length() && Character.isDigit(value.charAt(start))) {
            start++;
        }
        return start;
    }

    @Override
    public String getVersion() {
        return version;
    }

    @Override
    public int getMajorVersion() {
        return major;
    }

    @Override
    public int getMinorVersion() {
        return minor;
    }

    @Override
    public int getIncrementalVersion() {
        return incremental;
    }

    @Override
    public int getBuildNumber() {
        return buildNumber;
    }

    @Override
    public String getQualifier() {
        return qualifier == null ? "" : qualifier;
    }

    @Override
    public int compareTo(ArtifactVersion other) {
        if (other == null) {
            return 1;
        }
        int result = compareVersions(getVersion(), other.getVersion());
        return result;
    }

    private static int compareVersions(String left, String right) {
        if (left == null && right == null) {
            return 0;
        }
        if (left == null) {
            return -1;
        }
        if (right == null) {
            return 1;
        }
        java.util.List<Object> a = tokens(left);
        java.util.List<Object> b = tokens(right);
        int max = Math.max(a.size(), b.size());
        for (int i = 0; i < max; i++) {
            Object x = i < a.size() ? a.get(i) : null;
            Object y = i < b.size() ? b.get(i) : null;
            if (x == null) {
                x = (y instanceof Number) ? java.math.BigInteger.ZERO : "";
            }
            if (y == null) {
                y = (x instanceof Number) ? java.math.BigInteger.ZERO : "";
            }
            int cmp;
            if (x instanceof Number && y instanceof Number) {
                cmp = ((java.math.BigInteger) x).compareTo((java.math.BigInteger) y);
            } else if (x instanceof Number) {
                cmp = 1;
            } else if (y instanceof Number) {
                cmp = -1;
            } else {
                cmp = Integer.compare(qualifierRank((String) x), qualifierRank((String) y));
                if (cmp == 0) {
                    cmp = ((String) x).compareTo((String) y);
                }
            }
            if (cmp != 0) {
                return cmp;
            }
        }
        return 0;
    }

    private static java.util.List<Object> tokens(String version) {
        java.util.List<Object> tokens = new java.util.ArrayList<>();
        for (String token : version.toLowerCase(java.util.Locale.ROOT).split("[.\\-_+]")) {
            if (token.isEmpty()) {
                continue;
            }
            int index = 0;
            while (index < token.length()) {
                int start = index;
                boolean digit = Character.isDigit(token.charAt(index));
                while (index < token.length() && Character.isDigit(token.charAt(index)) == digit) {
                    index++;
                }
                String part = token.substring(start, index);
                if (digit) {
                    tokens.add(new java.math.BigInteger(part));
                } else {
                    tokens.add(part);
                }
            }
        }
        return tokens;
    }

    private static int qualifierRank(String qualifier) {
        return switch (qualifier) {
            case "alpha", "a" -> 1;
            case "beta", "b" -> 2;
            case "milestone", "m" -> 3;
            case "rc", "cr" -> 4;
            case "snapshot" -> 5;
            case "", "final", "ga", "release" -> 6;
            case "sp" -> 7;
            default -> 8;
        };
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ArtifactVersion version
                && compareTo(version) == 0;
    }

    @Override
    public int hashCode() {
        return getVersion() == null ? 0 : getVersion().hashCode();
    }

    @Override
    public String toString() {
        return getVersion();
    }
}
