package com.jpc.intervalometer;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class SessionManifestTest {
    @Test
    public void writesHeaderAndFrameIncrementally() throws Exception {
        File dir = Files.createTempDirectory("astro-manifest").toFile();
        SessionManifest manifest = SessionManifest.create(dir, 1700000000000L);

        manifest.appendFrame("LIGHT", 1, 5, "STORED", 1700000000123L,
                3210L, 42, "/DCIM/100MSDCF/DSC00001.ARW",
                "30 s", "ISO 1600", "F 2.8", "");

        List<String> lines = Files.readAllLines(manifest.file().toPath(), StandardCharsets.UTF_8);
        assertEquals(SessionManifest.HEADER, lines.get(0));
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).startsWith("FRAME," + manifest.sessionId() + ",LIGHT,1,5,STORED,"));
        assertTrue(lines.get(1).contains("/DCIM/100MSDCF/DSC00001.ARW"));
    }

    @Test
    public void escapesCommasQuotesAndNewlines() throws Exception {
        File dir = Files.createTempDirectory("astro-manifest-escape").toFile();
        SessionManifest manifest = SessionManifest.create(dir, 1700000000000L);

        manifest.appendEvent("NOTE", "cap, lens \"now\"\nthen press S2", 1700000000999L);

        String text = new String(Files.readAllBytes(manifest.file().toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("\"cap, lens \"\"now\"\" then press S2\""));
    }

    @Test
    public void partialStoreMetadataProducesBlankOrFilenameOnlyPath() {
        assertEquals("", SessionManifest.storePath("/DCIM/100MSDCF", null));
        assertEquals("", SessionManifest.storePath(null, null));
        assertEquals("DSC00001.ARW", SessionManifest.storePath(null, "DSC00001.ARW"));
        assertEquals(new File("/DCIM/100MSDCF", "DSC00001.ARW").getPath(),
                SessionManifest.storePath("/DCIM/100MSDCF", "DSC00001.ARW"));
    }

    @Test
    public void sameSecondSessionsUseDistinctFilesAndIds() throws Exception {
        File dir = Files.createTempDirectory("astro-manifest-collision").toFile();

        SessionManifest first = SessionManifest.create(dir, 1700000000000L);
        SessionManifest second = SessionManifest.create(dir, 1700000000000L);

        assertNotEquals(first.file().getName(), second.file().getName());
        assertNotEquals(first.sessionId(), second.sessionId());
        assertTrue(first.file().isFile());
        assertTrue(second.file().isFile());
    }
}
