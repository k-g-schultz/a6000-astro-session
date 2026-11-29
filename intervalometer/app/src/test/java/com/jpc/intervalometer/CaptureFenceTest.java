package com.jpc.intervalometer;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CaptureFenceTest {
    @Test
    public void normalCallbackCompletesOnlyItsActiveCapture() {
        CaptureFence fence = new CaptureFence();
        fence.beginBatch();
        long capture = fence.beginCapture(1000);

        CaptureFence.CallbackToken callback = fence.snapshotCallback(41);

        assertTrue(callback.captureGeneration == capture);
        assertTrue(fence.accepts(callback));
        fence.complete(callback);
        assertFalse(fence.hasActiveCapture());
        assertTrue(fence.canCapture(1001));
    }

    @Test
    public void callbackQueuedBeforeAbortCannotTouchNextBatch() {
        CaptureFence fence = new CaptureFence();
        fence.beginBatch();
        fence.beginCapture(1000);
        CaptureFence.CallbackToken stale = fence.snapshotCallback(41);

        fence.abandon(1100, 5000);
        fence.beginBatch();

        assertFalse(fence.accepts(stale));
        assertFalse(fence.canCapture(6099));
        assertTrue(fence.canCapture(6100));
        fence.beginCapture(6100);
        assertFalse(fence.accepts(stale));
    }

    @Test
    public void callbackWithoutAnActiveCaptureIsAlwaysStale() {
        CaptureFence fence = new CaptureFence();
        fence.beginBatch();

        CaptureFence.CallbackToken token = fence.snapshotCallback(1);

        assertNotNull(token);
        assertFalse(fence.accepts(token));
    }

    @Test
    public void duplicateOrOlderStoreSequenceCannotCompleteANewCapture() {
        CaptureFence fence = new CaptureFence();
        fence.beginBatch();
        fence.beginCapture(1000);
        CaptureFence.CallbackToken first = fence.snapshotCallback(50);
        fence.complete(first);

        fence.beginCapture(2000);
        CaptureFence.CallbackToken duplicate = fence.snapshotCallback(50);
        CaptureFence.CallbackToken older = fence.snapshotCallback(49);
        CaptureFence.CallbackToken next = fence.snapshotCallback(51);

        assertFalse(fence.accepts(duplicate));
        assertFalse(fence.accepts(older));
        assertTrue(fence.accepts(next));
    }

    @Test
    public void rejectedCameraCommandClearsOnlyTheMatchingCapture() {
        CaptureFence fence = new CaptureFence();
        fence.beginBatch();
        long capture = fence.beginCapture(1000);

        fence.reject(capture);

        assertFalse(fence.hasActiveCapture());
        assertTrue(fence.canCapture(1000));
    }
}
