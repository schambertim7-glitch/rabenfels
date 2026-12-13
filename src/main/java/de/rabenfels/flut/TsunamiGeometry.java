package de.rabenfels.flut;

/**
 * Gemeinsame Wellenform fuer Server (Kollision) und Client (Mesh).
 * Alle Werte sind in Einheiten der Wellenhoehe h angegeben.
 * s = Abstand hinter der Wellenfront (negativ = ueberhaengende Lippe vor der Front).
 */
public final class TsunamiGeometry {
    private static final double[][] CONTROL = {
            {0.00, 0.00}, {0.03, 0.12}, {0.05, 0.30}, {0.03, 0.48}, {-0.03, 0.64},
            {-0.12, 0.78}, {-0.22, 0.88}, {-0.29, 0.95}, {-0.27, 0.99}, {-0.19, 1.00},
            {-0.05, 1.00}, {0.12, 0.985}, {0.35, 0.94}, {0.70, 0.87}, {1.15, 0.77},
            {1.80, 0.63}, {2.70, 0.47}, {3.80, 0.31}, {5.00, 0.17}, {6.00, 0.07}, {6.80, 0.00}
    };

    public static final double[] PS;
    public static final double[] PY;
    public static final double[] PA;
    public static final double S_MIN;
    public static final double S_MAX;

    static {
        int sub = 3;
        int n = CONTROL.length;
        int total = (n - 1) * sub + 1;
        double[] ps = new double[total];
        double[] py = new double[total];
        int k = 0;
        for (int i = 0; i < n - 1; i++) {
            double[] p0 = CONTROL[Math.max(i - 1, 0)];
            double[] p1 = CONTROL[i];
            double[] p2 = CONTROL[i + 1];
            double[] p3 = CONTROL[Math.min(i + 2, n - 1)];
            for (int q = 0; q < sub; q++) {
                double t = q / (double) sub;
                ps[k] = catmull(p0[0], p1[0], p2[0], p3[0], t);
                py[k] = catmull(p0[1], p1[1], p2[1], p3[1], t);
                k++;
            }
        }
        ps[k] = CONTROL[n - 1][0];
        py[k] = CONTROL[n - 1][1];
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        double[] pa = new double[total];
        for (int i = 0; i < total; i++) {
            py[i] = Math.max(0.0, Math.min(1.0, py[i]));
            min = Math.min(min, ps[i]);
            max = Math.max(max, ps[i]);
            if (i > 0) {
                double ds = ps[i] - ps[i - 1];
                double dy = py[i] - py[i - 1];
                pa[i] = pa[i - 1] + Math.sqrt(ds * ds + dy * dy);
            }
        }
        PS = ps;
        PY = py;
        PA = pa;
        S_MIN = min;
        S_MAX = max;
    }

    private TsunamiGeometry() {}

    private static double catmull(double a, double b, double c, double d, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * ((2 * b) + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (-a + 3 * b - 3 * c + d) * t3);
    }

    public static double smooth(double x) {
        double t = Math.max(0.0, Math.min(1.0, x));
        return t * t * (3 - 2 * t);
    }

    /** Hoehe der Oberkante (0..1) bei Abstand sn (in Wellenhoehen) hinter der Front. */
    public static double envelope(double sn) {
        double best = 0.0;
        for (int i = 0; i < PS.length - 1; i++) {
            double a = PS[i];
            double b = PS[i + 1];
            double lo = Math.min(a, b);
            double hi = Math.max(a, b);
            if (sn < lo || sn > hi) continue;
            double y;
            if (hi - lo < 1e-9) {
                y = Math.max(PY[i], PY[i + 1]);
            } else {
                double f = (sn - a) / (b - a);
                y = PY[i] + (PY[i + 1] - PY[i]) * f;
            }
            if (y > best) best = y;
        }
        return best;
    }

    /** Abflachung an den seitlichen Enden der Welle (1 = volle Hoehe, 0 = flach). */
    public static double taper(double latFrac) {
        return smooth((1.0 - latFrac) / 0.2);
    }

    /** Leichte, animierte Unregelmaessigkeit der Kammhoehe. Nur Abschlaege, damit die Maximalhoehe exakt bleibt. */
    public static double variation(double lat, double timeSec) {
        return 1.0
                - 0.07 * (0.5 + 0.5 * Math.sin(lat * 0.05 + timeSec * 0.7))
                - 0.04 * (0.5 + 0.5 * Math.sin(lat * 0.13 - timeSec * 1.1));
    }

    public static boolean contains(double s, double lat, double yAbove, double h, double width, double timeSec) {
        double half = width * 0.5;
        if (Math.abs(lat) > half) return false;
        double sn = s / h;
        if (sn < S_MIN || sn > S_MAX) return false;
        double top = envelope(sn) * h * taper(Math.abs(lat) / half) * variation(lat, timeSec);
        return yAbove <= top;
    }
}
