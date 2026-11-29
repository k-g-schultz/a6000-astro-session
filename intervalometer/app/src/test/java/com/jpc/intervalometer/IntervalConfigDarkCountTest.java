package com.jpc.intervalometer;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class IntervalConfigDarkCountTest {
    @Test
    public void darkCountSlotsIncludeOffAndPracticalPresets() {
        assertEquals(0, IntervalConfig.darkCountForSlot(0));
        assertEquals(20, IntervalConfig.darkCountForSlot(4));
        assertEquals(100, IntervalConfig.darkCountForSlot(9));
    }

    @Test
    public void darkCountSlotNavigationWrapsAndRejectsCorruptIndices() {
        assertEquals(0, IntervalConfig.nextDarkCountSlot(9, 1));
        assertEquals(9, IntervalConfig.nextDarkCountSlot(0, -1));
        assertEquals(0, IntervalConfig.darkCountForSlot(-1));
        assertEquals(0, IntervalConfig.darkCountForSlot(99));
    }
}
