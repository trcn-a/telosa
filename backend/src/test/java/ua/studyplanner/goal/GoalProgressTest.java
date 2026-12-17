package ua.studyplanner.goal;
import org.junit.jupiter.api.Test;
import ua.studyplanner.goal.domain.GoalProgress;
import static org.junit.jupiter.api.Assertions.*;

class GoalProgressTest {
 @Test void emptyGoalIsNeverAchieved() {
  var p=GoalProgress.of(0,0);
  assertFalse(p.achieved());assertEquals(0,p.percent());
 }
 @Test void progressIsShareOfCompletedMainTasks() {
  var p=GoalProgress.of(3,1);
  assertEquals(33,p.percent());assertFalse(p.achieved());
 }
 @Test void goalIsAchievedWhenAllMainTasksAreDone() {
  var p=GoalProgress.of(4,4);
  assertTrue(p.achieved());assertEquals(100,p.percent());
 }
}
