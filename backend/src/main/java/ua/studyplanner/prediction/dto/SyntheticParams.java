package ua.studyplanner.prediction.dto;

import jakarta.validation.constraints.*;
import ua.studyplanner.prediction.experiment.SyntheticHistoryGenerator;
import ua.studyplanner.task.domain.*;
import java.util.*;

public record SyntheticParams(@Min(1) @Max(2000) int count, Set<TaskType> types, Map<Difficulty, Double> difficultyWeights,
        @DecimalMin("0") @DecimalMax("2") double estimateError, @DecimalMin("0") @DecimalMax("2") double noise,
        long seed, SyntheticHistoryGenerator.Scenario scenario, @Min(1) @Max(20) Integer subjects) {
    public SyntheticHistoryGenerator.Params toParams() {
        return new SyntheticHistoryGenerator.Params(count, types, difficultyWeights, estimateError, noise, seed, scenario,
                subjects == null ? 3 : subjects);
    }
}
