package ua.studyplanner.recommendation.controllers;

import org.springframework.web.bind.annotation.*;
import ua.studyplanner.recommendation.dto.RecommendationReport;
import ua.studyplanner.recommendation.service.RecommendationService;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final RecommendationService service;
    public RecommendationController(RecommendationService service) { this.service = service; }
    @GetMapping("/now") public RecommendationReport now() { return service.now(); }
}
