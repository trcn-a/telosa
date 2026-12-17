package ua.studyplanner.planning.domain;
import org.junit.jupiter.api.Test;
import ua.studyplanner.planning.dto.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CushionTest {
 private final LocalDateTime now=LocalDateTime.of(2026,1,5,8,0);
 private Settings settings() {
  var availability=new ArrayList<Availability>();
  for(int d=1;d<=7;d++) availability.add(new Availability(d,LocalTime.of(9,0),LocalTime.of(11,0)));
  return new Settings("UTC",false,2,60,availability,false,0);
 }
 private PlanningEngine.Work work(String title,LocalDate due,int minutes) {
  return new PlanningEngine.Work(UUID.randomUUID(),null,title,due,1,minutes);
 }
 @Test void cushionAccumulatesWorkOfEarlierDeadlinesAndSubtractsBusyTime() {
  var small=work("small",LocalDate.of(2026,1,6),30);
  var big=work("big",LocalDate.of(2026,1,7),300);
  var busy=new Block(UUID.randomUUID(),null,"Meeting",now.withHour(9),now.withHour(10),"EXTERNAL");
  var result=new PlanningEngine().cushions(now,settings(),List.of(big,small),List.of(busy));
  assertEquals("small",result.get(0).title());
  assertEquals(150,result.get(0).cushionMinutes());
  assertEquals("OK",result.get(0).level());
  assertEquals(-30,result.get(1).cushionMinutes());
  assertEquals("LATE",result.get(1).level());
 }
 @Test void deadlinesBeyondPlanningHorizonUseFullAvailability() {
  var far=work("far",LocalDate.of(2026,1,20),60);
  var result=new PlanningEngine().cushions(now,settings(),List.of(far),List.of());
  assertEquals(16*120-60,result.getFirst().cushionMinutes());
 }
 @Test void tasksWithoutDeadlineOrOverdueAreSkipped() {
  var none=work("none",null,60);var overdue=work("old",LocalDate.of(2026,1,1),60);
  assertTrue(new PlanningEngine().cushions(now,settings(),List.of(none,overdue),List.of()).isEmpty());
 }
}
