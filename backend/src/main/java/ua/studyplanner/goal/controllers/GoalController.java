package ua.studyplanner.goal.controllers;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import ua.studyplanner.goal.dto.*;
import ua.studyplanner.goal.service.GoalService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class GoalController {
    private final GoalService service;

    public GoalController(GoalService service) { this.service = service; }

    @GetMapping("/goals")
    public List<GoalView> goals() { return service.goals(); }

    @GetMapping("/subjects/{id}/goals")
    public List<GoalView> subjectGoals(@PathVariable UUID id) { return service.goals(id); }

    @PostMapping("/subjects/{id}/goals")
    @ResponseStatus(HttpStatus.CREATED)
    public GoalView create(@PathVariable UUID id, @Valid @RequestBody GoalInput input) { return service.create(id, input); }

    @GetMapping("/goals/{id}")
    public GoalView goal(@PathVariable UUID id) { return service.goal(id); }

    @PutMapping("/goals/{id}")
    public GoalView update(@PathVariable UUID id, @Valid @RequestBody GoalInput input) { return service.update(id, input); }

    @PostMapping("/goals/{id}/archive")
    public GoalView archive(@PathVariable UUID id) { return service.archive(id); }

    @PostMapping("/goals/{id}/reopen")
    public GoalView reopen(@PathVariable UUID id) { return service.reopen(id); }

    @PostMapping("/goals/{id}/align")
    public GoalView align(@PathVariable UUID id, @Valid @RequestBody AlignInput input) { return service.align(id, input); }
}
