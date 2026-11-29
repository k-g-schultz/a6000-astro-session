# a6000 Hardware Test Gate

Target: Sony ILCE-6000, firmware 3.21.

The project does not claim a6000 compatibility until this checklist passes on
the real body. Use a formatted spare SD card or copy all existing images off
the card first.

## Before installation

- [ ] Battery is charged; external/dummy power is preferred for long tests.
- [ ] Camera date/time are correct so logs and image times can be correlated.
- [ ] Image quality is RAW for the first round.
- [ ] Long Exposure NR is OFF.
- [ ] Focus mode is manual after focus is established.
- [ ] APK SHA-256 is recorded.
- [ ] `pmca-console info` identifies the expected camera.

## Round 1 — launch and one frame

- [ ] Install the debug APK with PMCA-RE.
- [ ] `Astro Session` appears separately from the upstream Intervalometer app.
- [ ] App launches and live view is visible.
- [ ] D-pad, ENTER, S1, S2 and TRASH are mapped correctly.
- [ ] SINGLE SHOT stores exactly one RAW file.
- [ ] `/ASTROSESSION/LOG.TXT` exists and contains the store callback.

## Round 2 — light frames only

Settings: 5 lights, darks OFF, 5-second interval, short shutter speed.

- [ ] Exactly five captures fire.
- [ ] Exactly five new RAW files exist.
- [ ] App reports `5/5` stored and `SESSION COMPLETE`.
- [ ] Any missing store is reported as `INCOMPLETE`, never complete.

## Round 3 — guided dark transition

Settings: 5 lights, 5 darks, 5-second interval.

- [ ] Exactly five light files are written before the prompt.
- [ ] Camera remains awake at the cap-lens prompt.
- [ ] Half-pressing/full-pressing S2 at the prompt does not refocus.
- [ ] After capping the lens, S2 starts the dark batch without changing exposure.
- [ ] Exactly five additional RAW files are written.
- [ ] Final summary reports lights `5/5`, darks `5/5`, total `10`.
- [ ] One session CSV contains five `LIGHT`, five `DARK`, and a completion event.
- [ ] Every stored row maps to the correct card file, or filename is explicitly blank.

## Round 4 — abort and lifecycle safety

- [ ] S2 abort during initial delay returns an aborted summary.
- [ ] S2 abort during an exposure safely ends the capture.
- [ ] S2 abort during the final-write gap does not report completion.
- [ ] A new run waits through the 30-second stale-store quarantine after abort.
- [ ] TRASH during a run stops at the current stage.
- [ ] Leaving the app during a run ends any BULB exposure and releases the camera.
- [ ] Re-entering the app after a pause starts from a clean config screen.
- [ ] Power-saving mode restarts preview after every abort path.

## Round 5 — long exposure

- [ ] 30-second timed sequence: 3 lights + 3 darks, exact file counts.
- [ ] Timed BULB sequence: 2 lights + 2 darks, exact file counts.
- [ ] No capture overlaps a card write.
- [ ] Camera remains responsive after the sequence and after app exit.

## Evidence to retain

- APK filename and SHA-256.
- Full `/ASTROSESSION/LOG.TXT`.
- SD card file listing with timestamps and sizes.
- Camera settings used for each round.
- Any freeze/reboot, rejected capture, missing store callback or count mismatch.
