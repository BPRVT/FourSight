/**
 * FourSight front end.
 *
 * The browser renders the board and detects wins for instant feedback, but the
 * *move choices* come from the Java minimax engine over POST /api/ai-move. The
 * board is modeled as a 6x7 grid where row 0 is the BOTTOM row (matching the
 * Java Board), and cells are 0 = empty, 1 = human, 2 = AI.
 */

const ROWS = 6;
const COLS = 7;
const EMPTY = 0;
const HUMAN = 1;
const AI = 2;

const boardEl = document.getElementById("board");
const statusEl = document.getElementById("status");
const difficultyEl = document.getElementById("difficulty");
const firstMoveEl = document.getElementById("first-move");
const newGameBtn = document.getElementById("new-game");

const stat = {
  depth: document.getElementById("stat-depth"),
  nodes: document.getElementById("stat-nodes"),
  time: document.getElementById("stat-time"),
  score: document.getElementById("stat-score"),
};

let grid = [];
let cells = []; // cells[row][col] -> DOM element
let busy = false; // true while the AI is thinking (input locked)
let gameOver = false;

function emptyGrid() {
  return Array.from({ length: ROWS }, () => Array(COLS).fill(EMPTY));
}

function buildBoard() {
  boardEl.innerHTML = "";
  cells = Array.from({ length: ROWS }, () => Array(COLS).fill(null));

  // Render top row first so the board reads top-to-bottom visually.
  for (let row = ROWS - 1; row >= 0; row--) {
    for (let col = 0; col < COLS; col++) {
      const cell = document.createElement("div");
      cell.className = "cell";
      cell.dataset.col = col;
      cell.setAttribute("role", "gridcell");
      cell.addEventListener("click", () => onColumnClick(col));
      cell.addEventListener("mouseenter", () => previewColumn(col, true));
      cell.addEventListener("mouseleave", () => previewColumn(col, false));
      boardEl.appendChild(cell);
      cells[row][col] = cell;
    }
  }
}

function previewColumn(col, on) {
  if (busy || gameOver) return;
  const row = nextOpenRow(col);
  if (row === -1) return;
  cells[row][col].classList.toggle("preview", on);
}

/** Lowest empty row in a column, or -1 if the column is full. */
function nextOpenRow(col) {
  for (let row = 0; row < ROWS; row++) {
    if (grid[row][col] === EMPTY) return row;
  }
  return -1;
}

function placeDisc(row, col, player) {
  grid[row][col] = player;
  const cell = cells[row][col];
  cell.classList.remove("preview");
  const disc = document.createElement("div");
  disc.className = `disc ${player === HUMAN ? "human" : "ai"}`;
  cell.appendChild(disc);
}

function setStatus(text, kind = "") {
  statusEl.textContent = text;
  statusEl.className = "status" + (kind ? " " + kind : "");
}

function lockBoard(locked) {
  boardEl.classList.toggle("locked", locked);
}

async function onColumnClick(col) {
  if (busy || gameOver) return;
  const row = nextOpenRow(col);
  if (row === -1) return;

  placeDisc(row, col, HUMAN);

  if (checkEnd(HUMAN)) return;

  await aiTurn();
}

async function aiTurn() {
  busy = true;
  lockBoard(true);
  setStatus("FourSight is thinking…");

  try {
    const res = await fetch("/api/ai-move", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        board: grid,
        aiPlayer: AI,
        difficulty: difficultyEl.value,
      }),
    });

    if (!res.ok) throw new Error(`Server returned ${res.status}`);
    const data = await res.json();
    renderTelemetry(data);

    if (data.column < 0) {
      finishDraw();
      return;
    }

    const row = nextOpenRow(data.column);
    placeDisc(row, data.column, AI);

    if (checkEnd(AI)) return;

    setStatus("Your move — drop a disc.");
  } catch (err) {
    setStatus("Could not reach the AI engine. Is the server running?", "lose");
    console.error(err);
  } finally {
    busy = false;
    lockBoard(false);
  }
}

function renderTelemetry(data) {
  stat.depth.textContent = data.depth;
  stat.nodes.textContent = data.nodesEvaluated.toLocaleString();
  stat.time.textContent = `${data.elapsedMs} ms`;
  stat.score.textContent = formatScore(data.score);
}

function formatScore(score) {
  if (score >= 900000) return "Win ▲";
  if (score <= -900000) return "Loss ▼";
  return score > 0 ? `+${score}` : `${score}`;
}

/** Returns true and ends the game if `player` just won or the board is full. */
function checkEnd(player) {
  const line = findWinningLine(player);
  if (line) {
    highlightWin(line);
    gameOver = true;
    lockBoard(true);
    if (player === HUMAN) {
      setStatus("You win! 🎉 Nicely played.", "win");
    } else {
      setStatus("FourSight wins. Try a lower difficulty?", "lose");
    }
    return true;
  }
  if (isFull()) {
    finishDraw();
    return true;
  }
  return false;
}

function finishDraw() {
  gameOver = true;
  lockBoard(true);
  setStatus("Draw — the board is full.", "draw");
}

function isFull() {
  return grid[ROWS - 1].every((v) => v !== EMPTY);
}

function highlightWin(line) {
  for (const [row, col] of line) {
    cells[row][col].classList.add("win");
  }
}

/**
 * Find four-in-a-row for `player`. Mirrors WinDetector.java so the UI can react
 * instantly without a round trip. Returns the four [row, col] cells or null.
 */
function findWinningLine(player) {
  const dirs = [
    [0, 1],
    [1, 0],
    [1, 1],
    [1, -1],
  ];
  for (let row = 0; row < ROWS; row++) {
    for (let col = 0; col < COLS; col++) {
      if (grid[row][col] !== player) continue;
      for (const [dr, dc] of dirs) {
        const line = [];
        for (let i = 0; i < 4; i++) {
          const r = row + i * dr;
          const c = col + i * dc;
          if (r < 0 || r >= ROWS || c < 0 || c >= COLS || grid[r][c] !== player) {
            break;
          }
          line.push([r, c]);
        }
        if (line.length === 4) return line;
      }
    }
  }
  return null;
}

async function newGame() {
  grid = emptyGrid();
  gameOver = false;
  busy = false;
  buildBoard();
  lockBoard(false);
  stat.depth.textContent = "—";
  stat.nodes.textContent = "—";
  stat.time.textContent = "—";
  stat.score.textContent = "—";

  if (firstMoveEl.value === "ai") {
    setStatus("FourSight opens…");
    await aiTurn();
  } else {
    setStatus("Your move — drop a disc.");
  }
}

newGameBtn.addEventListener("click", newGame);
newGame();
