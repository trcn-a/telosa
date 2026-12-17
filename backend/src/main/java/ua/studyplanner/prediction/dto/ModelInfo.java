package ua.studyplanner.prediction.dto;

public record ModelInfo(
        boolean trained,
        int samples,
        int minSamples,
        Double errorPercent,
        Double baselineErrorPercent,
        Double medianBaselineErrorPercent,
        int evaluationSamples,
        double regularization,
        boolean regularizationTuned,
        int tuningSamples,
        int regressionEvaluationSamples) {}
