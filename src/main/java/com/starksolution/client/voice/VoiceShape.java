package com.starksolution.client.voice;

/** Turns the plain voice of a computer into that of the assistant: a throat of the right size, a warmer tone, a touch of a small room around it. */
public final class VoiceShape {
    private static final float LOUDEST = 0.85F;
    private static final double TAIL = 0.3;
    /** Echoes of the room, in seconds, not multiples of each other. */
    private static final double[] ECHOES = {0.0297, 0.0371, 0.0411, 0.0437};

    private VoiceShape() {
    }

    /**
     * @param size how high it sounds against how it was said: below 1 a bigger throat, slower too
     * @return left and right, one after the other
     */
    public static float[] shape(float[] said, int rate, double size, boolean female) {
        float[] voice = stretch(trim(said), size);
        if (voice.length == 0) {
            return voice;
        }

        // The rumble goes, then what makes it sound boxed in; some breath comes back on top.
        filter(voice, Filter.highPass(rate, female ? 130.0 : 75.0));
        filter(voice, Filter.bell(rate, female ? 230.0 : 140.0, 0.8, female ? 2.0 : 3.5));
        filter(voice, Filter.bell(rate, female ? 600.0 : 420.0, 1.0, -3.0));
        filter(voice, Filter.bell(rate, female ? 2600.0 : 3000.0, 0.9, female ? 1.5 : 3.0));
        filter(voice, Filter.bell(rate, 6500.0, 1.2, female ? -2.5 : -1.0));
        level(voice, rate);
        return room(voice, rate);
    }

    /** Without the silence before and after. */
    private static float[] trim(float[] said) {
        int from = 0;
        int to = said.length;
        while (from < to && Math.abs(said[from]) < 0.004F) {
            from++;
        }

        while (to > from && Math.abs(said[to - 1]) < 0.004F) {
            to--;
        }

        return java.util.Arrays.copyOfRange(said, from, to);
    }

    /** Played faster or slower, as a record would be: the only way to change the size of a throat and not only the note it sings. */
    private static float[] stretch(float[] said, double by) {
        if (said.length < 4 || Math.abs(by - 1.0) < 1.0E-3) {
            return said;
        }

        float[] out = new float[(int)(said.length / by)];
        for (int i = 0; i < out.length; i++) {
            double at = i * by;
            int j = Math.min((int)at, said.length - 1);
            float t = (float)(at - j);
            float a = said[Math.max(0, j - 1)];
            float b = said[j];
            float c = said[Math.min(said.length - 1, j + 1)];
            float d = said[Math.min(said.length - 1, j + 2)];
            out[i] = b + 0.5F * t * (c - a + t * (2.0F * a - 5.0F * b + 4.0F * c - d + t * (3.0F * (b - c) + d - a)));
        }

        return out;
    }

    /** Quiet words come closer to the loud ones. */
    private static void level(float[] voice, int rate) {
        double rise = 1.0 - Math.exp(-1.0 / (0.005 * rate));
        double fall = 1.0 - Math.exp(-1.0 / (0.12 * rate));
        double now = 0.0;
        for (int i = 0; i < voice.length; i++) {
            double loud = Math.abs(voice[i]);
            now += (loud - now) * (loud > now ? rise : fall);
            if (now > 0.12) {
                voice[i] *= (float)Math.pow(now / 0.12, -0.4);
            }
        }
    }

    /** A second voice a hair behind the first, wide, and the walls of a small hall. */
    private static float[] room(float[] voice, int rate) {
        int length = voice.length + (int)(TAIL * rate);
        float[] out = new float[2 * length];
        for (int side = 0; side < 2; side++) {
            float[][] lines = new float[ECHOES.length][];
            float[] dull = new float[ECHOES.length];
            for (int i = 0; i < lines.length; i++) {
                lines[i] = new float[(int)((ECHOES[i] + side * 0.0007) * rate)];
            }

            for (int i = 0; i < length; i++) {
                float dry = at(voice, i);
                double behind = (0.013 + side * 0.004 + 0.0008 * Math.sin(2.0 * Math.PI * 0.6 * i / rate + side * Math.PI / 2.0)) * rate;
                int whole = (int)behind;
                float part = (float)(behind - whole);
                float second = at(voice, i - whole) * (1.0F - part) + at(voice, i - whole - 1) * part;
                float wet = 0.0F;
                for (int k = 0; k < lines.length; k++) {
                    int slot = i % lines[k].length;
                    float back = lines[k][slot];
                    wet += back;
                    dull[k] += (back - dull[k]) * 0.45F;
                    lines[k][slot] = dry + dull[k] * 0.55F;
                }

                out[2 * i + side] = dry + 0.16F * second + 0.035F * wet;
            }
        }

        float most = 0.0F;
        for (float each : out) {
            most = Math.max(most, Math.abs(each));
        }

        if (most > 1.0E-4F) {
            for (int i = 0; i < out.length; i++) {
                // The tail dies out before it is cut.
                float end = Math.min(1.0F, (length - i / 2) / (0.05F * rate));
                out[i] *= LOUDEST / most * end;
            }
        }

        return out;
    }

    private static float at(float[] voice, int i) {
        return i >= 0 && i < voice.length ? voice[i] : 0.0F;
    }

    private static void filter(float[] voice, Filter by) {
        double x1 = 0.0;
        double x2 = 0.0;
        double y1 = 0.0;
        double y2 = 0.0;
        for (int i = 0; i < voice.length; i++) {
            double x = voice[i];
            double y = by.b0 * x + by.b1 * x1 + by.b2 * x2 - by.a1 * y1 - by.a2 * y2;
            x2 = x1;
            x1 = x;
            y2 = y1;
            y1 = y;
            voice[i] = (float)y;
        }
    }

    private record Filter(double b0, double b1, double b2, double a1, double a2) {
        static Filter highPass(int rate, double frequency) {
            double w = 2.0 * Math.PI * frequency / rate;
            double alpha = Math.sin(w) / (2.0 * 0.707);
            double cos = Math.cos(w);
            double a0 = 1.0 + alpha;
            return new Filter((1.0 + cos) / 2.0 / a0, -(1.0 + cos) / a0, (1.0 + cos) / 2.0 / a0, -2.0 * cos / a0, (1.0 - alpha) / a0);
        }

        static Filter bell(int rate, double frequency, double width, double decibels) {
            double a = Math.pow(10.0, decibels / 40.0);
            double w = 2.0 * Math.PI * frequency / rate;
            double alpha = Math.sin(w) / (2.0 * width);
            double cos = Math.cos(w);
            double a0 = 1.0 + alpha / a;
            return new Filter((1.0 + alpha * a) / a0, -2.0 * cos / a0, (1.0 - alpha * a) / a0, -2.0 * cos / a0, (1.0 - alpha / a) / a0);
        }
    }
}
