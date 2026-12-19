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
package dev.puzzle.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Runtime source fixups for shaders that older OpenGL drivers reject. Runs inside the patched {@code GlStateManager.glShaderSource} before the source list is uploaded. */
public final class GlShaderSourceFix {

    private static final Pattern UNIFORM_UINT =
            Pattern.compile("(?m)\\buniform\\s+uint\\s+([A-Za-z_]\\w*)\\s*;");
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private GlShaderSourceFix() {
    }

    public static List<String> fix(int type, List<String> sources) {
        if (sources == null || sources.isEmpty()) {
            return sources;
        }
        List<String> result = null;
        for (int i = 0; i < sources.size(); i++) {
            String source = sources.get(i);
            String fixed = fixSource(source);
            if (fixed != source) {
                if (result == null) {
                    result = new ArrayList<>(sources);
                }
                result.set(i, fixed);
            }
        }
        if (result != null && LOGGED.compareAndSet(false, true)) {
            System.out.println("[Puzzle] shader compat: cast gl_InstanceID to uint for uniform uint multiplication");
        }
        return result != null ? result : sources;
    }

    private static String fixSource(String source) {
        if (source == null || !source.contains("gl_InstanceID") || !source.contains("uniform")) {
            return source;
        }
        Matcher declarations = UNIFORM_UINT.matcher(source);
        String fixed = source;
        while (declarations.find()) {
            String name = Pattern.quote(declarations.group(1));
            Pattern left = Pattern.compile("(?<![\\w.])(" + name + ")\\s*\\*\\s*gl_InstanceID\\b");
            fixed = left.matcher(fixed).replaceAll("$1 * uint(gl_InstanceID)");
            Pattern right = Pattern.compile("\\bgl_InstanceID\\s*\\*\\s*(" + name + ")\\b");
            fixed = right.matcher(fixed).replaceAll("uint(gl_InstanceID) * $1");
        }
        return fixed;
    }
}
