package com.jpc.intervalometer;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Incremental, power-loss-friendly record of one guided light/dark session.
 *
 * Every append opens, flushes and closes the file. This costs little at astro
 * cadence and preserves completed rows if the camera loses power. Image files
 * are only named in the manifest; they are never moved or renamed.
 */
final class SessionManifest {
    static final String HEADER = "record_type,session_id,frame_type,frame_number,planned_frames,status,"
            + "fire_epoch_ms,store_delay_ms,store_sequence,filename,exposure,iso,aperture,details";

    private final File file;
    private final String sessionId;

    static SessionManifest create(File directory, long epochMs) throws IOException {
        if (!directory.isDirectory() && !directory.mkdirs())
            throw new IOException("cannot create manifest directory " + directory);
        String base = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date(epochMs));
        String id = base;
        File file = new File(directory, "SESSION-" + id + ".csv");
        int suffix = 2;
        while (file.exists()) {
            id = base + "-" + suffix++;
            file = new File(directory, "SESSION-" + id + ".csv");
        }
        return new SessionManifest(file, id);
    }

    private SessionManifest(File file, String sessionId) throws IOException {
        this.file = file;
        this.sessionId = sessionId;
        writeLine(HEADER, false);
    }

    File file() {
        return file;
    }

    String sessionId() {
        return sessionId;
    }

    synchronized void appendFrame(String frameType, int frameNumber, int plannedFrames,
                                  String status, long fireEpochMs, long storeDelayMs,
                                  int storeSequence, String filename, String exposure,
                                  String iso, String aperture, String details) throws IOException {
        writeLine(join(
                "FRAME", sessionId, frameType, String.valueOf(frameNumber),
                String.valueOf(plannedFrames), status, String.valueOf(fireEpochMs),
                storeDelayMs < 0 ? "" : String.valueOf(storeDelayMs),
                storeSequence < 0 ? "" : String.valueOf(storeSequence),
                filename, exposure, iso, aperture, details), true);
    }

    synchronized void appendEvent(String status, String details, long epochMs) throws IOException {
        writeLine(join("EVENT", sessionId, "", "", "", status,
                String.valueOf(epochMs), "", "", "", "", "", "", details), true);
    }

    private void writeLine(String line, boolean append) throws IOException {
        FileOutputStream stream = new FileOutputStream(file, append);
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(stream, "UTF-8"));
        try {
            writer.write(line);
            writer.newLine();
            writer.flush();
            stream.getFD().sync();
        } finally {
            writer.close();
        }
    }

    private static String join(String... fields) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0)
                out.append(',');
            out.append(csv(fields[i]));
        }
        return out.toString();
    }

    static String csv(String value) {
        if (value == null)
            return "";
        String clean = value.replace('\r', ' ').replace('\n', ' ');
        if (clean.indexOf(',') < 0 && clean.indexOf('"') < 0)
            return clean;
        return '"' + clean.replace("\"", "\"\"") + '"';
    }

    static String storePath(String directory, String filename) {
        if (filename == null || filename.length() == 0)
            return "";
        if (directory == null || directory.length() == 0)
            return filename;
        return new File(directory, filename).getPath();
    }
}
