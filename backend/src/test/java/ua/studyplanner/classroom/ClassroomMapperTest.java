package ua.studyplanner.classroom;
import org.junit.jupiter.api.Test;
import ua.studyplanner.classroom.domain.ClassroomMapper;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ClassroomMapperTest {
 @Test void dateWithoutTimeIsKeptAsIs() {
  var work=Map.<String,Object>of("dueDate",Map.of("year",2026,"month",12,"day",1));
  assertEquals(LocalDate.of(2026,12,1),ClassroomMapper.dueDate(work,ZoneId.of("Europe/Kyiv")));
 }
 @Test void utcDeadlineTimeIsConvertedToUserZone() {
  var work=Map.<String,Object>of("dueDate",Map.of("year",2026,"month",12,"day",1),"dueTime",Map.of("hours",22,"minutes",30));
  assertEquals(LocalDate.of(2026,12,2),ClassroomMapper.dueDate(work,ZoneId.of("Europe/Kyiv")));
 }
 @Test void missingDeadlineIsNull() {
  assertNull(ClassroomMapper.dueDate(Map.of(),ZoneId.of("UTC")));
 }
 @Test void blankTitleGetsDefaultAndLongTextsAreCut() {
  assertFalse(ClassroomMapper.title("  ").isBlank());
  assertEquals(ClassroomMapper.MAX_TITLE,ClassroomMapper.title("x".repeat(500)).length());
  assertEquals(ClassroomMapper.MAX_DESCRIPTION,ClassroomMapper.description("y".repeat(9000)).length());
 }
}
