package ua.studyplanner.classroom.dto;

import java.util.UUID;

public record CourseInput(boolean selected, UUID subjectId, boolean createSubject) {}
