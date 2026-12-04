package com.nemesis.enginesound.synth;

/** Creta build: the output stage never clips, leaves quiet sound alone and boosts by the level. */
public final class OutputStageHostTest {
    public static void main(String[] args) {
        check(OutputStage.boost(0) == 1f && OutputStage.boost(100) == 1f, "no boost up to 100%");
        check(Math.abs(OutputStage.boostDb(200) - 12f) < 0.01f, "+12 dB at 200%");
        check(Math.abs(OutputStage.boostDb(150) - 6f) < 0.01f, "+6 dB at 150%");
        check(OutputStage.voiceGain(150) == 1f && OutputStage.voiceGain(70) == 0.7f, "voice gain");

        // Quiet sine (-20 dBFS) at 100%: passes unchanged.
        OutputStage s = new OutputStage(44100);
        short[] buf = sine(3277, 4410);
        short[] ref = buf.clone();
        s.process(buf, 4410, 1f);
        int diff = 0;
        for (int i = 0; i < buf.length; i++) diff = Math.max(diff, Math.abs(buf[i] - ref[i]));
        check(diff <= 1, "quiet sound unchanged (max diff " + diff + ")");

        // Full-scale square at 200% (+12 dB): never past the 0.98 ceiling, never wraps.
        s = new OutputStage(44100);
        buf = new short[44100 * 2];
        for (int i = 0; i < 44100; i++) {
            short v = (short) (((i / 50) & 1) == 0 ? 32767 : -32768);
            buf[i * 2] = v;
            buf[i * 2 + 1] = v;
        }
        s.process(buf, 44100, OutputStage.boost(200));
        int peak = 0;
        for (short v : buf) peak = Math.max(peak, Math.abs((int) v));
        check(peak <= Math.round(0.98f * 32767), "boosted peak " + peak + " under the ceiling");

        // -20 dBFS at +12 dB comes out about 12 dB louder (under the -3 dBFS threshold).
        s = new OutputStage(44100);
        buf = sine(3277, 4410);
        s.process(buf, 4410, OutputStage.boost(200));
        int p = 0;
        for (int i = 2000; i < buf.length; i++) p = Math.max(p, Math.abs((int) buf[i]));
        float gainDb = (float) (20 * Math.log10(p / 3277.0));
        check(gainDb > 11.5f && gainDb < 12.5f, "quiet sound boosted " + gainDb + " dB");
        System.out.println("output stage ok");
    }

    private static short[] sine(int amp, int frames) {
        short[] b = new short[frames * 2];
        for (int i = 0; i < frames; i++) {
            short v = (short) Math.round(amp * Math.sin(2 * Math.PI * 220 * i / 44100.0));
            b[i * 2] = v;
            b[i * 2 + 1] = v;
        }
        return b;
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
