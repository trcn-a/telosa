package ua.studyplanner.gamification;
import org.junit.jupiter.api.Test;
import ua.studyplanner.gamification.domain.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class RewardPolicyTest {
 private final RewardRules rules=RewardRules.defaults();
 @Test void taskCompletionDoesNotDependOnRecordedTime() {
  assertEquals(rules.taskPoints(),RewardPolicy.completion(rules,false,0,0).points());
 }
 @Test void subtaskPointsAreCappedPerParent() {
  int cap=rules.subtaskPointsPerParent();
  assertEquals(rules.subtaskPoints(),RewardPolicy.completion(rules,true,0,0).points());
  assertEquals(2,RewardPolicy.completion(rules,true,cap-2,0).points());
  assertEquals(0,RewardPolicy.completion(rules,true,cap,0).points());
 }
 @Test void dailyLimitReducesPoints() {
  var d=RewardPolicy.completion(rules,false,0,rules.dailyLimit()-2);
  assertEquals(2,d.points());
  assertTrue(d.basis().contains("денним лімітом"));
  assertEquals(0,RewardPolicy.completion(rules,false,0,rules.dailyLimit()).points());
 }
 @Test void goalRewardsUseConfiguredAmounts() {
  assertEquals(rules.goalPoints(),RewardPolicy.goalAchievement(rules,0).points());
  assertEquals(rules.goalOnTimeBonus(),RewardPolicy.goalOnTimeBonus(rules,0).points());
 }
 @Test void onTimeMeansCompletedNotAfterDeadline() {
  var due=LocalDate.of(2026,11,24);
  assertTrue(RewardPolicy.onTime(due,due));
  assertTrue(RewardPolicy.onTime(due.minusDays(1),due));
  assertFalse(RewardPolicy.onTime(due.plusDays(1),due));
  assertFalse(RewardPolicy.onTime(due,null));
 }
}
