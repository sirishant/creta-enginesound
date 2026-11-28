package com.nemesis.enginesound.audio;

import android.media.AudioFormat;
import android.media.AudioTrack;
import android.util.Log;

/**
 * Plays on the notification stream ({@link NaviBus#STREAM_ALERT}), the same
 * Android stream the SMS message tone uses. The micom gate that makes that
 * stream audible over media is opened by {@link NaviBus}.
 */
public final class CabinTrack {
    private static final String TAG = "EngineSound.audio";
    public static final int SAMPLE_RATE = 44100;

    private AudioTrack track;
    private String error = "";

    /**
     * Queue length. Upstream Engine Sound 1.2 (xwtk/hmg_nemesis 1467e54) cut it from ~200 ms to ~60 ms: every byte
     * queued is delay between the pedal and the speaker. Creta build: our stream goes through EQ Engine's 48 kHz
     * path, which upstream didn't run, so underruns are counted and logged, and after
     * {@link #UNDERRUNS_TO_GROW} of them within 10 s the track is reopened once with ~100 ms for the rest of the run.
     */
    private static final int BYTES_FAST = SAMPLE_RATE / 16 * 4, BYTES_SAFE = SAMPLE_RATE / 10 * 4;
    private static final int UNDERRUNS_TO_GROW = 5;
    private int queueBytes = BYTES_FAST;
    private long written;          // frames handed to the current track
    private int underruns, windowUnderruns, totalUnderruns;
    private long windowStart;

    public String error() {
        return error;
    }

    public boolean isOpen() {
        return track != null
                && track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING;
    }

    public boolean open() {
        if (isOpen()) return true;
        release();
        int min = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT);
        if (min < 1) {
            error = "no 44.1 stereo output";
            Log.e(TAG, error);
            return false;
        }
        int bytes = Math.max(min, queueBytes);
        written = 0;
        try {
            track = new AudioTrack(
                    NaviBus.STREAM_ALERT,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bytes,
                    AudioTrack.MODE_STREAM);
        } catch (Throwable t) {
            error = "AudioTrack: " + t.getClass().getSimpleName();
            Log.e(TAG, error, t);
            track = null;
            return false;
        }
        if (track.getState() != AudioTrack.STATE_INITIALIZED) {
            error = "AudioTrack not initialized";
            release();
            return false;
        }
        track.play();
        Log.i(TAG, "track open: " + (bytes * 1000 / (SAMPLE_RATE * 4)) + " ms queue (min " + min + " bytes)");
        error = "";
        return track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING;
    }

    /** {@code interleaved} length is frames*2. */
    public int write(short[] interleaved, int frames) {
        if (track == null || frames <= 0) return 0;
        checkUnderrun();
        int r = track.write(interleaved, 0, frames * 2);
        if (r > 0) written += r / 2;
        return r;
    }

    /** The track played everything it had before this write: an underrun (a gap the driver may hear). */
    private void checkUnderrun() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (windowStart == 0) windowStart = now;
        if (written > 0) {
            long head = track.getPlaybackHeadPosition() & 0xffffffffL;
            if (head >= written) { underruns++; windowUnderruns++; totalUnderruns++; }
        }
        if (now - windowStart < 10000) return;
        if (windowUnderruns > 0)
            Log.w(TAG, "underruns: " + windowUnderruns + " in the last " + (now - windowStart) / 1000 + " s ("
                    + totalUnderruns + " this run, queue " + (queueBytes * 1000 / (SAMPLE_RATE * 4)) + " ms)");
        boolean grow = windowUnderruns >= UNDERRUNS_TO_GROW && queueBytes < BYTES_SAFE;
        windowUnderruns = 0;
        windowStart = now;
        if (grow) {
            queueBytes = BYTES_SAFE;
            Log.w(TAG, "too many underruns at ~60 ms: reopening the track with ~100 ms");
            release();
            if (!open()) Log.e(TAG, "reopen failed: " + error);
        }
    }

    public void release() {
        if (track == null) return;
        try {
            track.pause();
            track.flush();
            track.release();
        } catch (Throwable ignored) {
        }
        track = null;
    }
}
