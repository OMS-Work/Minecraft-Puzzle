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
