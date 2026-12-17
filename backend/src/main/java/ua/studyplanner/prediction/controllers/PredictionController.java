package ua.studyplanner.prediction.controllers;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ua.studyplanner.prediction.dto.PredictionPreviewInput;
import ua.studyplanner.prediction.dto.PredictionReport;
import ua.studyplanner.prediction.dto.PredictionView;
import ua.studyplanner.prediction.service.DurationPredictionService;

@RestController
@RequestMapping("/api")
public class PredictionController {

    private final DurationPredictionService service;

    public PredictionController(DurationPredictionService service) {
        this.service = service;
    }

    @PostMapping("/predictions/preview")
    public ResponseEntity<PredictionView> preview(@Valid @RequestBody PredictionPreviewInput input) {
        var result = service.preview(input);
        return result == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(result);
    }

    @GetMapping("/predictions")
    public PredictionReport predictions() {
        return service.report();
    }
}
