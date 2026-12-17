package ua.studyplanner.classroom.dto;

import java.util.UUID;

public record CourseView(UUID id, String externalId, String name, String section, String url,
        boolean selected, UUID subjectId, boolean available) {}
