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
package dev.puzzle.kernel;

/**
 * A transformer failed while handling a class. Carries the attribution report so a crash log states
 * exactly which stage/owner produced the bytes that broke.
 */
public final class TransformException extends RuntimeException {

    private final String className;
    private final String pipelineId;
    private final String transformer;
    private final TransformStage stage;
    private final String owner;
    private final String report;

    public TransformException(String className, String pipelineId, String transformer,
                              TransformStage stage, String owner, String report, Throwable cause) {
        super("transform failed for " + className + " in " + pipelineId + " at "
                + stage + "/" + owner + " (" + transformer + "): " + cause, cause);
        this.className = className;
        this.pipelineId = pipelineId;
        this.transformer = transformer;
        this.stage = stage;
        this.owner = owner;
        this.report = report;
    }

    public String className() {
        return className;
    }

    public String pipelineId() {
        return pipelineId;
    }

    public String transformer() {
        return transformer;
    }

    public TransformStage stage() {
        return stage;
    }

    public String owner() {
        return owner;
    }

    /** Human-readable attribution report up to and including the failing step. */
    public String report() {
        return report;
    }
}
