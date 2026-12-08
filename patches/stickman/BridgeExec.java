package com.gathin.tvhome.stickman;

import android.content.Context;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Synchronous shell sessions over the asynchronous {@link Bridge} queue: the six launcher
 * operations that used to run on the old LocalAdbClient are sequential scripts (run a command,
 * read its output, decide the next one), so this adapts the bridge's FIFO + per-command
 * listener back into blocking {@code exec} calls.
 *
 * One session at a time (a fair lock): the bridge has a single result listener, and interleaved
 * scripts would race each other's outputs. While a session is open, {@link Bridge} carries this
 * class's listener. The Stage 2 manager UI (ManagerActivity) replaces the listener
 * deliberately while it is open — it is the bridge's primary consumer then, exactly as in the
 * original app — and hands it back through {@link #restoreListener()} when it closes; a
 * session that runs while the manager is open simply times out or fails fast, never corrupts.
 */
public final class BridgeExec {
    private BridgeExec() {}

    private static final ReentrantLock OP_LOCK = new ReentrantLock(true);
    private static final Object WAIT = new Object();
    private static String waitCmd, waitOut;
    private static boolean waitOk, waitDone, listenerReady;

    private static final Bridge.Listener EXEC_LISTENER = new Bridge.Listener() {
        @Override public void onResult(String cmd, String output, boolean ok) {
            synchronized (WAIT) {
                if (waitCmd != null && waitCmd.equals(cmd) && !waitDone) {
                    waitOut = output;
                    waitOk = ok;
                    waitDone = true;
                    WAIT.notifyAll();
                }
            }
        }
    };

    private static void installListener() {
        synchronized (WAIT) {
            if (listenerReady) return;
            listenerReady = true;
        }
        Bridge.setListener(EXEC_LISTENER);
    }

    /**
     * Puts this class's listener back on the bridge after the manager UI replaced it (see the
     * class javadoc). The next {@link #open} would reinstall it anyway; calling this on the
     * manager's way out keeps silent operations working without waiting for that.
     */
    public static void restoreListener() {
        synchronized (WAIT) { listenerReady = true; }
        Bridge.setListener(EXEC_LISTENER);
    }

    /** Opens a session, waiting for any session already in progress to finish first. */
    public static Session open(Context ctx, boolean fromBackground) {
        installListener();
        OP_LOCK.lock();
        return new Session(ctx.getApplicationContext(), fromBackground);
    }

    /**
     * Opens a session only if one becomes free within {@code waitMs}; null otherwise. Silent
     * callers use this so a long interactive operation never delays their fallback path.
     */
    public static Session tryOpen(Context ctx, boolean fromBackground, long waitMs) {
        installListener();
        try {
            if (!OP_LOCK.tryLock(waitMs, TimeUnit.MILLISECONDS)) return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
        return new Session(ctx.getApplicationContext(), fromBackground);
    }

    /** One serialized script run over the bridge. Not thread-safe: use from the opening thread. */
    public static final class Session implements AutoCloseable {
        private final Context ctx;
        private final boolean fromBackground;
        private boolean closed;

        private Session(Context ctx, boolean fromBackground) {
            this.ctx = ctx;
            this.fromBackground = fromBackground;
        }

        /**
         * Queues {@code cmd} on the bridge and blocks until the bridge reports its result.
         * Returns the command's combined output; throws IOException with the bridge's own
         * failure text when the command (or the run carrying it) failed.
         */
        public String exec(String cmd, long timeoutMs) throws IOException {
            if (closed) throw new IOException("Bridge session already closed");
            synchronized (WAIT) { waitCmd = cmd; waitOut = null; waitOk = false; waitDone = false; }
            long runMark = Bridge.lastResultAt;
            Bridge.run(ctx, cmd, fromBackground);
            long deadline = System.currentTimeMillis() + timeoutMs;
            synchronized (WAIT) {
                while (!waitDone) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) {
                        waitCmd = null;
                        throw new IOException("Bridge timed out running a command (last result: "
                            + Bridge.lastResult + ")");
                    }
                    // The worker clears the queue without notifying when a run dies before our
                    // command executes (VPN missing, ADB auth refused...): fail fast on that
                    // run's FAIL line instead of waiting out the whole timeout.
                    if (!Bridge.busy && Bridge.lastResultAt > runMark
                            && Bridge.lastResult != null && Bridge.lastResult.startsWith("FAIL")) {
                        String fail = Bridge.lastResult;
                        waitCmd = null;
                        throw new IOException(fail);
                    }
                    try {
                        WAIT.wait(Math.min(left, 400));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        waitCmd = null;
                        throw new IOException("Interrompido enquanto esperava a ponte");
                    }
                }
            }
            String out = waitOut;
            boolean ok = waitOk;
            synchronized (WAIT) { waitCmd = null; }
            if (!ok) {
                if (Bridge.VPN_BUSY.equals(out)) {
                    throw new IOException("Outra VPN está ativa; desconecte ela e tente de novo");
                }
                throw new IOException(out == null || out.isEmpty() ? "Bridge command failed" : out);
            }
            return out == null ? "" : out;
        }

        @Override public void close() {
            if (closed) return;
            closed = true;
            OP_LOCK.unlock();
        }
    }
}
