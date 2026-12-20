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
import dev.puzzle.stub.PuzzleStub;
import dev.puzzle.stub.StubTracker;

import java.util.Map;

public final class StubTrackerSelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    public static void main(String[] args) {
        System.out.println("[stub-tracker] generated-shape hit tracker self-test");

        StubTracker.reset();

        String owner = "net/neoforged/neoforge/common/WorldStub";
        String member = "getAdditionalOverworldBiomes";
        String desc = "()Ljava/util/List;";
        String key = owner + "#" + member + desc;

        StubTracker.hit(owner, member, desc, "self-test");
        check("first hit recorded", StubTracker.count(owner, member, desc) == 1);

        for (int i = 0; i < 4; i++) {
            StubTracker.hit(owner, member, desc, "self-test");
        }
        check("five hits counted", StubTracker.count(owner, member, desc) == 5);

        String otherOwner = "net/neoforged/neoforge/common/OtherStub";
        StubTracker.hit(otherOwner, "method", "(I)Z", "self-test");
        check("distinct stub counted separately", StubTracker.count(otherOwner, "method", "(I)Z") == 1);
        check("first stub count unaffected", StubTracker.count(owner, member, desc) == 5);

        Map<String, Long> snapshot = StubTracker.snapshot();
        check("snapshot carries both keys",
                Long.valueOf(5).equals(snapshot.get(key))
                        && Long.valueOf(1).equals(snapshot.get(otherOwner + "#method(I)Z")));

        // Manifest registration from META-INF/puzzle-stubs.json packaged into puzzle.jar.
        var registered = StubTracker.registered();
        check("manifest registers at least one stub", registered.size() > 0);
        boolean allOwners = true;
        for (StubTracker.StubRecord record : registered) {
            allOwners &= !record.owner().isBlank();
        }
        check("every registered record has an owner", allOwners);

        // RUNTIME retention: a generated stub class still carries @PuzzleStub when loaded.
        boolean annotationVisible = false;
        for (StubTracker.StubRecord record : registered) {
            if (!record.member().isEmpty()) {
                continue;
            }
            try {
                Class<?> clazz = Class.forName(record.owner().replace('/', '.'), false,
                        StubTrackerSelfTest.class.getClassLoader());
                PuzzleStub annotation = clazz.getAnnotation(PuzzleStub.class);
                if (annotation != null && record.owner().equals(annotation.owner())
                        && !annotation.source().isBlank()) {
                    annotationVisible = true;
                    break;
                }
            } catch (ClassNotFoundException ignored) {
                // class not on this test classpath; another record may resolve
            }
        }
        check("@PuzzleStub retained at runtime on a generated stub class", annotationVisible);

        StubTracker.setCurrentMod("selftest-mod");
        StubTracker.hit(otherOwner, "method", "(I)Z", "self-test mod binding");
        check("current-mod binding does not throw and counts",
                StubTracker.count(otherOwner, "method", "(I)Z") == 2);
        StubTracker.clearCurrentMod();

        StubTracker.reset();
        check("reset clears counters", StubTracker.count(owner, member, desc) == 0
                && StubTracker.snapshot().isEmpty());

        System.out.println("[stub-tracker] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private StubTrackerSelfTest() {
    }
}
