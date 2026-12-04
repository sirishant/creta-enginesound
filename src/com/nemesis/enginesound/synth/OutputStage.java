package com.nemesis.enginesound.synth;

/**
 * Creta build: the last step before the speaker. Level above 100% is boost (up to +12 dB at
 * 200%); a peak compressor (8:1 above -3 dBFS, ~2 ms attack, ~150 ms release) and a soft
 * ceiling (tanh from 0.85 up to 0.98 of full scale) keep the boosted sound from hard-clipping.
 * Up to 100% the voice itself is turned down, as upstream, and this stage is not used.
 */
public final class OutputStage {
    public static final int MAX_LEVEL = 200;
    static final float MAX_BOOST_DB = 12f;
    private static final float THRESHOLD = 0.7f;
    private static final float RATIO = 8f;
    private static final float KNEE = 0.85f;
    private static final float CEILING = 0.98f;
    private final float attack;
    private final float release;
    private float env = 1f;

    public OutputStage(int sampleRate) {
        attack = (float) (1 - Math.exp(-1.0 / (0.002 * sampleRate)));
        release = (float) (1 - Math.exp(-1.0 / (0.150 * sampleRate)));
    }

    /** Gain the voice renders with: the level up to 100%. */
    public static float voiceGain(int levelPercent) {
        return Math.max(0, Math.min(100, levelPercent)) / 100f;
    }

    /** Boost applied here: 1 up to 100%, then +12 dB at 200%. */
    public static float boost(int levelPercent) {
        int over = Math.max(0, Math.min(MAX_LEVEL, levelPercent) - 100);
        return (float) Math.pow(10, MAX_BOOST_DB * over / 100f / 20f);
    }

    public static float boostDb(int levelPercent) {
        return (float) (20 * Math.log10(boost(levelPercent)));
    }

    /** Interleaved stereo, in place. */
    public void process(short[] buf, int frames, float boost) {
        for (int i = 0; i < frames; i++) {
            int o = i * 2;
            float l = buf[o] / 32768f * boost;
            float r = buf[o + 1] / 32768f * boost;
            float peak = Math.max(Math.abs(l), Math.abs(r));
            float want = peak <= THRESHOLD ? 1f : (THRESHOLD + (peak - THRESHOLD) / RATIO) / peak;
            env += (want - env) * (want < env ? attack : release);
            buf[o] = toPcm(soft(l * env));
            buf[o + 1] = toPcm(soft(r * env));
        }
    }

    static float soft(float x) {
        float m = Math.abs(x);
        if (m <= KNEE) return x;
        float y = KNEE + (CEILING - KNEE) * (float) Math.tanh((m - KNEE) / (CEILING - KNEE));
        return x < 0 ? -y : y;
    }

    private static short toPcm(float x) {
        int v = Math.round(x * 32767f);
        return (short) (v > 32767 ? 32767 : v < -32768 ? -32768 : v);
    }
}
