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
package net.neoforged.fml.loading;

import java.io.PrintStream;

/** Minimal stand-in for NeoForge's stdout/stderr wrapper used by mods that swap System.out. */
public class TracingPrintStream extends PrintStream {
    private final org.slf4j.Logger logger;
    private final String prefix;

    public TracingPrintStream(org.slf4j.Logger logger, PrintStream backing) {
        this(logger, "STDOUT", backing);
    }

    public TracingPrintStream(org.slf4j.Logger logger, String prefix, PrintStream backing) {
        super(backing, true);
        this.logger = logger;
        this.prefix = prefix == null ? "" : prefix;
    }

    @Override
    public void println(String message) {
        if (logger != null) {
            logger.info("{}{}", prefix, message);
        }
    }
}
