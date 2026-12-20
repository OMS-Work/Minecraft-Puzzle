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
package cpw.mods.modlauncher.api;

import java.util.List;

public interface ITransformerVotingContext {
    String getClassName();

    boolean doesClassExist();

    byte[] getInitialClassSha256();

    List<ITransformerActivity> getAuditActivities();

    String getReason();

    boolean applyFieldPredicate(FieldPredicate fieldPredicate);

    boolean applyMethodPredicate(MethodPredicate methodPredicate);

    boolean applyClassPredicate(ClassPredicate classPredicate);

    boolean applyInstructionPredicate(InsnPredicate insnPredicate);

    interface FieldPredicate {
        boolean test(int access, String name, String descriptor, String signature, Object value);
    }

    interface MethodPredicate {
        boolean test(int access, String name, String descriptor, String signature, String[] exceptions);
    }

    interface ClassPredicate {
        boolean test(int version, int access, String name, String signature, String superName, String[] interfaces);
    }

    interface InsnPredicate {
        boolean test(int insnCount, int opcode, Object... args);
    }
}