package com.jpc.intervalometer;

/**
 * Pure session state for a guided astrophotography capture.
 *
 * The Android activity owns camera I/O. This class only decides which frame
 * batch comes next and retains the fired/stored counts for the final summary.
 */
public final class AstroSessionWorkflow {
    public enum Phase {
        READY,
        LIGHTS,
        DARKS_PROMPT,
        DARKS,
        COMPLETE,
        FAILED,
        ABORTED
    }

    private final int plannedLights;
    private final int plannedDarks;
    private Phase phase = Phase.READY;
    private int lightFramesFired;
    private int lightFramesStored;
    private int darkFramesFired;
    private int darkFramesStored;
    private boolean abortRequested;

    public AstroSessionWorkflow(int plannedLights, int plannedDarks) {
        if (plannedLights <= 0)
            throw new IllegalArgumentException("plannedLights must be positive");
        if (plannedDarks < 0)
            throw new IllegalArgumentException("plannedDarks cannot be negative");
        this.plannedLights = plannedLights;
        this.plannedDarks = plannedDarks;
    }

    public Phase phase() {
        return phase;
    }

    public int beginLights() {
        require(Phase.READY);
        abortRequested = false;
        phase = Phase.LIGHTS;
        return plannedLights;
    }

    public int beginDarks() {
        require(Phase.DARKS_PROMPT);
        abortRequested = false;
        phase = Phase.DARKS;
        return plannedDarks;
    }

    /** Marks the active batch as user/lifecycle-aborted, including its final-write gap. */
    public void requestAbort() {
        if (!isCapturing())
            throw new IllegalStateException("no capture batch is active");
        abortRequested = true;
    }

    public boolean abortRequested() {
        return abortRequested;
    }

    public void finishRun(boolean completed, int fired, int stored) {
        if (!isCapturing())
            throw new IllegalStateException("no capture batch is active");
        if (fired < 0 || stored < 0)
            throw new IllegalArgumentException("fired/stored counts cannot be negative");

        int target = currentTarget();
        boolean exact = fired == target && stored == target;
        Phase failedPhase = abortRequested ? Phase.ABORTED : Phase.FAILED;

        if (phase == Phase.LIGHTS) {
            lightFramesFired = fired;
            lightFramesStored = stored;
            phase = completed && !abortRequested && exact
                    ? (plannedDarks > 0 ? Phase.DARKS_PROMPT : Phase.COMPLETE)
                    : failedPhase;
        } else {
            darkFramesFired = fired;
            darkFramesStored = stored;
            phase = completed && !abortRequested && exact ? Phase.COMPLETE : failedPhase;
        }
    }

    public boolean isCapturing() {
        return phase == Phase.LIGHTS || phase == Phase.DARKS;
    }

    public boolean needsDarks() {
        return plannedDarks > 0;
    }

    public int currentTarget() {
        if (phase == Phase.LIGHTS)
            return plannedLights;
        if (phase == Phase.DARKS)
            return plannedDarks;
        return 0;
    }

    public String currentFrameLabel() {
        if (phase == Phase.LIGHTS)
            return "LIGHTS";
        if (phase == Phase.DARKS)
            return "DARKS";
        return "SESSION";
    }

    public int lightFramesFired() {
        return lightFramesFired;
    }

    public int lightFramesStored() {
        return lightFramesStored;
    }

    public int darkFramesFired() {
        return darkFramesFired;
    }

    public int darkFramesStored() {
        return darkFramesStored;
    }

    public int totalFramesStored() {
        return lightFramesStored + darkFramesStored;
    }

    private void require(Phase expected) {
        if (phase != expected)
            throw new IllegalStateException("expected " + expected + " but was " + phase);
    }
}
