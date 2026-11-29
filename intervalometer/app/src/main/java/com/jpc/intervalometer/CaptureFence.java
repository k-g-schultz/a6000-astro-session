package com.jpc.intervalometer;

/**
 * Correlates asynchronous Sony store callbacks with the capture and batch that
 * were active when the callback arrived.
 *
 * Sony invokes the listener outside the main looper. A callback token is
 * snapshotted there, then validated again on the main looper before it may
 * change counters or clear the in-flight marker. Abandoned captures also hold
 * a short quarantine before another capture may start, reducing ambiguity from
 * firmware callbacks that arrive only after cancellation.
 */
final class CaptureFence {
    static final class CallbackToken {
        final long batchGeneration;
        final long captureGeneration;
        final int storeSequence;

        CallbackToken(long batchGeneration, long captureGeneration, int storeSequence) {
            this.batchGeneration = batchGeneration;
            this.captureGeneration = captureGeneration;
            this.storeSequence = storeSequence;
        }
    }

    private long batchGeneration;
    private long nextCaptureGeneration;
    private long activeCaptureGeneration;
    private long guardUntilMs;
    private int lastStoreSequence = -1;

    synchronized void beginBatch() {
        batchGeneration++;
        activeCaptureGeneration = 0;
    }

    synchronized boolean canCapture(long nowMs) {
        return activeCaptureGeneration == 0 && nowMs >= guardUntilMs;
    }

    synchronized long beginCapture(long nowMs) {
        if (!canCapture(nowMs))
            throw new IllegalStateException("capture fence is busy or quarantined");
        activeCaptureGeneration = ++nextCaptureGeneration;
        return activeCaptureGeneration;
    }

    synchronized void reject(long captureGeneration) {
        if (activeCaptureGeneration == captureGeneration)
            activeCaptureGeneration = 0;
    }

    synchronized CallbackToken snapshotCallback(int storeSequence) {
        return new CallbackToken(batchGeneration, activeCaptureGeneration, storeSequence);
    }

    synchronized boolean accepts(CallbackToken token) {
        return token != null
                && token.captureGeneration != 0
                && token.batchGeneration == batchGeneration
                && token.captureGeneration == activeCaptureGeneration
                && (lastStoreSequence < 0 || token.storeSequence > lastStoreSequence);
    }

    synchronized void complete(CallbackToken token) {
        if (!accepts(token))
            throw new IllegalStateException("stale store callback");
        lastStoreSequence = token.storeSequence;
        activeCaptureGeneration = 0;
    }

    synchronized void abandon(long nowMs, long quarantineMs) {
        activeCaptureGeneration = 0;
        batchGeneration++;
        long deadline = nowMs + Math.max(0, quarantineMs);
        if (deadline > guardUntilMs)
            guardUntilMs = deadline;
    }

    synchronized boolean hasActiveCapture() {
        return activeCaptureGeneration != 0;
    }
}
