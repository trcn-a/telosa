package ua.studyplanner.prediction.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LinearRegressionTest {

    @Test
    void recoversExactLinearRelation() {
        double[][] x = new double[20][2];
        double[] y = new double[20];
        for (int i = 0; i < 20; i++) {
            x[i][0] = i;
            x[i][1] = (i * 7) % 5;
            y[i] = 2 + 0.5 * x[i][0] - 0.3 * x[i][1];
        }
        var model = LinearRegression.fit(x, y);
        assertEquals(2 + 0.5 * 10 - 0.3 * 2, model.predict(new double[] {10, 2}), 1e-9);
        assertEquals(0.5, model.weights()[0], 1e-9);
        assertEquals(-0.3, model.weights()[1], 1e-9);
    }

    @Test
    void matchesNormalEquationsWithNoise() {
        double[] xs = {1, 2, 3, 4, 5, 6};
        double[] ys = {3.1, 4.9, 7.2, 8.8, 11.1, 13.0};
        double[][] x = new double[xs.length][1];
        for (int i = 0; i < xs.length; i++) x[i][0] = xs[i];
        double mx = 3.5, my = 0;
        for (double v : ys) my += v;
        my /= ys.length;
        double cov = 0, var = 0;
        for (int i = 0; i < xs.length; i++) {
            cov += (xs[i] - mx) * (ys[i] - my);
            var += (xs[i] - mx) * (xs[i] - mx);
        }
        var model = LinearRegression.fit(x, ys);
        assertEquals(cov / var, model.weights()[0], 1e-9);
        assertEquals(my, model.predict(new double[] {mx}), 1e-9);
    }

    @Test
    void ignoresConstantFeature() {
        double[][] x = new double[10][2];
        double[] y = new double[10];
        for (int i = 0; i < 10; i++) {
            x[i][0] = i;
            x[i][1] = 0;
            y[i] = 3 * i + 1;
        }
        var model = LinearRegression.fit(x, y);
        assertEquals(3, model.weights()[0], 1e-9);
        assertEquals(0, model.weights()[1], 1e-12);
        assertEquals(31, model.predict(new double[] {10, 0}), 1e-9);
    }

    @Test
    void choosesMinimumNormSolutionForDuplicatedFeatures() {
        double[][] x = new double[8][2];
        double[] y = new double[8];
        for (int i = 0; i < 8; i++) {
            x[i][0] = i;
            x[i][1] = i;
            y[i] = 4 * i;
        }
        var model = LinearRegression.fit(x, y);
        assertEquals(2, model.weights()[0], 1e-9);
        assertEquals(2, model.weights()[1], 1e-9);
        assertEquals(20, model.predict(new double[] {5, 5}), 1e-9);
    }

    @Test
    void fitsWhenFeaturesOutnumberExamples() {
        double[][] x = {{1, 0, 2, 5}, {2, 1, 0, 3}, {0, 3, 1, 1}};
        double[] y = {4, 1, 7};
        var model = LinearRegression.fit(x, y);
        for (int i = 0; i < x.length; i++) assertEquals(y[i], model.predict(x[i]), 1e-8);
    }
}
