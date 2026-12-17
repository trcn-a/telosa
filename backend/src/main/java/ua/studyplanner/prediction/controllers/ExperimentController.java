package ua.studyplanner.prediction.controllers;

import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import ua.studyplanner.prediction.domain.ModelExperiment;
import ua.studyplanner.prediction.dto.SyntheticParams;
import ua.studyplanner.prediction.service.ExperimentService;

@RestController
@RequestMapping("/api/experiments")
public class ExperimentController {
    private final ExperimentService service;
    public ExperimentController(ExperimentService service) { this.service = service; }

    @GetMapping("/real") public ModelExperiment.Report real() { return service.real(); }
    @GetMapping(value = "/real.csv", produces = "text/csv") public ResponseEntity<String> realCsv() { return csv(service.real(), "experiment-real.csv"); }
    @PostMapping(value = "/synthetic", headers = "X-StudyPlanner=1") public ModelExperiment.Report synthetic(@Valid @RequestBody SyntheticParams input) { return service.synthetic(input.toParams()); }
    @PostMapping(value = "/synthetic.csv", headers = "X-StudyPlanner=1", produces = "text/csv") public ResponseEntity<String> syntheticCsv(@Valid @RequestBody SyntheticParams input) {
        return csv(service.synthetic(input.toParams()), "experiment-synthetic.csv");
    }
    private static ResponseEntity<String> csv(ModelExperiment.Report report, String name) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8")).body("﻿" + ModelExperiment.toCsv(report));
    }
}
