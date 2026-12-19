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
 *
 * Self-test for the runtime stub tracker: hit counting, per-stub keys, snapshot, manifest
 * registration, RUNTIME retention of @PuzzleStub on a generated stub class, and reset.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/StubTrackerSelfTest.java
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
