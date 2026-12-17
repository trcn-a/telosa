package ua.studyplanner.analytics;
import org.junit.jupiter.api.Test;
import ua.studyplanner.analytics.domain.InsightsCalculator;
import ua.studyplanner.analytics.domain.InsightsCalculator.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class InsightsCalculatorTest {
 private final UUID subject=UUID.randomUUID();
 @Test void conclusionsAreWithheldForSmallSamples() {
  var facts=List.of(new EstimateFact(subject,"Мат","PRACTICE",60,90),new EstimateFact(subject,"Мат","PRACTICE",60,90));
  var insights=InsightsCalculator.compute(facts,List.of(),List.of(),ZoneId.of("UTC"));
  assertTrue(insights.stream().noneMatch(i->i.enough()));
  assertTrue(insights.stream().allMatch(i->i.text()==null&&i.requiredSample()>0));
  assertEquals(2,insights.getFirst().sampleSize());
 }
 @Test void deviationIsReportedWithSampleSize() {
  var facts=new ArrayList<EstimateFact>();
  for(int i=0;i<6;i++) facts.add(new EstimateFact(subject,"Мат","PRACTICE",60,90));
  var overall=InsightsCalculator.compute(facts,List.of(),List.of(),ZoneId.of("UTC")).getFirst();
  assertTrue(overall.enough());assertEquals(6,overall.sampleSize());
  assertTrue(overall.text().contains("на 30 хв більше, ніж плануєте"));
 }
 @Test void habitHoursNeedSeveralDays() {
  var sameDay=new ArrayList<SessionFact>();
  for(int i=0;i<6;i++) sameDay.add(new SessionFact(Instant.parse("2026-11-01T17:00:00Z").plusSeconds(i),30,null,true));
  var habit=InsightsCalculator.compute(List.of(),sameDay,List.of(),ZoneId.of("UTC")).stream().filter(i->i.id().equals("habit_hours")).findFirst().orElseThrow();
  assertFalse(habit.enough());
 }
}
