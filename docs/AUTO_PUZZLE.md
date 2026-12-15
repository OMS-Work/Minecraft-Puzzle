# AUTO Puzzle

> ⚠️ **未完成（WIP）/ 实验性**：Minecraft Puzzle 仍处于早期开发阶段，功能不完整、存在大量已知问题，**请勿用于日常游玩**。本文档描述开发中状态，可能随时变化。

AUTO Puzzle is Minecraft Puzzle's built-in, fully local automation agent. It lives next to the other developer
tools and drives the real client the same way a player does: vanilla input keys, the normal game mode
calls, no packet tricks and no server plugin.

Enable it with:

```bash
po/puzzle --target client --game-dir <dir> --mods <dir> -- \
  --quickPlaySingleplayer "<world>"
```
and the environment variable `JAVA_TOOL_OPTIONS=-Dpuzzle.autopuzzle=/abs/task.txt`.

Host runner: `tools/autopuzzle/run.py tools/autopuzzle/tasks/demo.txt --save "<world>"`.

## Task language

| task | meaning |
| --- | --- |
| `wait N` | idle N client ticks |
| `creative` | switch the local player to creative |
| `pick <item>` | creative-add an item to the hotbar |
| `open_creative` / `close` | open/close the creative inventory |
| `place <block>` | place a block from the hotbar in front of the player |
| `mine <block>` | path to the nearest block of that type and dig it |
| `use <item>` | right click with the hotbar item |
| `goto <x> <y> <z>` | A* walk to a block position |
| `screenshot <name>` | capture a screenshot |
| `log <text>` | print a step marker |
| `quit` | finish (exit code 0 unless a step failed) |

Every step prints one `[AUTO Puzzle] ...` line; failures print `[AUTO Puzzle] FAIL ...` and make the
run exit non-zero. The planner is local and rule based today (goal -> shortest path -> action), and
is the base the richer behaviours grow on.
