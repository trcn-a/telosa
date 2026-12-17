package ua.studyplanner.planning.domain;
import org.junit.jupiter.api.Test;
import ua.studyplanner.planning.dto.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class FocusedPlanningTest {
 private final LocalDateTime now=LocalDateTime.of(2026,1,5,8,0);
 private Settings settings(int horizon) {
  var availability=new ArrayList<Availability>();
  for(int d=1;d<=7;d++) availability.add(new Availability(d,LocalTime.of(15,0),LocalTime.of(21,0)));
  return new Settings("UTC",false,horizon,60,availability,false,10);
 }
 private PlanningEngine.Work work(String title,LocalDate due,int minutes) {
  return new PlanningEngine.Work(UUID.randomUUID(),null,title,due,1,minutes);
 }
 private Map<LocalDate,Long> perDay(List<Block> sessions) {
  return sessions.stream().collect(Collectors.groupingBy(s->s.start().toLocalDate(),TreeMap::new,
    Collectors.summingLong(s->Duration.between(s.start(),s.end()).toMinutes())));
 }
 private long total(List<Block> sessions) { return perDay(sessions).values().stream().mapToLong(Long::longValue).sum(); }

 @Test void twoTasksGetOneDayEachWhenTheyFit() {
  var due=now.toLocalDate().plusDays(9);
  var a=work("A",due,300);var b=work("B",due,300);
  var result=new PlanningEngine().plan(now,settings(14),List.of(a,b),List.of());
  assertTrue(result.issues().isEmpty());
  assertEquals(600,total(result.sessions()));
  assertEquals(2,perDay(result.sessions()).size());
  for(var task:List.of(a,b)) {
   var sessions=result.sessions().stream().filter(s->s.taskId().equals(task.id())).toList();
   assertEquals(1,perDay(sessions).size());
   assertTrue(sessions.stream().allMatch(s->Duration.between(s.start(),s.end()).toMinutes()<=60));
  }
 }

 @Test void splitsAcrossDaysWhenWorkDoesNotFitInOneDay() {
  var due=now.toLocalDate().plusDays(1);
  var task=work("Tight",due,600);
  var result=new PlanningEngine().plan(now,settings(14),List.of(task),List.of());
  assertTrue(result.issues().isEmpty(),result.issues().toString());
  assertEquals(600,total(result.sessions()));
  assertEquals(2,perDay(result.sessions()).size());
  assertTrue(result.sessions().stream().allMatch(s->!s.start().toLocalDate().isAfter(due)));
 }

 @Test void dayPreferenceDoesNotStealTimeFromLaterDeadline() {
  var soon=work("Soon",now.toLocalDate().plusDays(3),240);
  var later=work("Later",now.toLocalDate().plusDays(4),1200);
  var result=new PlanningEngine().plan(now,settings(14),List.of(soon,later),List.of());
  assertTrue(result.issues().isEmpty(),result.issues().toString());
  assertEquals(1440,total(result.sessions()));
 }

 @Test void usesAFullSessionOnTheNextDayInsteadOfShortSessionsOnBothDays() {
  var firstDayEvent=new Block(UUID.randomUUID(),null,"Пара",now.withHour(15).withMinute(30),now.withHour(21),"EXTERNAL");
  var due=now.toLocalDate().plusDays(1);
  var result=new PlanningEngine().plan(now,settings(2),List.of(work("Task",due,60)),List.of(firstDayEvent));
  assertTrue(result.issues().isEmpty());
  assertEquals(Map.of(due,60L),perDay(result.sessions()));
 }

 @Test void prefersOneBlockOverTwoShortBlocksOnTheSameDay() {
  var date=now.toLocalDate();
  var events=List.of(
    new Block(UUID.randomUUID(),null,"Пара",date.atTime(15,30),date.atTime(17,0),"EXTERNAL"),
    new Block(UUID.randomUUID(),null,"Пара",date.atTime(17,30),date.atTime(21,0),"EXTERNAL"));
  var result=new PlanningEngine().plan(now,settings(2),List.of(work("Task",date.plusDays(1),60)),events);
  assertEquals(1,result.sessions().size());
  assertEquals(60,total(result.sessions()));
  assertEquals(date.plusDays(1),result.sessions().getFirst().start().toLocalDate());
 }

 @Test void keepsTheBreakWhenAStudyWindowEndsNearMidnight() {
  var settings=new Settings("UTC",false,2,60,List.of(
    new Availability(1,LocalTime.of(23,0),LocalTime.of(23,59)),
    new Availability(2,LocalTime.MIDNIGHT,LocalTime.of(1,15))),false,10);
  var result=new PlanningEngine().plan(now,settings,List.of(work("Task",now.toLocalDate().plusDays(1),90)),List.of());
  assertTrue(result.issues().isEmpty());
  assertEquals(now.plusDays(1).withHour(0).withMinute(15),result.sessions().getLast().start());
 }
 @Test void shortGapsAreNotTurnedIntoTinySessions() {
  var pair=new Block(UUID.randomUUID(),null,"Пара",now.withHour(15).withMinute(5),now.withHour(17),"EXTERNAL");
  var result=new PlanningEngine().plan(now,settings(1),List.of(work("Task",now.toLocalDate(),120)),List.of(pair));
  assertTrue(result.issues().isEmpty());
  assertTrue(result.sessions().stream().allMatch(s->Duration.between(s.start(),s.end()).toMinutes()>=PlanningEngine.MIN_SESSION_MINUTES),result.sessions().toString());
  assertEquals(now.withHour(17),result.sessions().getFirst().start());
 }
 @Test void smallRemainderIsStillPlanned() {
  var result=new PlanningEngine().plan(now,settings(1),List.of(work("Short",now.toLocalDate(),10)),List.of());
  assertEquals(15,total(result.sessions()));
 }
 @Test void sessionsStartOnQuarterHours() {
  var odd=now.withHour(16).withMinute(58);
  var pair=new Block(UUID.randomUUID(),null,"Пара",now.withHour(17).withMinute(30),now.withHour(18).withMinute(7),"EXTERNAL");
  var result=new PlanningEngine().plan(odd,settings(1),List.of(work("Task",now.toLocalDate(),180)),List.of(pair));
  assertTrue(result.sessions().stream().allMatch(s->s.start().getMinute()%15==0),result.sessions().toString());
  assertEquals(now.withHour(17),result.sessions().getFirst().start());
  assertEquals(now.withHour(18).withMinute(15),result.sessions().get(1).start());
  assertEquals(LocalDateTime.of(2026,1,5,17,0),PlanningEngine.ceilQuarter(LocalDateTime.of(2026,1,5,16,59)));
  assertEquals(LocalDateTime.of(2026,1,5,17,15),PlanningEngine.ceilQuarter(LocalDateTime.of(2026,1,5,17,15)));
 }
}
