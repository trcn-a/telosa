package ua.studyplanner.prediction.experiment;

public final class LinearRegression implements Regressor.Fitted {

    private static final double RANK_TOLERANCE = 1e-10;
    private static final int MAX_SWEEPS = 100;

    private final double[] mean;
    private final double[] weights;
    private final double intercept;

    private LinearRegression(double[] mean, double[] weights, double intercept) {
        this.mean = mean;
        this.weights = weights;
        this.intercept = intercept;
    }

    public static LinearRegression fit(double[][] x, double[] y) {
        int n = x.length;
        int d = x[0].length;
        double[] mean = new double[d];
        for (double[] row : x) {
            for (int j = 0; j < d; j++) mean[j] += row[j];
        }
        for (int j = 0; j < d; j++) mean[j] /= n;
        double yMean = 0;
        for (double value : y) yMean += value;
        yMean /= n;

        double[][] gram = new double[d][d];
        double[] moment = new double[d];
        for (int i = 0; i < n; i++) {
            for (int a = 0; a < d; a++) {
                double za = x[i][a] - mean[a];
                moment[a] += za * (y[i] - yMean);
                for (int b = 0; b < d; b++) gram[a][b] += za * (x[i][b] - mean[b]);
            }
        }

        double[][] pinv = pseudoInverse(gram);
        double[] weights = new double[d];
        for (int a = 0; a < d; a++) {
            for (int b = 0; b < d; b++) weights[a] += pinv[a][b] * moment[b];
        }
        return new LinearRegression(mean, weights, yMean);
    }

    @Override
    public double predict(double[] x) {
        double result = intercept;
        for (int j = 0; j < weights.length; j++) result += weights[j] * (x[j] - mean[j]);
        return result;
    }

    double[] weights() {
        return weights.clone();
    }

    static double[][] pseudoInverse(double[][] symmetric) {
        int d = symmetric.length;
        double[][] a = new double[d][];
        for (int i = 0; i < d; i++) a[i] = symmetric[i].clone();
        double[][] v = new double[d][d];
        for (int i = 0; i < d; i++) v[i][i] = 1;

        for (int sweep = 0; sweep < MAX_SWEEPS; sweep++) {
            double off = 0;
            for (int p = 0; p < d; p++) for (int q = p + 1; q < d; q++) off += a[p][q] * a[p][q];
            if (off < 1e-24) break;
            for (int p = 0; p < d; p++) {
                for (int q = p + 1; q < d; q++) {
                    if (Math.abs(a[p][q]) < 1e-300) continue;
                    double theta = (a[q][q] - a[p][p]) / (2 * a[p][q]);
                    double t = Math.signum(theta) / (Math.abs(theta) + Math.sqrt(theta * theta + 1));
                    if (theta == 0) t = 1;
                    double c = 1 / Math.sqrt(t * t + 1);
                    double s = t * c;
                    for (int k = 0; k < d; k++) {
                        double akp = a[k][p], akq = a[k][q];
                        a[k][p] = c * akp - s * akq;
                        a[k][q] = s * akp + c * akq;
                    }
                    for (int k = 0; k < d; k++) {
                        double apk = a[p][k], aqk = a[q][k];
                        a[p][k] = c * apk - s * aqk;
                        a[q][k] = s * apk + c * aqk;
                    }
                    for (int k = 0; k < d; k++) {
                        double vkp = v[k][p], vkq = v[k][q];
                        v[k][p] = c * vkp - s * vkq;
                        v[k][q] = s * vkp + c * vkq;
                    }
                }
            }
        }

        double max = 0;
        for (int i = 0; i < d; i++) max = Math.max(max, Math.abs(a[i][i]));
        double threshold = max * RANK_TOLERANCE;
        double[][] result = new double[d][d];
        for (int k = 0; k < d; k++) {
            double lambda = a[k][k];
            if (lambda <= threshold) continue;
            for (int i = 0; i < d; i++) {
                for (int j = 0; j < d; j++) result[i][j] += v[i][k] * v[j][k] / lambda;
            }
        }
        return result;
    }
}
