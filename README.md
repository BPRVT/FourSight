# FourSight

A Connect Four implementation with a minimax + alpha-beta pruning AI.

FourSight pairs a dependency-light **Java game engine** (board model, win
detection, heuristic evaluation, and a minimax search with alpha-beta pruning)
with a responsive browser UI. The engine is the decision maker: the front end
renders the board and posts positions to an embedded Java HTTP server, which
runs the search and returns the AI's move along with search telemetry (nodes
explored, think time, evaluation).

![FourSight demo](docs/demo-placeholder.svg)

> Demo GIF placeholder. Record a short game, save it to `docs/demo.gif`, and
> change the image line above to `![FourSight demo](docs/demo.gif)`.

---

## Table of contents

- [Features](#features)
- [Architecture](#architecture)
- [Quick start](#quick-start)
- [Project structure](#project-structure)
- [The API](#the-api)
- [How the AI works](#how-the-ai-works)
  - [Minimax](#minimax)
  - [Alpha-beta pruning](#alpha-beta-pruning)
  - [A worked example](#a-worked-example)
  - [The heuristic](#the-heuristic-evaluation-function)
  - [Difficulty and search depth](#difficulty-and-search-depth)
- [Testing](#testing)
- [License](#license)

---

## Features

- Full Connect Four engine — 6×7 board with O(1) `play` / `undo` for fast search.
- Minimax with alpha-beta pruning and center-out move ordering.
- Heuristic evaluation that scores every 4-cell window and rewards center control.
- Selectable difficulty (Easy, Medium, Hard, Insane) mapped to search depth 3–9.
- Embedded Javalin server serving a static HTML/CSS/JS front end and a JSON AI endpoint.
- Responsive UI with drop animations, win highlighting, and live AI telemetry.
- Unit tests for win detection, board mechanics, and move scoring.
- Maven project, runnable fat jar, `.gitignore`, and this README.

---

## Architecture

The logic runs behind a thin server rather than being compiled to the client, so
the Java engine remains the single source of truth for AI decisions.

```
┌─────────────────────────────┐        POST /api/ai-move          ┌──────────────────────────────┐
│         Browser (UI)        │   { board, aiPlayer, difficulty } │      Javalin HTTP server       │
│  index.html · styles.css    │ ────────────────────────────────► │            Main.java           │
│  app.js  (render + input)   │                                   │                                │
│                             │ ◄──────────────────────────────── │   Board · WinDetector          │
│  draws board, animates,     │   { column, score, depth,         │   Heuristic · Minimax          │
│  detects wins for feedback  │     nodesEvaluated, elapsedMs }   │   (alpha-beta search)          │
└─────────────────────────────┘                                   └──────────────────────────────┘
```

The browser also mirrors win detection locally for instant visual feedback, but
it never decides a move — every AI move comes from the Java search.

---

## Quick start

**Requirements:** JDK 17+ and Maven 3.8+.

```bash
# from the FourSight/ directory
mvn clean package        # compiles, runs tests, builds target/foursight.jar
java -jar target/foursight.jar
```

Then open <http://localhost:7070>.

To run directly from source without building a jar:

```bash
mvn exec:java
```

To change the port, set an environment variable:

```bash
PORT=8080 java -jar target/foursight.jar
```

---

## Project structure

```
FourSight/
├── pom.xml                      # Maven build, deps, fat-jar packaging
├── .gitignore
├── README.md
├── docs/
│   └── demo-placeholder.svg     # replace with docs/demo.gif
└── src/
    ├── main/
    │   ├── java/com/foursight/
    │   │   ├── Main.java                 # Javalin server + /api/ai-move
    │   │   ├── engine/
    │   │   │   ├── Board.java            # 6x7 grid, play/undo, valid moves
    │   │   │   ├── WinDetector.java      # four-in-a-row in any direction
    │   │   │   ├── Heuristic.java        # static board evaluation
    │   │   │   ├── Minimax.java          # alpha-beta search + telemetry
    │   │   │   └── Difficulty.java       # level -> search depth
    │   │   └── web/
    │   │       ├── MoveRequest.java      # request DTO
    │   │       └── MoveResponse.java     # response DTO
    │   └── resources/public/
    │       ├── index.html
    │       ├── styles.css
    │       └── app.js
    └── test/java/com/foursight/engine/
        ├── BoardTest.java
        ├── WinDetectorTest.java
        ├── HeuristicTest.java
        └── MinimaxTest.java
```

---

## The API

### `POST /api/ai-move`

Request:

```json
{
  "board": [[0,0,0,0,0,0,0], ... 6 rows, bottom row first ...],
  "aiPlayer": 2,
  "difficulty": "HARD"
}
```

- `board` — 6×7 grid; `board[0]` is the bottom row; cells are `0` empty, `1` human, `2` AI.
- `aiPlayer` — which piece id the AI should play (`1` or `2`).
- `difficulty` — `EASY`, `MEDIUM`, `HARD`, or `INSANE` (or pass an explicit `"depth"` to override).

Response:

```json
{ "column": 3, "score": 128, "depth": 7, "nodesEvaluated": 21534, "elapsedMs": 42 }
```

`GET /api/health` returns `ok` for readiness checks.

---

## How the AI works

### Minimax

Connect Four is a two-player, zero-sum, perfect-information game, which makes it a
natural fit for minimax. The AI assumes both sides play optimally:

- On the AI's turn it picks the move that maximizes the score.
- On the opponent's turn it assumes they pick the move that minimizes it.

The search recurses down the game tree, alternating max/min layers, until it hits
a terminal state (a win, loss, or full board) or a depth limit, at which point the
[heuristic](#the-heuristic-evaluation-function) estimates how good the position is.
Those leaf scores propagate back up — max layers keep the largest child, min layers
keep the smallest — and the move leading to the best guaranteed outcome is chosen.

Terminal wins are scored as `WIN_SCORE ± remaining depth`, so among equally winning
lines the AI prefers to win sooner, and among losing lines it prefers to lose later.

### Alpha-beta pruning

A full-width search branches by up to 7 every ply, so depth 9 is roughly 7^9 ≈ 40
million positions. Alpha-beta pruning returns the same move while skipping branches
that cannot change the result.

Two bounds travel down the tree:

- **alpha** — the best score the maximizer can already guarantee so far.
- **beta** — the best score the minimizer can already guarantee so far.

When `alpha >= beta`, the current node is exploring a line the opponent would never
allow (or the AI would never choose), so the remaining siblings are pruned.

Pruning is far more effective when strong moves are tried first, so the engine
orders columns center-out (`3, 2, 4, 1, 5, 0, 6`) — central columns participate in
more potential fours and tend to be best. Measured on the empty board, pruning cuts
the work substantially:

| Depth | Nodes with alpha-beta | Nodes without (7^d) |
|:-----:|:---------------------:|:-------------------:|
|   3   |          81           |         343         |
|   6   |         1,715         |       117,649       |

(Numbers from this engine's own counter — see `Minimax.Result.nodesEvaluated`.)

### A worked example

A small max node with two moves, A and B. We evaluate A fully, then start B:

```
                (MAX)  alpha=-inf, beta=+inf
                 /                 \
             move A               move B
             (MIN)                (MIN)
            /     \              /      \
          3        5          2        [ ? ]   <- never evaluated
        (leaf)  (leaf)      (leaf)     (pruned)

Step 1 — MIN node A returns min(3, 5) = 3.
Step 2 — Back at MAX, alpha = 3 (we can already guarantee 3).
Step 3 — Explore MIN node B. Its first child is 2.
         B is a MIN node, so B <= 2 no matter what its other children are.
Step 4 — But the MAX parent already has 3, and 3 > 2, so it will never pick B.
         Condition alpha (3) >= beta (2) holds  =>  prune B's remaining children.
```

The AI plays A and never looked at B's second child. Applied across every layer,
the saving reduces the effective branching factor from about 7 toward about 3,
which is what keeps depth 9 responsive.

### The heuristic evaluation function

At the depth limit, a position that is not a finished game still needs a score.
`Heuristic.evaluate` slides a 4-cell window across every horizontal, vertical, and
diagonal line and scores each from the AI's perspective:

| Window contents (in a line of 4) | Score  |
|----------------------------------|:------:|
| 4 of ours                        | win    |
| 3 of ours + 1 empty              | `+100` |
| 2 of ours + 2 empty              | `+10`  |
| 3 of theirs + 1 empty (a threat) | `-120` |
| 2 of theirs + 2 empty            | `-8`   |
| mixed (both colors present)      | `0` (dead — can never be a four) |

There is also a small bonus (`+6` per piece) for the center column, whose cells
appear in the most potential fours. Blocking is weighted slightly heavier than
building (`-120` vs `+100`), so the AI prefers to defuse an opponent's open three
rather than extend its own.

### Difficulty and search depth

| Level  | Depth (plies) | Behavior                              |
|--------|:-------------:|---------------------------------------|
| Easy   |       3       | Sees immediate tactics only           |
| Medium |       5       | Blocks and sets up simple threats     |
| Hard   |       7       | Plans several moves ahead             |
| Insane |       9       | Very hard to beat; punishes mistakes  |

---

## Testing

```bash
mvn test
```

The suite covers the engine's core guarantees:

- **`WinDetectorTest`** — horizontal, vertical, and both diagonal wins; near-misses and gaps.
- **`BoardTest`** — gravity/stacking, `undo`, capacity, copies, and grid round-trips.
- **`HeuristicTest`** — window scoring, center bonus, and threat penalties (move scoring).
- **`MinimaxTest`** — takes an immediate win, blocks an immediate loss, prefers faster wins, and prunes correctly.

---

## License

Released under the MIT License. See [LICENSE](LICENSE) for the full text.
