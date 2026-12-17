package ua.studyplanner.analytics.controllers;

import org.springframework.web.bind.annotation.*;
import ua.studyplanner.analytics.dto.Insight;
import ua.studyplanner.analytics.service.InsightsService;
import java.util.List;

@RestController
@RequestMapping("/api/insights")
public class InsightsController {
    private final InsightsService service;
    public InsightsController(InsightsService service) { this.service = service; }
    @GetMapping public List<Insight> insights() { return service.insights(); }
}
