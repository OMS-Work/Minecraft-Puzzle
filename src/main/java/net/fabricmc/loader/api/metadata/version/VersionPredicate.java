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
package net.fabricmc.loader.api.metadata.version;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import net.fabricmc.loader.api.Version;

/** Minimal Fabric version predicate: supports the common {@code >=}, {@code <=}, {@code >}, {@code <}, {@code =}, {@code ~} and {@code ^} operators, plus comma separated conjunctions. */
public interface VersionPredicate extends Predicate<Version> {

    static VersionPredicate parse(String predicate) throws VersionParsingException {
        List<Predicate<Version>> parts = new ArrayList<>();
        for (String raw : predicate.split(",")) {
            String text = raw.trim();
            if (text.isEmpty() || text.equals("*")) {
                continue;
            }
            String operator = ">=";
            for (String candidate : new String[] {">=", "<=", ">", "<", "=", "~", "^"}) {
                if (text.startsWith(candidate)) {
                    operator = candidate;
                    text = text.substring(candidate.length()).trim();
                    break;
                }
            }
            final String op = operator;
            final List<Integer> target = numbers(text);
            parts.add(version -> compare(numbers(version.getFriendlyString()), target, op));
        }
        List<Predicate<Version>> immutable = List.copyOf(parts);
        return new VersionPredicate() {
            @Override
            public Collection<Predicate<Version>> getPredicates() {
                return immutable;
            }

            @Override
            public boolean test(Version version) {
                for (Predicate<Version> part : immutable) {
                    if (!part.test(version)) {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public String toString() {
                return "VersionPredicate" + immutable;
            }
        };
    }

    Collection<Predicate<Version>> getPredicates();

    private static boolean compare(List<Integer> value, List<Integer> target, String operator) {
        int cmp = 0;
        for (int i = 0; i < Math.max(value.size(), target.size()); i++) {
            int left = i < value.size() ? value.get(i) : 0;
            int right = i < target.size() ? target.get(i) : 0;
            if (left != right) {
                cmp = Integer.compare(left, right);
                break;
            }
        }
        return switch (operator) {
            case ">=" -> cmp >= 0;
            case "<=" -> cmp <= 0;
            case ">" -> cmp > 0;
            case "<" -> cmp < 0;
            case "~" -> cmp == 0 || value.size() > 1 && value.get(0) == target.get(0);
            case "^" -> cmp >= 0 && value.get(0) == target.get(0);
            default -> cmp == 0;
        };
    }

    private static List<Integer> numbers(String text) {
        List<Integer> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isDigit(c)) {
                current.append(c);
            } else if (current.length() > 0) {
                out.add(Integer.parseInt(current.toString()));
                current.setLength(0);
            }
        }
        if (current.length() > 0) {
            out.add(Integer.parseInt(current.toString()));
        }
        return out;
    }
}
