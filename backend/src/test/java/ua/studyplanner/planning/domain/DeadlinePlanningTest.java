package ua.studyplanner.planning.domain;
import org.junit.jupiter.api.Test;
import ua.studyplanner.planning.dto.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DeadlinePlanningTest {
 private final LocalDateTime now=LocalDateTime.of(2026,1,5,8,0);
 private Settings settings() {
  var availability=new ArrayList<Availability>();
  for(int d=1;d<=7;d++) availability.add(new Availability(d,LocalTime.of(9,0),LocalTime.of(11,0)));
  return new Settings("UTC",false,30,60,availability,false,0);
 }
 private PlanningEngine.Work work(String title,LocalDate due,int minutes) {
  return new PlanningEngine.Work(UUID.randomUUID(),null,title,due,1,minutes);
 }
 @Test void nearestDeadlineFirstFitsBothTasks() {
  var big=work("big",LocalDate.of(2026,1,7),300);var small=work("small",LocalDate.of(2026,1,6),30);
  var result=new PlanningEngine().plan(now,settings(),List.of(big,small),List.of());
  assertEquals("small",result.sessions().getFirst().title());
  assertTrue(result.issues().isEmpty());
  assertEquals(330,result.sessions().stream().mapToLong(s->Duration.between(s.start(),s.end()).toMinutes()).sum());
 }
}
