package ua.studyplanner.classroom.domain;
import jakarta.persistence.*;
import java.util.UUID;
@Entity
@Table(name="classroom_courses")
public class ClassroomCourse {
    @Id @Column(name="id") private UUID id;
    @Column(name="user_id") private UUID userId;
    @Column(name="external_id") private String externalId;
    @Column(name="name") private String name;
    @Column(name="section") private String section;
    @Column(name="url") private String url;
    @Column(name="selected") private boolean selected;
    @Column(name="subject_id") private UUID subjectId;
    @Column(name="available") private boolean available = true;
    public ClassroomCourse() {}
    public UUID getId() { return id; }
    public void setId(UUID value) { id = value; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID value) { userId = value; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String value) { externalId = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getSection() { return section; }
    public void setSection(String value) { section = value; }
    public String getUrl() { return url; }
    public void setUrl(String value) { url = value; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean value) { selected = value; }
    public UUID getSubjectId() { return subjectId; }
    public void setSubjectId(UUID value) { subjectId = value; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean value) { available = value; }
}
