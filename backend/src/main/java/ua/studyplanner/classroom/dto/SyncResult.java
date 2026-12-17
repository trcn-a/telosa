package ua.studyplanner.classroom.dto;

public record SyncResult(int courses, int created, int updated, int restored, int unavailable, String error) {
    public static SyncResult failed(String error) { return new SyncResult(0, 0, 0, 0, 0, error); }
    public boolean changed() { return created + updated + restored + unavailable > 0; }
    public String summary() {
        if (error != null) return error;
        return "Курсів: " + courses + ", нових завдань: " + created + ", оновлено: " + updated
                + ", відновлено: " + restored + ", недоступних у джерелі: " + unavailable;
    }
}
