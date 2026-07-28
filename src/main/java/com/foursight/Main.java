package com.foursight;

import com.foursight.engine.Board;
import com.foursight.engine.Difficulty;
import com.foursight.engine.Minimax;
import com.foursight.web.MoveRequest;
import com.foursight.web.MoveResponse;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;

/**
 * FourSight entry point.
 *
 * <p>Boots an embedded Javalin server that:
 * <ul>
 *   <li>serves the static UI from {@code src/main/resources/public}, and</li>
 *   <li>exposes {@code POST /api/ai-move}, which runs the Java minimax engine and
 *       returns the AI's chosen column plus search telemetry.</li>
 * </ul>
 *
 * <p>Port defaults to 7070 and can be overridden with the {@code PORT} env var.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        int port = resolvePort();

        Javalin app = Javalin.create(config -> {
            // Serve everything under /public on the classpath at the web root.
            config.staticFiles.add("/public");
            config.showJavalinBanner = false;
        });

        app.get("/api/health", ctx -> ctx.result("ok"));

        app.post("/api/ai-move", ctx -> {
            MoveRequest req = ctx.bodyAsClass(MoveRequest.class);
            MoveResponse res = computeMove(req);
            ctx.json(res);
        });

        app.exception(IllegalArgumentException.class, (e, ctx) ->
                ctx.status(HttpStatus.BAD_REQUEST).json(new ErrorBody(e.getMessage())));
        app.exception(IllegalStateException.class, (e, ctx) ->
                ctx.status(HttpStatus.BAD_REQUEST).json(new ErrorBody(e.getMessage())));

        app.start(port);
        System.out.println("FourSight is live -> http://localhost:" + port);
    }

    /** Runs the engine for a single request. Package-visible for testing. */
    static MoveResponse computeMove(MoveRequest req) {
        Board board = Board.fromGrid(req.board());

        int aiPlayer = req.aiPlayer() == 1 ? 1 : 2;
        int depth = req.depth() > 0
                ? req.depth()
                : Difficulty.fromString(req.difficulty()).depth();

        long start = System.nanoTime();
        Minimax.Result result = new Minimax().search(board, aiPlayer, depth);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        return new MoveResponse(
                result.column(),
                result.score(),
                result.depth(),
                result.nodesEvaluated(),
                elapsedMs);
    }

    private static int resolvePort() {
        String env = System.getenv("PORT");
        if (env != null && !env.isBlank()) {
            try {
                return Integer.parseInt(env.trim());
            } catch (NumberFormatException ignored) {
                // fall through to default
            }
        }
        return 7070;
    }

    private record ErrorBody(String error) {
    }
}
