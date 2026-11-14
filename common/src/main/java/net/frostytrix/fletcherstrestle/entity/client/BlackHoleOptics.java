package net.frostytrix.fletcherstrestle.entity.client;

import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * The black hole's picture: a Schwarzschild black hole ringed by a thin accretion disk, ray-traced into a
 * polar texture each frame. Plain Java, no game classes, so it can be previewed and timed outside the game.
 *
 * <p>Lengths are in units of the hole's mass M: the horizon is at r = 2, the photon sphere at r = 3 and the
 * shadow's edge at an impact parameter of 3√3. Light follows the exact photon orbit equation
 * u'' = 3u² − u (u = 1/r), integrated once per texture row at startup. A texel's ray then crosses the disk
 * plane at angles found in closed form, so a frame costs a few table lookups per texel and per crossing.</p>
 *
 * <p>Texture layout: column = angle around the hole in the billboard plane (from {@code right} towards
 * {@code up}), row = impact parameter, spaced by {@link #bAt}. Pixels are premultiplied by default: RGB is the
 * light emitted towards the camera, alpha how much of what lies behind is hidden. With {@link Frame#straight}
 * they are written for additive blending instead (see there).</p>
 *
 * <p>A texel can cover a wide stretch of the disk (seen edge-on, or in the thin images close to the shadow), so
 * each crossing works out how much of the disk its texel spans and softens the inner edge and the turbulence to
 * match. Without that, detail finer than a texel turns into jagged teeth and moiré.</p>
 */
public final class BlackHoleOptics {

    /** Impact parameter of the shadow's edge: rays aimed closer than this fall in. */
    public static final double SHADOW = 3.0 * Math.sqrt(3.0);
    /** Inner edge of the disk: the innermost stable circular orbit. */
    public static final double DISK_INNER = 6.0;
    public static final double DISK_OUTER = 18.0;
    /** Largest impact parameter in the texture: the disk's direct image plus its glow. */
    public static final double EXTENT = 22.0;

    public static final int WIDTH = 512;
    public static final int HEIGHT = 128;

    // ---- Look ----

    /** Light from the inner edge of the disk, before beaming and turbulence. */
    private static final double INTENSITY = 4.2;
    /** Share of the light that doesn't depend on the turbulence. */
    private static final double GAS_FLOOR = 0.25;
    /** Colour temperature of the inner edge, on the palette's scale. */
    private static final double HEAT = 1.15;
    /** How quickly gas hides what lies behind it as it gets brighter. */
    private static final double DENSITY = 2.2;
    /** Brightness falls off with radius as r^-FALLOFF. */
    private static final double FALLOFF = 1.2;
    /**
     * How much brighter gas looks seen edge-on than face-on, as (1 + GRAZE) / GRAZE: light leaving the disk at a
     * low angle crosses more of it.
     */
    private static final double GRAZE = 0.25;
    /** Width of the disk's inner edge, in M. */
    private static final double INNER_SOFTNESS = 0.54;
    /** A texel never counts as spanning more of the disk than this, in M. */
    private static final double SPAN_MAX = 6.0;

    /** Rows are spaced finely where the picture changes fastest: around the shadow's edge and the photon ring. */
    private static final double[] KNOT_S = {0.0, 0.10, 0.22, 0.46, 0.64, 1.0};
    private static final double[] KNOT_B = {0.0, 3.0, 4.8, 6.8, 9.5, EXTENT};

    // ---- Photon orbits, one per row ----

    private static final double SAMPLE = 0.004;
    private static final double MAX_SWEEP = 3.5 * Math.PI;
    private static final double[] ROW_B = new double[HEIGHT];
    private static final float[][] ORBIT = new float[HEIGHT][];
    /** Sweep angle at which the row's ray escapes to infinity or falls through the horizon. */
    private static final double[] ORBIT_END = new double[HEIGHT];
    /** Last sample of the inward leg (the closest approach, or the horizon). */
    private static final int[] INWARD_END = new int[HEIGHT];

    // ---- Disk tables, indexed by radius ----

    private static final int DISK_BINS = 512;
    private static final double DISK_STEP = (DISK_OUTER - DISK_INNER) / (DISK_BINS - 1);
    private static final float[] REDSHIFT = new float[DISK_BINS];   // sqrt(1 - 3/r): orbital time dilation
    private static final float[] ANGULAR = new float[DISK_BINS];    // Keplerian angular speed r^-1.5
    private static final float[] SHEAR = new float[DISK_BINS];      // how fast that speed changes with r
    private static final float[] TEMPERATURE = new float[DISK_BINS];
    private static final float[] PROFILE = new float[DISK_BINS];    // brightness falling off outwards

    // ---- Turbulence: streaks in the disk, tileable around it ----

    private static final int OCTAVES = 5;
    /** Cycles across the disk's width and around it, per octave: streaks run along the orbits. */
    private static final int[] RADIAL_CYCLES = {4, 9, 19, 41, 67};
    private static final int[] ANGULAR_CYCLES = {3, 7, 13, 23, 37};
    private static final double[] OCTAVE_WEIGHT = {0.30, 0.28, 0.20, 0.13, 0.09};
    private static final int NOISE_R = 192;
    private static final int NOISE_A = 512;
    /** NOISE[k] is the pattern with its k finest octaves smoothed away, for texels that span more of the disk. */
    private static final float[][] NOISE = new float[OCTAVES][NOISE_R * NOISE_A];
    /** The pattern with every octave smoothed away. */
    private static double noiseMean;

    // ---- Colour ----

    private static final int PALETTE_SIZE = 512;
    private static final double PALETTE_MAX = 2.4;
    private static final float[] PALETTE = new float[PALETTE_SIZE * 3];
    private static final int TONE_SIZE = 4096;
    private static final double TONE_MAX = 12.0;
    private static final int[] TONE = new int[TONE_SIZE + 1];

    static {
        for (int row = 0; row < HEIGHT; row++) {
            ROW_B[row] = bAt((row + 0.5) / HEIGHT);
            traceOrbit(row, ROW_B[row]);
        }
        for (int i = 0; i < DISK_BINS; i++) {
            double r = DISK_INNER + i * DISK_STEP;
            REDSHIFT[i] = (float) Math.sqrt(1.0 - 3.0 / r);
            ANGULAR[i] = (float) Math.pow(r, -1.5);
            SHEAR[i] = (float) (1.5 * Math.pow(r, -2.5));
            TEMPERATURE[i] = (float) Math.pow(DISK_INNER / r, 0.75);
            PROFILE[i] = (float) Math.pow(DISK_INNER / r, FALLOFF);
        }
        buildNoise();
        buildPalette();
        for (int i = 0; i <= TONE_SIZE; i++) {
            double x = TONE_MAX * i / TONE_SIZE;
            TONE[i] = (int) Math.round(255.0 * (1.0 - Math.exp(-x)));
        }
    }

    // ---- Per-frame state ----

    private final double[] rowOffset = new double[HEIGHT];
    private final boolean[] rowVisible = new boolean[HEIGHT];
    private final double[] colStart = new double[WIDTH];
    private final double[] colStartStep = new double[WIDTH];
    private final double[] colAzimuth = new double[WIDTH];
    private final double[] colAzimuthStep = new double[WIDTH];
    private final double[] colSpin = new double[WIDTH];
    private final double[] colTilt = new double[WIDTH];
    private final float[] colRing = new float[WIDTH * 3];
    private final double[] flowA = new double[DISK_BINS];
    private final double[] flowB = new double[DISK_BINS];
    private double weightA, weightB, flowNorm, turnsA, turnsB;
    private Frame frame;

    /** What a frame looks at. Directions are unit vectors in any one right-handed frame (world space). */
    public static final class Frame {
        /** From the hole to the camera. */
        public double ox, oy, oz;
        /** Camera distance, in M. */
        public double distance;
        /** Disk axis (the disk turns anticlockwise about it) and two axes in the disk's plane. */
        public double nx, ny, nz, ax, ay, az, bx, by, bz;
        /** Billboard axes: both perpendicular to the camera direction and to each other. */
        public double rx, ry, rz, ux, uy, uz;
        /** Orbital time, in M (sets how far the disk has turned). */
        public double time;
        /** Overall brightness of the disk (0 = gone). */
        public double brightness = 1.0;
        /** The disk's outer edge, as a fraction of {@link #DISK_OUTER}. */
        public double outerScale = 1.0;
        /** Faint glow beyond the photon ring, for screens without bloom (0 = none). */
        public double glow = 1.0;
        /**
         * Write pixels for additive blending weighted by alpha (what shader packs use for glowing things): RGB is
         * the colour at full strength and alpha how much of it to add. Alpha never falls below the gas's cover,
         * so the same pixels also come out right with ordinary alpha blending.
         */
        public boolean straight;
    }

    /** Fills {@code out} (WIDTH × HEIGHT, row-major) with ABGR pixels, as NativeImage stores them. */
    public void render(Frame f, int[] out) {
        this.frame = f;
        prepare(f);
        IntStream.range(0, HEIGHT).parallel().forEach(row -> shadeRow(row, out));
    }

    /** Single-threaded {@link #render}, for timing. */
    public void renderSerial(Frame f, int[] out) {
        this.frame = f;
        prepare(f);
        for (int row = 0; row < HEIGHT; row++) shadeRow(row, out);
    }

    // ---- Mapping between rows and impact parameters ----

    /** Impact parameter (M) at texture coordinate s (0 = centre, 1 = {@link #EXTENT}). */
    public static double bAt(double s) {
        for (int k = 1; k < KNOT_S.length; k++) {
            if (s <= KNOT_S[k]) {
                double t = (s - KNOT_S[k - 1]) / (KNOT_S[k] - KNOT_S[k - 1]);
                return KNOT_B[k - 1] + t * (KNOT_B[k] - KNOT_B[k - 1]);
            }
        }
        return EXTENT;
    }

    /** The inverse of {@link #bAt}. */
    public static double sAt(double b) {
        for (int k = 1; k < KNOT_B.length; k++) {
            if (b <= KNOT_B[k]) {
                double t = (b - KNOT_B[k - 1]) / (KNOT_B[k] - KNOT_B[k - 1]);
                return KNOT_S[k - 1] + t * (KNOT_S[k] - KNOT_S[k - 1]);
            }
        }
        return 1.0;
    }

    /** Texture coordinates where the radial mapping bends: a mesh needs a ring of vertices at each. */
    public static double[] knots() {
        return KNOT_S.clone();
    }

    /**
     * Where a ray with impact parameter b appears, as a distance from the hole's centre in the plane through the
     * hole facing the camera, in M. A camera at a finite distance sees the ray at angle ψ with
     * b = d·sinψ / √(1 − 2/d) (Schwarzschild), and the plane is d away.
     */
    public static double planeRadius(double b, double distance) {
        double sin = b * Math.sqrt(1.0 - 2.0 / distance) / distance;
        if (sin >= 0.999) sin = 0.999;
        return distance * sin / Math.sqrt(1.0 - sin * sin);
    }

    // ---- Startup tables ----

    private static void traceOrbit(int row, double b) {
        int capacity = (int) (MAX_SWEEP / SAMPLE) + 3;
        float[] samples = new float[capacity];
        double u = 0.0, w = 1.0 / b, phi = 0.0;
        int n = 0;
        samples[n++] = 0f;
        int inward = -1;
        double end = MAX_SWEEP;
        float terminal = Float.NaN;
        double h = SAMPLE / 2.0;
        tracing:
        while (n < capacity - 1) {
            for (int step = 0; step < 2; step++) {
                double k1u = w, k1w = 3 * u * u - u;
                double u2 = u + h / 2 * k1u, w2 = w + h / 2 * k1w;
                double k2u = w2, k2w = 3 * u2 * u2 - u2;
                double u3 = u + h / 2 * k2u, w3 = w + h / 2 * k2w;
                double k3u = w3, k3w = 3 * u3 * u3 - u3;
                double u4 = u + h * k3u, w4 = w + h * k3w;
                double k4u = w4, k4w = 3 * u4 * u4 - u4;
                double nu = u + h / 6 * (k1u + 2 * k2u + 2 * k3u + k4u);
                double nw = w + h / 6 * (k1w + 2 * k2w + 2 * k3w + k4w);
                if (inward < 0 && nw < 0) inward = n - 1;
                if (nu >= 0.5) {                       // through the horizon
                    end = phi + h * (0.5 - u) / (nu - u);
                    terminal = 0.5f;
                    break tracing;
                }
                if (nu <= 0.0 && phi > 0.0) {          // back out to infinity
                    end = phi + h * u / (u - nu);
                    terminal = 0f;
                    break tracing;
                }
                u = nu;
                w = nw;
                phi += h;
            }
            if (phi >= MAX_SWEEP) break;
            samples[n++] = (float) u;
        }
        samples[n] = Float.isNaN(terminal) ? (float) u : terminal;
        ORBIT[row] = samples;
        ORBIT_END[row] = Math.min(end, n * SAMPLE);
        INWARD_END[row] = inward < 0 ? n : inward;
    }

    /** Value noise, tileable around the disk; streaks run along the orbits and are fine across them. */
    private static void buildNoise() {
        int size = NOISE_R * NOISE_A;
        float[][] octave = new float[OCTAVES][size];
        for (int i = 0; i < NOISE_R; i++) {
            double r = (double) i / (NOISE_R - 1);
            for (int j = 0; j < NOISE_A; j++) {
                double a = (double) j / NOISE_A;
                for (int o = 0; o < OCTAVES; o++) {
                    octave[o][i * NOISE_A + j] = (float) valueNoise(r * RADIAL_CYCLES[o] + o * 17.3,
                            a * ANGULAR_CYCLES[o], ANGULAR_CYCLES[o], o);
                }
            }
        }
        // Every level is scaled by the full pattern's range, so smoothing octaves away also lowers the contrast.
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (int k = 0; k < size; k++) {
            double v = 0.0;
            for (int o = 0; o < OCTAVES; o++) v += OCTAVE_WEIGHT[o] * octave[o][k];
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        double flat = 0.0;
        for (double weight : OCTAVE_WEIGHT) flat += weight * 0.5;
        noiseMean = contrast((flat - min) / (max - min));
        for (int level = 0; level < OCTAVES; level++) {
            int kept = OCTAVES - level;
            float[] table = NOISE[level];
            for (int k = 0; k < size; k++) {
                double v = 0.0;
                for (int o = 0; o < OCTAVES; o++) v += OCTAVE_WEIGHT[o] * (o < kept ? octave[o][k] : 0.5);
                table[k] = (float) contrast((v - min) / (max - min));
            }
        }
    }

    private static double contrast(double v) {
        v = Math.max(0.0, Math.min(1.0, v));
        return v * v * (3 - 2 * v);
    }

    private static double valueNoise(double x, double y, int period, int seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double v00 = lattice(x0, Math.floorMod(y0, period), seed);
        double v10 = lattice(x0 + 1, Math.floorMod(y0, period), seed);
        double v01 = lattice(x0, Math.floorMod(y0 + 1, period), seed);
        double v11 = lattice(x0 + 1, Math.floorMod(y0 + 1, period), seed);
        return (v00 + fx * (v10 - v00)) + fy * ((v01 + fx * (v11 - v01)) - (v00 + fx * (v10 - v00)));
    }

    private static double lattice(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    /** Hot gas from deep red through orange and white to blue-white, by temperature (1 = the inner edge at rest). */
    private static void buildPalette() {
        double[][] stops = {
                {0.00, 0.10, 0.00, 0.00},
                {0.25, 0.45, 0.04, 0.00},
                {0.45, 0.90, 0.20, 0.02},
                {0.65, 1.00, 0.45, 0.10},
                {0.85, 1.00, 0.68, 0.32},
                {1.05, 1.00, 0.84, 0.60},
                {1.35, 1.00, 0.95, 0.86},
                {1.75, 0.86, 0.92, 1.00},
                {2.40, 0.66, 0.78, 1.00},
        };
        for (int i = 0; i < PALETTE_SIZE; i++) {
            double t = PALETTE_MAX * i / (PALETTE_SIZE - 1);
            int k = 1;
            while (k < stops.length - 1 && t > stops[k][0]) k++;
            double[] lo = stops[k - 1], hi = stops[k];
            double f = Math.max(0.0, Math.min(1.0, (t - lo[0]) / (hi[0] - lo[0])));
            for (int c = 0; c < 3; c++) PALETTE[i * 3 + c] = (float) (lo[c + 1] + f * (hi[c + 1] - lo[c + 1]));
        }
    }

    // ---- Per frame ----

    private void prepare(Frame f) {
        double d = f.distance;
        // Where the camera sits along each row's orbit: the sweep from infinity to r = d on the way in.
        double target = 1.0 / d;
        for (int row = 0; row < HEIGHT; row++) {
            float[] orbit = ORBIT[row];
            int hi = INWARD_END[row];
            rowVisible[row] = orbit[hi] >= target;
            if (!rowVisible[row]) continue;
            int lo = 0;
            while (hi - lo > 1) {
                int mid = (lo + hi) >>> 1;
                if (orbit[mid] < target) lo = mid; else hi = mid;
            }
            double t = (target - orbit[lo]) / Math.max(1e-12, orbit[hi] - orbit[lo]);
            rowOffset[row] = (lo + t) * SAMPLE;
        }

        double height = f.nx * f.ox + f.ny * f.oy + f.nz * f.oz;      // camera above (+) or below (−) the disk
        double sign = height >= 0 ? 1.0 : -1.0;
        for (int col = 0; col < WIDTH; col++) {
            double theta = 2 * Math.PI * (col + 0.5) / WIDTH;
            double c = Math.cos(theta), s = Math.sin(theta);
            double dx = c * f.rx + s * f.ux, dy = c * f.ry + s * f.uy, dz = c * f.rz + s * f.uz;
            double rise = f.nx * dx + f.ny * dy + f.nz * dz;
            // The ray's height above the disk goes as cos(φ)·height + sin(φ)·rise: it first crosses at
            double start = Math.atan2(Math.abs(height), -sign * rise);
            colStart[col] = start;
            double px = Math.cos(start) * f.ox + Math.sin(start) * dx;
            double py = Math.cos(start) * f.oy + Math.sin(start) * dy;
            double pz = Math.cos(start) * f.oz + Math.sin(start) * dz;
            colAzimuth[col] = Math.atan2(px * f.bx + py * f.by + pz * f.bz, px * f.ax + py * f.ay + pz * f.az);
            // Angular momentum of the light about the disk axis, per unit impact parameter: (d × o) · n.
            double cx = dy * f.oz - dz * f.oy, cy = dz * f.ox - dx * f.oz, cz = dx * f.oy - dy * f.ox;
            colSpin[col] = cx * f.nx + cy * f.ny + cz * f.nz;
            // Sine of the angle between the light's plane of travel and the disk's plane.
            colTilt[col] = Math.sqrt(Math.max(0.0, 1.0 - colSpin[col] * colSpin[col]));
            // The photon ring: light that circled the hole, Doppler shifted like the inner disk.
            double r = 7.0;
            double g = Math.sqrt(1 - 3 / r) / (1 - Math.pow(r, -1.5) * SHADOW * colSpin[col]);
            double intensity = 1.35 * g * g * g;
            int p = paletteIndex(g * 1.02);
            colRing[col * 3] = (float) (intensity * PALETTE[p]);
            colRing[col * 3 + 1] = (float) (intensity * PALETTE[p + 1]);
            colRing[col * 3 + 2] = (float) (intensity * PALETTE[p + 2]);
        }
        // How far the crossing moves from one column to the next, around the orbit and around the disk.
        for (int col = 0; col < WIDTH; col++) {
            int next = col + 1 == WIDTH ? 0 : col + 1;
            colStartStep[col] = Math.abs(colStart[next] - colStart[col]);
            double step = Math.abs(colAzimuth[next] - colAzimuth[col]);
            colAzimuthStep[col] = step > Math.PI ? 2 * Math.PI - step : step;
        }

        // Gas turns at the Keplerian rate, but sheared for ever the streaks would wind into plain rings and
        // the turning would stop showing. So two copies of the pattern take turns: each turns for one period
        // while it fades in and out, and restarts unseen while the other one shows.
        double cycle = f.time / FLOW_PERIOD;
        double phaseA = cycle - Math.floor(cycle);
        double phaseB = phaseA + 0.5 - Math.floor(phaseA + 0.5);
        weightA = 1.0 - Math.abs(2.0 * phaseA - 1.0);
        weightB = 1.0 - weightA;
        flowNorm = 1.0 / Math.sqrt(weightA * weightA + weightB * weightB);
        turnsA = FLOW_PERIOD * phaseA;
        turnsB = FLOW_PERIOD * phaseB;
        // Each restart also moves the pattern on, so it doesn't come back to the same place.
        double shiftA = 2.39996 * Math.floor(cycle), shiftB = 2.39996 * Math.floor(cycle + 0.5) + 1.3;
        for (int i = 0; i < DISK_BINS; i++) {
            flowA[i] = ANGULAR[i] * turnsA + shiftA;
            flowB[i] = ANGULAR[i] * turnsB + shiftB;
        }
    }

    /** How long (orbital time, M) one copy of the turbulence turns before it restarts. */
    private static final double FLOW_PERIOD = 90.0;

    private static int paletteIndex(double temperature) {
        int i = (int) (temperature / PALETTE_MAX * (PALETTE_SIZE - 1));
        return Math.max(0, Math.min(PALETTE_SIZE - 1, i)) * 3;
    }

    private void shadeRow(int row, int[] out) {
        Frame f = frame;
        int base = row * WIDTH;
        if (!rowVisible[row] || f.brightness <= 0 && f.glow <= 0) {
            Arrays.fill(out, base, base + WIDTH, 0);
            return;
        }
        double b = ROW_B[row];
        float[] orbit = ORBIT[row];
        double end = ORBIT_END[row];
        double offset = rowOffset[row];
        // A neighbouring row, to measure how much of the disk one texel spans.
        int near = row + 1 < HEIGHT && rowVisible[row + 1] ? row + 1 : row > 0 && rowVisible[row - 1] ? row - 1 : -1;
        float[] nearOrbit = near < 0 ? null : ORBIT[near];
        double nearEnd = near < 0 ? 0.0 : ORBIT_END[near];
        double nearOffset = near < 0 ? 0.0 : rowOffset[near];
        double outer = DISK_OUTER * f.outerScale;
        double fadeFrom = DISK_INNER + (outer - DISK_INNER) * 0.45;
        double bright = f.brightness;

        // The photon ring: a crisp line hugging the shadow, with a softer shoulder outside it.
        double ringOffset = b - (SHADOW + 0.05);
        double ring = Math.exp(-ringOffset * ringOffset / (0.09 * 0.09))
                + (ringOffset > 0 ? 0.22 * Math.exp(-ringOffset / 0.55) : 0.0);
        ring *= bright;
        double halo = b > SHADOW ? 0.10 * f.glow * bright * Math.exp(-(b - SHADOW) / 4.5) : 0.0;

        for (int col = 0; col < WIDTH; col++) {
            double transmit = 1.0, red = 0.0, green = 0.0, blue = 0.0;
            double start = colStart[col];
            double azimuth = colAzimuth[col];
            double spin = b * colSpin[col];
            for (int k = 0; k < 3; k++, azimuth += Math.PI) {
                double phi = start + offset + k * Math.PI;
                if (phi >= end) break;
                double x = phi / SAMPLE;
                int ix = (int) x;
                double slope = orbit[ix + 1] - orbit[ix];
                double u = orbit[ix] + (x - ix) * slope;
                if (u <= 0.0) continue;
                double r = 1.0 / u;
                if (r > outer || r < DISK_INNER - 2.0) continue;

                // How much of the disk this texel spans: the change in r to the next column, and to the next row.
                double span = r * r * Math.abs(slope / SAMPLE) * colStartStep[col];
                if (nearOrbit != null) {
                    double phiNear = start + nearOffset + k * Math.PI;
                    if (phiNear < nearEnd) {
                        double xn = phiNear / SAMPLE;
                        int in = (int) xn;
                        double un = nearOrbit[in] + (xn - in) * (nearOrbit[in + 1] - nearOrbit[in]);
                        span += un > 0.0 ? Math.abs(1.0 / un - r) : SPAN_MAX;
                    }
                }
                if (span > SPAN_MAX) span = SPAN_MAX;

                // The inner edge, widened to the texel's span so it doesn't break into steps.
                double edge = (r - DISK_INNER + 0.5 * span) / (INNER_SOFTNESS + span);
                if (edge <= 0.0) continue;
                double rise = edge >= 1.0 ? 1.0 : edge * edge * (3 - 2 * edge);
                double fade = r <= fadeFrom ? 1.0 : 1.0 - smooth((r - fadeFrom) / (outer - fadeFrom));
                int ir = r <= DISK_INNER ? 0 : Math.min(DISK_BINS - 1, (int) ((r - DISK_INNER) / DISK_STEP));
                double profile = PROFILE[ir] * rise * fade;
                if (profile <= 0.0) continue;

                double g = REDSHIFT[ir] / Math.max(0.2, 1.0 - ANGULAR[ir] * spin);
                double turb = turbulence(Math.max(r, DISK_INNER), azimuth, ir, span, colAzimuthStep[col]);
                // Doppler beaming: g^3 for a real disk, eased to g^2.5 so the receding side doesn't go dull.
                double beaming = g * g * Math.sqrt(g);
                // Sine of the angle the light leaves the disk at: low for the band across the front of the shadow.
                double climb = u / Math.sqrt(u * u + slope * slope / (SAMPLE * SAMPLE)) * colTilt[col];
                double graze = (1.0 + GRAZE) / (climb + GRAZE);
                double intensity = INTENSITY * bright * profile * beaming * graze * (GAS_FLOOR + turb);
                int p = paletteIndex(TEMPERATURE[ir] * g * HEAT);
                red += transmit * intensity * PALETTE[p];
                green += transmit * intensity * PALETTE[p + 1];
                blue += transmit * intensity * PALETTE[p + 2];

                // Bright gas hides what's behind it; faint gas only glows over it.
                double thickness = DENSITY * intensity;
                double opacity = thickness / (1.0 + thickness);
                transmit *= 1.0 - Math.min(0.94, opacity);
            }

            red += transmit * ring * colRing[col * 3] + halo * colRing[col * 3];
            green += transmit * ring * colRing[col * 3 + 1] + halo * colRing[col * 3 + 1];
            blue += transmit * ring * colRing[col * 3 + 2] + halo * colRing[col * 3 + 2];
            double cover = 1.0 - transmit + transmit * Math.min(0.6, ring * 0.45);

            int cr = tone(red), cg = tone(green), cb = tone(blue);
            int ca = (int) Math.round(Math.min(1.0, cover) * 255.0);
            if (f.straight) {
                int strength = Math.max(ca, Math.max(cr, Math.max(cg, cb)));
                if (strength > 0) {
                    cr = (cr * 255 + strength / 2) / strength;
                    cg = (cg * 255 + strength / 2) / strength;
                    cb = (cb * 255 + strength / 2) / strength;
                }
                ca = strength;
            } else if (ca == 0 && (cr | cg | cb) != 0) {
                ca = 1;   // shader packs drop fully transparent pixels
            }
            out[base + col] = ca << 24 | cb << 16 | cg << 8 | cr;
        }
    }

    /**
     * The turbulence at radius r and azimuth (radians) for a texel spanning {@code span} of radius and
     * {@code angularStep} of azimuth: detail finer than that is smoothed away.
     */
    private double turbulence(double r, double azimuth, int ir, double span, double angularStep) {
        double y = (r - DISK_INNER) / (DISK_OUTER - DISK_INNER) * (NOISE_R - 1);
        if (y > NOISE_R - 1.001) y = NOISE_R - 1.001;
        double radial = span / (DISK_OUTER - DISK_INNER);
        // The flow shears the pattern, so a texel spanning several radii also spans a spread of it around the disk.
        double drift = SHEAR[ir] * span;
        double a = weightA < 0.01 ? noiseMean : layer(y, azimuth - flowA[ir], radial, angularStep + drift * turnsA);
        double b = weightB < 0.01 ? noiseMean
                : layer(NOISE_R - 1.001 - y, azimuth - flowB[ir], radial, angularStep + drift * turnsB);
        // Blending two copies flattens the contrast midway; scaling it back keeps the streaks crisp.
        double mixed = noiseMean + (weightA * (a - noiseMean) + weightB * (b - noiseMean)) * flowNorm;
        return mixed < 0 ? 0 : mixed > 1 ? 1 : mixed;
    }

    /** One copy of the pattern, its octaves smoothed away from the finest down as the texel's span grows. */
    private static double layer(double y, double angle, double radial, double angular) {
        double level = 0.0;
        for (int o = OCTAVES - 1; o >= 0; o--) {
            double cycles = Math.max(RADIAL_CYCLES[o] * radial, ANGULAR_CYCLES[o] * angular / (2 * Math.PI));
            if (cycles <= 0.3) break;                  // the texel resolves this octave, so every coarser one too
            level += cycles >= 0.7 ? 1.0 : smooth((cycles - 0.3) / 0.4);
        }
        if (level >= OCTAVES) return noiseMean;
        int coarse = (int) level;
        double t = level - coarse;
        double value = noise(NOISE[coarse], y, angle);
        if (t > 0.002) {
            double smoother = coarse + 1 < OCTAVES ? noise(NOISE[coarse + 1], y, angle) : noiseMean;
            value += t * (smoother - value);
        }
        return value;
    }

    private static double noise(float[] table, double y, double angle) {
        double x = angle * (NOISE_A / (2 * Math.PI));
        x -= Math.floor(x / NOISE_A) * NOISE_A;
        int x0 = (int) x, y0 = (int) y;
        if (x0 >= NOISE_A) x0 = NOISE_A - 1;
        double fx = x - x0, fy = y - y0;
        int x1 = x0 + 1 == NOISE_A ? 0 : x0 + 1;
        int r0 = y0 * NOISE_A, r1 = r0 + NOISE_A;
        double top = table[r0 + x0] + fx * (table[r0 + x1] - table[r0 + x0]);
        double bottom = table[r1 + x0] + fx * (table[r1 + x1] - table[r1 + x0]);
        return top + fy * (bottom - top);
    }

    private static double smooth(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        return t * t * (3 - 2 * t);
    }

    private static int tone(double value) {
        if (value <= 0) return 0;
        double x = value / TONE_MAX * TONE_SIZE;
        return x >= TONE_SIZE ? TONE[TONE_SIZE] : TONE[(int) x];
    }
}
