package ua.studyplanner.planning.domain;
import org.junit.jupiter.api.Test;
import ua.studyplanner.planning.dto.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SessionSizesTest {
 @Test void keepsConfiguredLengthAndAdjustsOnlyTheShortTail() {
  assertEquals(List.of(30),PlanningEngine.sessionSizes(30,40));
  assertEquals(List.of(45),PlanningEngine.sessionSizes(45,40));
  assertEquals(List.of(30,30),PlanningEngine.sessionSizes(60,40));
  assertEquals(List.of(40,35),PlanningEngine.sessionSizes(75,40));
  assertEquals(List.of(40,50),PlanningEngine.sessionSizes(90,40));
  assertEquals(List.of(40,30,30),PlanningEngine.sessionSizes(100,40));
  assertEquals(List.of(40,40,40),PlanningEngine.sessionSizes(120,40));
  assertEquals(List.of(75),PlanningEngine.sessionSizes(75,60));
  assertEquals(List.of(60,30),PlanningEngine.sessionSizes(90,60));
 }

 @Test void plannedSessionsFollowTheRule() {
  var now=LocalDateTime.of(2026,1,5,8,0);
  var settings=new Settings("UTC",false,3,40,List.of(new Availability(1,LocalTime.of(15,0),LocalTime.of(21,0))),false,10);
  var work=new PlanningEngine.Work(UUID.randomUUID(),null,"A",now.toLocalDate().plusDays(1),1,60);
  var sessions=new PlanningEngine().plan(now,settings,List.of(work),List.of()).sessions();
  assertEquals(List.of(30L,30L),sessions.stream().map(s->Duration.between(s.start(),s.end()).toMinutes()).toList());
 }
}
