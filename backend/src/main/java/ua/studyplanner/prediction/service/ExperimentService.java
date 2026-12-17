package ua.studyplanner.prediction.service;

import org.springframework.stereotype.Service;
import ua.studyplanner.prediction.domain.ModelExperiment;
import ua.studyplanner.prediction.experiment.SyntheticHistoryGenerator;
import ua.studyplanner.task.domain.TaskStatus;
import ua.studyplanner.task.service.TaskService;

@Service
public class ExperimentService {
    private final TaskService tasks;
    private final ModelExperiment experiment = new ModelExperiment();
    private final SyntheticHistoryGenerator generator = new SyntheticHistoryGenerator();
    public ExperimentService(TaskService tasks) { this.tasks = tasks; }

    public ModelExperiment.Report real() {
        var history = tasks.samples().stream().filter(s -> s.status() == TaskStatus.DONE && s.actualMinutes() > 0).toList();
        return experiment.run(history, "REAL", null, null);
    }
    public ModelExperiment.Report synthetic(SyntheticHistoryGenerator.Params params) {
        return experiment.run(generator.generate(params), "SYNTHETIC", params.seed(), params.scenario().name());
    }
}
