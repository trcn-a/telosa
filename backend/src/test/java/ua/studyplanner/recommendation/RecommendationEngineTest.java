package ua.studyplanner.recommendation;
import org.junit.jupiter.api.Test;
import ua.studyplanner.recommendation.domain.*;
import ua.studyplanner.recommendation.domain.RecommendationEngine.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationEngineTest {
 private final LocalDate today=LocalDate.of(2026,11,24);
 private final RecommendationWeights weights=RecommendationWeights.defaults();
 private final UUID urgent=UUID.randomUUID(),relaxed=UUID.randomUUID(),other=UUID.randomUUID();
 private List<Candidate> candidates() {
  return List.of(new Candidate(urgent,"Термінове",2,today,60,null),new Candidate(relaxed,"Спокійне",0,null,60,null),
    new Candidate(other,"Інше",1,today.plusDays(5),60,null));
 }
 @Test void urgentHighPriorityTaskIsFirst() {
  assertEquals(urgent,RecommendationEngine.recommend(today,60,false,null,candidates(),weights,60).getFirst().taskId());
 }
 @Test void currentPlannedSessionComesFirstAndIsNotRepeated() {
  var result=RecommendationEngine.recommend(today,60,false,new CurrentSession(relaxed,"Заплановане заняття зараз"),candidates(),weights,60);
  assertEquals(relaxed,result.getFirst().taskId());assertTrue(result.getFirst().current());
  assertEquals(1,result.stream().filter(r->r.taskId().equals(relaxed)).count());
 }
 @Test void everyRecommendationExplainsItselfWithWeights() {
  var first=RecommendationEngine.recommend(today,60,false,null,candidates(),weights,60).getFirst();
  assertFalse(first.reasons().isEmpty());assertEquals(5,first.criteria().size());
  assertEquals(1.0,first.criteria().stream().mapToDouble(c->c.weight()).sum(),0.01);
 }
 @Test void resultIsLimited() {
  assertTrue(RecommendationEngine.recommend(today,60,false,null,candidates(),new RecommendationWeights(1,1,1,1,1,2),60).size()<=2);
 }
}
