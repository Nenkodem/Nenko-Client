/*
 * Java port of RNNoise 0.1.1 (https://github.com/xiph/rnnoise), with a 16 kHz wrapper.
 * Copyright (c) 2017 Mozilla, 2007-2017 Jean-Marc Valin, 2005-2017 Xiph.Org Foundation,
 * 2003-2004 Mark Borgerding, 2018 Gregor Richards. BSD 3-Clause License, full text in
 * assets/nenkoclient/rnnoise/COPYING.txt
 */
package pl.nenko.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/**
 * Tlumienie szumow mikrofonu (RNNoise w czystej Javie, bez bibliotek natywnych). Model dziala na 48 kHz i ramkach
 * 10 ms, a rozmowy na 16 kHz, wiec dzwiek jest po drodze przeprobkowany. Jeden obiekt na jeden strumien.
 */
public final class NoiseSuppressor {
    private static final int FRAME = 480;
    private static final int WINDOW = 2 * FRAME;
    private static final int FREQ = FRAME + 1;
    private static final int PITCH_MIN = 60;
    private static final int PITCH_MAX = 768;
    private static final int PITCH_FRAME = 960;
    private static final int PITCH_BUF = PITCH_MAX + PITCH_FRAME;
    private static final int BANDS = 22;
    private static final int CEPS_MEM = 8;
    private static final int DELTA = 6;
    private static final int FEATURES = BANDS + 3 * DELTA + 2;
    private static final int[] EBAND = {0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 12, 14, 16, 20, 24, 28, 34, 40, 48, 60, 78, 100};
    private static final int[] SECOND_CHECK = {0, 0, 3, 2, 3, 2, 5, 2, 3, 2, 3, 2, 5, 2, 3, 2};

    private static final float[] HALF_WINDOW = new float[FRAME];
    private static final float[] DCT = new float[BANDS * BANDS];
    private static final float[] COS = new float[WINDOW];
    private static final float[] SIN = new float[WINDOW];
    /** Filtr dolnoprzepustowy (48 kHz, odciecie 7,6 kHz) do przeprobkowania 16 <-> 48 kHz. */
    private static final float[] FIR = new float[72];
    private static final Layer[] MODEL = load();

    static {
        for (int i = 0; i < FRAME; i++) {
            double s = Math.sin(.5 * Math.PI * (i + .5) / FRAME);
            HALF_WINDOW[i] = (float) Math.sin(.5 * Math.PI * s * s);
        }
        for (int i = 0; i < BANDS; i++) {
            for (int j = 0; j < BANDS; j++) {
                DCT[i * BANDS + j] = (float) (Math.cos((i + .5) * j * Math.PI / BANDS) * (j == 0 ? Math.sqrt(.5) : 1));
            }
        }
        for (int i = 0; i < WINDOW; i++) {
            COS[i] = (float) Math.cos(2 * Math.PI * i / WINDOW);
            SIN[i] = (float) -Math.sin(2 * Math.PI * i / WINDOW);
        }
        double sum = 0;
        double[] h = new double[FIR.length];
        for (int i = 0; i < h.length; i++) {
            double t = i - (h.length - 1) / 2.0;
            double x = 2 * 7600.0 / 48000.0 * t;
            double sinc = x == 0 ? 1 : Math.sin(Math.PI * x) / (Math.PI * x);
            double w = .42 - .5 * Math.cos(2 * Math.PI * i / (h.length - 1)) + .08 * Math.cos(4 * Math.PI * i / (h.length - 1));
            h[i] = sinc * w;
            sum += h[i];
        }
        for (int i = 0; i < h.length; i++) {
            FIR[i] = (float) (h[i] / sum);
        }
    }

    private record Layer(int inputs, int neurons, int activation, byte[] bias, byte[] weights, byte[] recurrent) {
    }

    private static Layer[] load() {
        try (InputStream in = NoiseSuppressor.class.getResourceAsStream("/assets/nenkoclient/rnnoise/model.bin")) {
            Layer[] layers = new Layer[6];
            for (int l = 0; l < layers.length && in != null; l++) {
                int inputs = in.read();
                int n = in.read();
                int activation = in.read();
                boolean gru = l == 1 || l == 3 || l == 4;
                int gates = gru ? 3 : 1;
                byte[] bias = in.readNBytes(n * gates);
                byte[] weights = in.readNBytes(inputs * n * gates);
                byte[] recurrent = gru ? in.readNBytes(n * n * gates) : null;
                layers[l] = new Layer(inputs, n, activation, bias, weights, recurrent);
            }
            return in == null ? null : layers;
        } catch (IOException e) {
            return null;
        }
    }

    public static boolean available() {
        return MODEL != null;
    }

    private final float[] analysisMem = new float[FRAME];
    private final float[][] cepstral = new float[CEPS_MEM][BANDS];
    private int memid;
    private final float[] synthesisMem = new float[FRAME];
    private final float[] pitchBuf = new float[PITCH_BUF];
    private float lastGain;
    private int lastPeriod;
    private final float[] hpMem = new float[2];
    private final float[] lastG = new float[BANDS];
    private final float[] vadState = new float[24];
    private final float[] noiseState = new float[48];
    private final float[] denoiseState = new float[96];
    private final float[] upHistory = new float[FIR.length / 3];
    private final float[] downHistory = new float[FIR.length];

    /** Odszumia w miejscu ramke PCM 16 kHz mono (16 bit, little endian); dlugosc to wielokrotnosc 320 bajtow. */
    public void process16k(byte[] pcm) {
        float[] frame = new float[FRAME];
        float[] out = new float[FRAME];
        for (int start = 0; start + 320 <= pcm.length; start += 320) {
            for (int i = 0; i < 160; i++) {
                short s = (short) ((pcm[start + 2 * i] & 0xFF) | (pcm[start + 2 * i + 1] << 8));
                System.arraycopy(upHistory, 1, upHistory, 0, upHistory.length - 1);
                upHistory[upHistory.length - 1] = s;
                for (int phase = 0; phase < 3; phase++) {
                    float sum = 0;
                    for (int k = 0; k < upHistory.length; k++) {
                        sum += FIR[3 * k + phase] * upHistory[upHistory.length - 1 - k];
                    }
                    frame[3 * i + phase] = 3 * sum;
                }
            }
            processFrame(out, frame);
            for (int i = 0; i < 160; i++) {
                System.arraycopy(downHistory, 3, downHistory, 0, downHistory.length - 3);
                System.arraycopy(out, 3 * i, downHistory, downHistory.length - 3, 3);
                float sum = 0;
                for (int k = 0; k < FIR.length; k++) {
                    sum += FIR[k] * downHistory[k];
                }
                int s = Math.max(-32768, Math.min(32767, Math.round(sum)));
                pcm[start + 2 * i] = (byte) s;
                pcm[start + 2 * i + 1] = (byte) (s >> 8);
            }
        }
    }

    /** Jedna ramka 480 probek 48 kHz w skali 16 bit (jak rnnoise_process_frame). */
    void processFrame(float[] out, float[] in) {
        float[] x = new float[FRAME];
        for (int i = 0; i < FRAME; i++) {
            float xi = in[i];
            float yi = in[i] + hpMem[0];
            hpMem[0] = (float) (hpMem[1] + (-2 * (double) xi - -1.99599f * (double) yi));
            hpMem[1] = (float) (1 * (double) xi - 0.99600f * (double) yi);
            x[i] = yi;
        }
        float[] re = new float[WINDOW];
        float[] im = new float[WINDOW];
        float[] pre = new float[WINDOW];
        float[] pim = new float[WINDOW];
        float[] ex = new float[BANDS];
        float[] ep = new float[BANDS];
        float[] exp = new float[BANDS];
        float[] features = new float[FEATURES];
        boolean silence = features(x, re, im, pre, pim, ex, ep, exp, features);
        if (!silence) {
            float[] g = network(features);
            pitchFilter(re, im, pre, pim, ex, ep, exp, g);
            for (int i = 0; i < BANDS; i++) {
                g[i] = Math.max(g[i], .6f * lastG[i]);
                lastG[i] = g[i];
            }
            float[] gf = interpolate(g);
            for (int i = 0; i < FREQ; i++) {
                re[i] *= gf[i];
                im[i] *= gf[i];
            }
        }
        synthesis(out, re, im);
    }

    private static void window(float[] x) {
        for (int i = 0; i < FRAME; i++) {
            x[i] *= HALF_WINDOW[i];
            x[WINDOW - 1 - i] *= HALF_WINDOW[i];
        }
    }

    /** FFT rzeczywistego okna; wynik (pierwsze FREQ prazkow) podzielony przez dlugosc, jak w kiss_fft z Opusa. */
    private static void forward(float[] in, float[] re, float[] im) {
        fft(in, new float[WINDOW], 0, 1, re, im, 0, WINDOW);
        for (int i = 0; i < WINDOW; i++) {
            re[i] /= WINDOW;
            im[i] /= WINDOW;
        }
    }

    /** Zespolone FFT o mieszanej podstawie (960 = 2^6 * 3 * 5). */
    private static void fft(float[] inRe, float[] inIm, int off, int stride, float[] re, float[] im, int out, int n) {
        if (n == 1) {
            re[out] = inRe[off];
            im[out] = inIm[off];
            return;
        }
        int p = n % 2 == 0 ? 2 : n % 3 == 0 ? 3 : 5;
        int m = n / p;
        for (int q = 0; q < p; q++) {
            fft(inRe, inIm, off + q * stride, stride * p, re, im, out + q * m, m);
        }
        int step = WINDOW / n;
        float[] tr = new float[p];
        float[] ti = new float[p];
        for (int k = 0; k < m; k++) {
            for (int q = 0; q < p; q++) {
                tr[q] = re[out + q * m + k];
                ti[q] = im[out + q * m + k];
            }
            for (int r = 0; r < p; r++) {
                int f = k + r * m;
                float sr = 0;
                float si = 0;
                for (int q = 0; q < p; q++) {
                    int w = (int) ((long) q * f * step % WINDOW);
                    sr += tr[q] * COS[w] - ti[q] * SIN[w];
                    si += tr[q] * SIN[w] + ti[q] * COS[w];
                }
                re[out + f] = sr;
                im[out + f] = si;
            }
        }
    }

    private void synthesis(float[] out, float[] re, float[] im) {
        float[] fullRe = Arrays.copyOf(re, WINDOW);
        float[] fullIm = Arrays.copyOf(im, WINDOW);
        for (int i = FREQ; i < WINDOW; i++) {
            fullRe[i] = fullRe[WINDOW - i];
            fullIm[i] = -fullIm[WINDOW - i];
        }
        float[] yr = new float[WINDOW];
        float[] yi = new float[WINDOW];
        fft(fullRe, fullIm, 0, 1, yr, yi, 0, WINDOW);
        float[] x = new float[WINDOW];
        // wynik odwrotnej transformaty to FFT w odwroconej kolejnosci
        x[0] = yr[0];
        for (int i = 1; i < WINDOW; i++) {
            x[i] = yr[WINDOW - i];
        }
        window(x);
        for (int i = 0; i < FRAME; i++) {
            out[i] = x[i] + synthesisMem[i];
        }
        System.arraycopy(x, FRAME, synthesisMem, 0, FRAME);
    }

    private static void bandCorr(float[] out, float[] ar, float[] ai, float[] br, float[] bi) {
        Arrays.fill(out, 0f);
        for (int i = 0; i < BANDS - 1; i++) {
            int size = (EBAND[i + 1] - EBAND[i]) << 2;
            for (int j = 0; j < size; j++) {
                float frac = (float) j / size;
                int k = (EBAND[i] << 2) + j;
                float tmp = ar[k] * br[k] + ai[k] * bi[k];
                out[i] += (1 - frac) * tmp;
                out[i + 1] += frac * tmp;
            }
        }
        out[0] *= 2;
        out[BANDS - 1] *= 2;
    }

    private static float[] interpolate(float[] bands) {
        float[] g = new float[FREQ];
        for (int i = 0; i < BANDS - 1; i++) {
            int size = (EBAND[i + 1] - EBAND[i]) << 2;
            for (int j = 0; j < size; j++) {
                float frac = (float) j / size;
                g[(EBAND[i] << 2) + j] = (1 - frac) * bands[i] + frac * bands[i + 1];
            }
        }
        return g;
    }

    private static void dct(float[] out, float[] in) {
        for (int i = 0; i < BANDS; i++) {
            float sum = 0;
            for (int j = 0; j < BANDS; j++) {
                sum += in[j] * DCT[j * BANDS + i];
            }
            out[i] = (float) (sum * Math.sqrt(2. / 22));
        }
    }

    private boolean features(float[] in, float[] re, float[] im, float[] pre, float[] pim, float[] ex, float[] ep,
                             float[] exp, float[] features) {
        float[] x = new float[WINDOW];
        System.arraycopy(analysisMem, 0, x, 0, FRAME);
        System.arraycopy(in, 0, x, FRAME, FRAME);
        System.arraycopy(in, 0, analysisMem, 0, FRAME);
        window(x);
        forward(x, re, im);
        bandCorr(ex, re, im, re, im);

        System.arraycopy(pitchBuf, FRAME, pitchBuf, 0, PITCH_BUF - FRAME);
        System.arraycopy(in, 0, pitchBuf, PITCH_BUF - FRAME, FRAME);
        float[] low = new float[PITCH_BUF >> 1];
        downsample(pitchBuf, low);
        int pitch = PITCH_MAX - pitchSearch(low, PITCH_MAX >> 1, PITCH_FRAME, PITCH_MAX - 3 * PITCH_MIN);
        pitch = removeDoubling(low, pitch);

        float[] p = new float[WINDOW];
        System.arraycopy(pitchBuf, PITCH_BUF - WINDOW - pitch, p, 0, WINDOW);
        window(p);
        forward(p, pre, pim);
        bandCorr(ep, pre, pim, pre, pim);
        bandCorr(exp, re, im, pre, pim);
        for (int i = 0; i < BANDS; i++) {
            exp[i] = (float) (exp[i] / Math.sqrt(.001 + ex[i] * ep[i]));
        }
        float[] tmp = new float[BANDS];
        dct(tmp, exp);
        System.arraycopy(tmp, 0, features, BANDS + 2 * DELTA, DELTA);
        features[BANDS + 2 * DELTA] -= 1.3f;
        features[BANDS + 2 * DELTA + 1] -= .9f;
        features[BANDS + 3 * DELTA] = .01f * (pitch - 300);
        float[] ly = new float[BANDS];
        float logMax = -2;
        float follow = -2;
        float energy = 0;
        for (int i = 0; i < BANDS; i++) {
            ly[i] = (float) Math.log10(1e-2 + ex[i]);
            ly[i] = (float) Math.max(logMax - 7, Math.max(follow - 1.5, ly[i]));
            logMax = Math.max(logMax, ly[i]);
            follow = (float) Math.max(follow - 1.5, ly[i]);
            energy += ex[i];
        }
        if (energy < .04f) {
            // cisza: nie ruszamy stanu sieci
            Arrays.fill(features, 0f);
            return true;
        }
        float[] dctOut = new float[BANDS];
        dct(dctOut, ly);
        System.arraycopy(dctOut, 0, features, 0, BANDS);
        features[0] -= 12;
        features[1] -= 4;
        float[] c0 = cepstral[memid];
        float[] c1 = cepstral[(memid + CEPS_MEM - 1) % CEPS_MEM];
        float[] c2 = cepstral[(memid + CEPS_MEM - 2) % CEPS_MEM];
        System.arraycopy(features, 0, c0, 0, BANDS);
        memid = (memid + 1) % CEPS_MEM;
        for (int i = 0; i < DELTA; i++) {
            features[i] = c0[i] + c1[i] + c2[i];
            features[BANDS + i] = c0[i] - c2[i];
            features[BANDS + DELTA + i] = c0[i] - 2 * c1[i] + c2[i];
        }
        float variability = 0;
        for (int i = 0; i < CEPS_MEM; i++) {
            float min = 1e15f;
            for (int j = 0; j < CEPS_MEM; j++) {
                float dist = 0;
                for (int k = 0; k < BANDS; k++) {
                    float d = cepstral[i][k] - cepstral[j][k];
                    dist += d * d;
                }
                if (j != i) {
                    min = Math.min(min, dist);
                }
            }
            variability += min;
        }
        features[BANDS + 3 * DELTA + 1] = variability / CEPS_MEM - 2.1f;
        return false;
    }

    private static void pitchFilter(float[] re, float[] im, float[] pre, float[] pim, float[] ex, float[] ep,
                                    float[] exp, float[] g) {
        float[] r = new float[BANDS];
        for (int i = 0; i < BANDS; i++) {
            if (exp[i] > g[i]) {
                r[i] = 1;
            } else {
                r[i] = (float) (exp[i] * exp[i] * (1 - g[i] * g[i]) / (.001 + g[i] * g[i] * (1 - exp[i] * exp[i])));
            }
            r[i] = (float) Math.sqrt(Math.min(1, Math.max(0, r[i])));
            r[i] *= (float) Math.sqrt(ex[i] / (1e-8 + ep[i]));
        }
        float[] rf = interpolate(r);
        for (int i = 0; i < FREQ; i++) {
            re[i] += rf[i] * pre[i];
            im[i] += rf[i] * pim[i];
        }
        float[] energy = new float[BANDS];
        bandCorr(energy, re, im, re, im);
        float[] norm = new float[BANDS];
        for (int i = 0; i < BANDS; i++) {
            norm[i] = (float) Math.sqrt(ex[i] / (1e-8 + energy[i]));
        }
        float[] nf = interpolate(norm);
        for (int i = 0; i < FREQ; i++) {
            re[i] *= nf[i];
            im[i] *= nf[i];
        }
    }

    // ---------- ton podstawowy (pitch) ----------

    private static void downsample(float[] x, float[] low) {
        int n = x.length >> 1;
        for (int i = 1; i < n; i++) {
            low[i] = .5f * (.5f * (x[2 * i - 1] + x[2 * i + 1]) + x[2 * i]);
        }
        low[0] = .5f * (.5f * x[1] + x[0]);
        float[] ac = new float[5];
        for (int k = 0; k <= 4; k++) {
            float d = 0;
            for (int i = k; i < n; i++) {
                d += low[i] * low[i - k];
            }
            ac[k] = d;
        }
        ac[0] *= 1.0001f;
        for (int i = 1; i <= 4; i++) {
            ac[i] -= ac[i] * (.008f * i) * (.008f * i);
        }
        float[] lpc = new float[4];
        float error = ac[0];
        if (ac[0] != 0) {
            for (int i = 0; i < 4; i++) {
                float rr = 0;
                for (int j = 0; j < i; j++) {
                    rr += lpc[j] * ac[i - j];
                }
                rr += ac[i + 1];
                float r = -rr / error;
                lpc[i] = r;
                for (int j = 0; j < (i + 1) >> 1; j++) {
                    float a = lpc[j];
                    float b = lpc[i - 1 - j];
                    lpc[j] = a + r * b;
                    lpc[i - 1 - j] = b + r * a;
                }
                error -= r * r * error;
                if (error < .001f * ac[0]) {
                    break;
                }
            }
        }
        float tmp = 1;
        for (int i = 0; i < 4; i++) {
            tmp *= .9f;
            lpc[i] *= tmp;
        }
        float c = .8f;
        float[] num = {lpc[0] + c, lpc[1] + c * lpc[0], lpc[2] + c * lpc[1], lpc[3] + c * lpc[2], c * lpc[3]};
        float[] mem = new float[5];
        for (int i = 0; i < n; i++) {
            float sum = low[i];
            for (int k = 0; k < 5; k++) {
                sum += num[k] * mem[k];
            }
            System.arraycopy(mem, 0, mem, 1, 4);
            mem[0] = low[i];
            low[i] = sum;
        }
    }

    private static float inner(float[] a, int ao, float[] b, int bo, int n) {
        float sum = 0;
        for (int i = 0; i < n; i++) {
            sum += a[ao + i] * b[bo + i];
        }
        return sum;
    }

    private static int[] bestPitch(float[] xcorr, float[] y, int len, int maxPitch) {
        float syy = 1;
        float[] num = {-1, -1};
        float[] den = {0, 0};
        int[] best = {0, 1};
        for (int j = 0; j < len; j++) {
            syy += y[j] * y[j];
        }
        for (int i = 0; i < maxPitch; i++) {
            if (xcorr[i] > 0) {
                float x16 = xcorr[i] * 1e-12f;
                float n = x16 * x16;
                if (n * den[1] > num[1] * syy) {
                    if (n * den[0] > num[0] * syy) {
                        num[1] = num[0];
                        den[1] = den[0];
                        best[1] = best[0];
                        num[0] = n;
                        den[0] = syy;
                        best[0] = i;
                    } else {
                        num[1] = n;
                        den[1] = syy;
                        best[1] = i;
                    }
                }
            }
            syy += y[i + len] * y[i + len] - y[i] * y[i];
            syy = Math.max(1, syy);
        }
        return best;
    }

    /** x = buf od xOff, y = buf od zera. */
    private static int pitchSearch(float[] buf, int xOff, int len, int maxPitch) {
        int lag = len + maxPitch;
        float[] x4 = new float[len >> 2];
        float[] y4 = new float[lag >> 2];
        float[] xcorr = new float[maxPitch >> 1];
        for (int j = 0; j < len >> 2; j++) {
            x4[j] = buf[xOff + 2 * j];
        }
        for (int j = 0; j < lag >> 2; j++) {
            y4[j] = buf[2 * j];
        }
        for (int i = 0; i < maxPitch >> 2; i++) {
            xcorr[i] = inner(x4, 0, y4, i, len >> 2);
        }
        int[] best = bestPitch(xcorr, y4, len >> 2, maxPitch >> 2);
        for (int i = 0; i < maxPitch >> 1; i++) {
            xcorr[i] = 0;
            if (Math.abs(i - 2 * best[0]) > 2 && Math.abs(i - 2 * best[1]) > 2) {
                continue;
            }
            xcorr[i] = Math.max(-1, inner(buf, xOff, buf, i, len >> 1));
        }
        best = bestPitch(xcorr, buf, len >> 1, maxPitch >> 1);
        int offset = 0;
        if (best[0] > 0 && best[0] < (maxPitch >> 1) - 1) {
            float a = xcorr[best[0] - 1];
            float b = xcorr[best[0]];
            float c = xcorr[best[0] + 1];
            if ((c - a) > .7f * (b - a)) {
                offset = 1;
            } else if ((a - c) > .7f * (b - c)) {
                offset = -1;
            }
        }
        return 2 * best[0] - offset;
    }

    private static float pitchGain(float xy, float xx, float yy) {
        return (float) (xy / Math.sqrt(1 + xx * yy));
    }

    /** Poprawia okres tonu (unika pomylek o oktawe); aktualizuje lastPeriod i lastGain. */
    private int removeDoubling(float[] buf, int t0In) {
        int max = PITCH_MAX / 2;
        int min = PITCH_MIN / 2;
        int t0 = Math.min(t0In / 2, max - 1);
        int prev = lastPeriod / 2;
        int n = PITCH_FRAME / 2;
        int x = max;
        int t = t0;
        float xx = inner(buf, x, buf, x, n);
        float xy = inner(buf, x, buf, x - t0, n);
        float[] yyLookup = new float[max + 1];
        yyLookup[0] = xx;
        float yy = xx;
        for (int i = 1; i <= max; i++) {
            yy = yy + buf[x - i] * buf[x - i] - buf[x + n - i] * buf[x + n - i];
            yyLookup[i] = Math.max(0, yy);
        }
        yy = yyLookup[t0];
        float bestXy = xy;
        float bestYy = yy;
        float g = pitchGain(xy, xx, yy);
        float g0 = g;
        for (int k = 2; k <= 15; k++) {
            int t1 = (2 * t0 + k) / (2 * k);
            if (t1 < min) {
                break;
            }
            int t1b = k == 2 ? (t1 + t0 > max ? t0 : t0 + t1) : (2 * SECOND_CHECK[k] * t0 + k) / (2 * k);
            xy = .5f * (inner(buf, x, buf, x - t1, n) + inner(buf, x, buf, x - t1b, n));
            yy = .5f * (yyLookup[t1] + yyLookup[t1b]);
            float g1 = pitchGain(xy, xx, yy);
            float cont = 0;
            if (Math.abs(t1 - prev) <= 1) {
                cont = lastGain;
            } else if (Math.abs(t1 - prev) <= 2 && 5 * k * k < t0) {
                cont = .5f * lastGain;
            }
            float thresh = Math.max(.3f, .7f * g0 - cont);
            if (t1 < 3 * min) {
                thresh = Math.max(.4f, .85f * g0 - cont);
            } else if (t1 < 2 * min) {
                thresh = Math.max(.5f, .9f * g0 - cont);
            }
            if (g1 > thresh) {
                bestXy = xy;
                bestYy = yy;
                t = t1;
                g = g1;
            }
        }
        bestXy = Math.max(0, bestXy);
        float pg = bestYy <= bestXy ? 1f : bestXy / (bestYy + 1);
        float[] xcorr = new float[3];
        for (int k = 0; k < 3; k++) {
            xcorr[k] = inner(buf, x, buf, x - (t + k - 1), n);
        }
        int offset = 0;
        if ((xcorr[2] - xcorr[0]) > .7f * (xcorr[1] - xcorr[0])) {
            offset = 1;
        } else if ((xcorr[0] - xcorr[2]) > .7f * (xcorr[1] - xcorr[2])) {
            offset = -1;
        }
        int result = Math.max(2 * t + offset, PITCH_MIN);
        lastPeriod = result;
        lastGain = Math.min(pg, g);
        return result;
    }

    // ---------- siec ----------

    private static float tansig(float x) {
        return x >= 8 ? 1 : x <= -8 ? -1 : (float) Math.tanh(x);
    }

    private static float activate(int activation, float x) {
        return switch (activation) {
            case 0 -> tansig(x);
            case 1 -> .5f + .5f * tansig(.5f * x);
            default -> Math.max(0, x);
        };
    }

    private static float[] dense(Layer l, float[] in) {
        float[] out = new float[l.neurons];
        for (int i = 0; i < l.neurons; i++) {
            float sum = l.bias[i];
            for (int j = 0; j < l.inputs; j++) {
                sum += l.weights[j * l.neurons + i] * in[j];
            }
            out[i] = activate(l.activation, sum / 256f);
        }
        return out;
    }

    private static void gru(Layer l, float[] state, float[] in) {
        int n = l.neurons;
        int stride = 3 * n;
        float[] z = new float[n];
        float[] r = new float[n];
        float[] h = new float[n];
        for (int gate = 0; gate < 3; gate++) {
            for (int i = 0; i < n; i++) {
                float sum = l.bias[gate * n + i];
                for (int j = 0; j < l.inputs; j++) {
                    sum += l.weights[gate * n + j * stride + i] * in[j];
                }
                for (int j = 0; j < n; j++) {
                    sum += l.recurrent[gate * n + j * stride + i] * state[j] * (gate == 2 ? r[j] : 1);
                }
                if (gate == 0) {
                    z[i] = activate(1, sum / 256f);
                } else if (gate == 1) {
                    r[i] = activate(1, sum / 256f);
                } else {
                    h[i] = z[i] * state[i] + (1 - z[i]) * activate(l.activation, sum / 256f);
                }
            }
        }
        System.arraycopy(h, 0, state, 0, n);
    }

    private static float[] concat(float[]... parts) {
        int n = 0;
        for (float[] p : parts) {
            n += p.length;
        }
        float[] out = new float[n];
        n = 0;
        for (float[] p : parts) {
            System.arraycopy(p, 0, out, n, p.length);
            n += p.length;
        }
        return out;
    }

    private float[] network(float[] features) {
        float[] dense = dense(MODEL[0], features);
        gru(MODEL[1], vadState, dense);
        gru(MODEL[3], noiseState, concat(dense, vadState, features));
        gru(MODEL[4], denoiseState, concat(vadState, noiseState, features));
        return dense(MODEL[5], denoiseState);
    }
}
