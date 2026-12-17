package ua.studyplanner.prediction.experiment;

public interface Regressor {
    String name();
    Fitted fit(double[][] x, double[] y);

    interface Fitted {
        double predict(double[] x);
    }
}
