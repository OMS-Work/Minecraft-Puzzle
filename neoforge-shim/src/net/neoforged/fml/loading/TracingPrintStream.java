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
