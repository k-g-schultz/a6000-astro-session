package com.jpc.intervalometer;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class AstroSessionWorkflowTest {
    @Test
    public void lightRunTransitionsToDarkPrompt() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(60, 20);

        assertEquals(AstroSessionWorkflow.Phase.READY, workflow.phase());
        assertEquals(60, workflow.beginLights());
        assertEquals(AstroSessionWorkflow.Phase.LIGHTS, workflow.phase());

        workflow.finishRun(true, 60, 60);

        assertEquals(AstroSessionWorkflow.Phase.DARKS_PROMPT, workflow.phase());
        assertEquals(60, workflow.lightFramesStored());
    }

    @Test
    public void darkRunCompletesTheSession() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(60, 20);
        workflow.beginLights();
        workflow.finishRun(true, 60, 60);

        assertEquals(20, workflow.beginDarks());
        assertEquals(AstroSessionWorkflow.Phase.DARKS, workflow.phase());

        workflow.finishRun(true, 20, 20);

        assertEquals(AstroSessionWorkflow.Phase.COMPLETE, workflow.phase());
        assertEquals(20, workflow.darkFramesStored());
        assertEquals(80, workflow.totalFramesStored());
    }

    @Test
    public void missingStoredFrameFailsInsteadOfAdvancing() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(60, 20);
        workflow.beginLights();

        workflow.finishRun(true, 60, 59);

        assertEquals(AstroSessionWorkflow.Phase.FAILED, workflow.phase());
        assertEquals(59, workflow.lightFramesStored());
    }

    @Test
    public void abortRequestedDuringFinalWriteOverridesEngineDone() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(10, 5);
        workflow.beginLights();

        workflow.requestAbort();
        workflow.finishRun(true, 10, 9);

        assertEquals(AstroSessionWorkflow.Phase.ABORTED, workflow.phase());
        assertTrue(workflow.abortRequested());
    }

    @Test
    public void zeroDarkPlanCompletesAfterLights() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(10, 0);
        workflow.beginLights();

        workflow.finishRun(true, 10, 10);

        assertEquals(AstroSessionWorkflow.Phase.COMPLETE, workflow.phase());
        assertFalse(workflow.needsDarks());
    }

    @Test
    public void abortedRunMarksTheSessionAborted() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(10, 5);
        workflow.beginLights();
        workflow.requestAbort();

        workflow.finishRun(false, 4, 3);

        assertEquals(AstroSessionWorkflow.Phase.ABORTED, workflow.phase());
        assertEquals(4, workflow.lightFramesFired());
        assertEquals(3, workflow.lightFramesStored());
    }

    @Test
    public void engineFailureIsNotMisreportedAsUserAbort() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(10, 5);
        workflow.beginLights();

        workflow.finishRun(false, 4, 3);

        assertEquals(AstroSessionWorkflow.Phase.FAILED, workflow.phase());
    }

    @Test
    public void excessStoreCallbacksFailSafelyInsteadOfCrashing() {
        AstroSessionWorkflow workflow = new AstroSessionWorkflow(5, 0);
        workflow.beginLights();

        workflow.finishRun(true, 5, 6);

        assertEquals(AstroSessionWorkflow.Phase.FAILED, workflow.phase());
        assertEquals(6, workflow.lightFramesStored());
    }

    @Test
    public void rejectsInvalidPlansAndTransitions() {
        assertThrows(IllegalArgumentException.class, () -> new AstroSessionWorkflow(0, 5));
        assertThrows(IllegalArgumentException.class, () -> new AstroSessionWorkflow(5, -1));

        AstroSessionWorkflow workflow = new AstroSessionWorkflow(5, 5);
        assertThrows(IllegalStateException.class, workflow::beginDarks);
        workflow.beginLights();
        assertThrows(IllegalStateException.class, workflow::beginLights);
        assertTrue(workflow.isCapturing());
    }
}
