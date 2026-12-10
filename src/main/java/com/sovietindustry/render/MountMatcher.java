package com.sovietindustry.render;

/** Pairs wire attachment points of two connected pylons. */
public final class MountMatcher {
    private MountMatcher() {
    }

    private static final double Y_WEIGHT = 0.30D;
    private static final int MAX_BRUTE = 7;

    public static int[] match(double[] la, double[] ya, double[] lb, double[] yb) {
        int n = la.length;
        int[] id = new int[n];
        for (int i = 0; i < n; i++) id[i] = i;
        if (n != lb.length || n <= 1 || n > MAX_BRUTE) return id;

        double[] a = center(la), b = center(lb);
        double[] va = center(ya), vb = center(yb);
        double[][] cost = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double dl = a[i] - b[j];
                double dv = va[i] - vb[j];
                cost[i][j] = dl * dl + Y_WEIGHT * dv * dv;
            }
        }
        int[] best = id.clone();
        double[] bestCost = { total(cost, id) };
        int[] cur = new int[n];
        boolean[] used = new boolean[n];
        search(cost, 0, 0.0D, cur, used, best, bestCost);
        return best;
    }

    private static void search(double[][] cost, int i, double acc, int[] cur, boolean[] used,
                               int[] best, double[] bestCost) {
        int n = cost.length;
        if (acc >= bestCost[0] - 1.0E-9D) return;
        if (i == n) {
            bestCost[0] = acc;
            System.arraycopy(cur, 0, best, 0, n);
            return;
        }
        for (int j = 0; j < n; j++) {
            if (used[j]) continue;
            used[j] = true;
            cur[i] = j;
            search(cost, i + 1, acc + cost[i][j], cur, used, best, bestCost);
            used[j] = false;
        }
    }

    private static double total(double[][] cost, int[] p) {
        double s = 0.0D;
        for (int i = 0; i < p.length; i++) s += cost[i][p[i]];
        return s;
    }

    private static double[] center(double[] v) {
        double m = 0.0D;
        for (double x : v) m += x;
        m /= v.length;
        double[] r = new double[v.length];
        for (int i = 0; i < v.length; i++) r[i] = v[i] - m;
        return r;
    }

    public static int[][] reorder(int[] idxA, double[] latA, double[] yA, int[] idxB, double[] latB, double[] yB) {
        if (idxA.length != idxB.length || idxA.length <= 1) return new int[][] { idxA, idxB };
        int[] p = match(latA, yA, latB, yB);
        int[] outB = new int[idxB.length];
        for (int i = 0; i < p.length; i++) outB[i] = idxB[p[i]];
        return new int[][] { idxA, outB };
    }
}
