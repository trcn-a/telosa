package ua.studyplanner.prediction.domain;
import org.junit.jupiter.api.Test;
import ua.studyplanner.prediction.experiment.SyntheticHistoryGenerator;
import ua.studyplanner.prediction.experiment.SyntheticHistoryGenerator.*;
import static org.junit.jupiter.api.Assertions.*;

class ModelExperimentTest {
 private final SyntheticHistoryGenerator generator=new SyntheticHistoryGenerator();
 private Params params(int count,Scenario scenario,long seed) { return new Params(count,null,null,0.4,0.3,seed,scenario,3); }
 @Test void sameSeedGivesSameHistory() {
  assertEquals(generator.generate(params(40,Scenario.STANDARD,7)),generator.generate(params(40,Scenario.STANDARD,7)));
  assertNotEquals(generator.generate(params(40,Scenario.STANDARD,7)),generator.generate(params(40,Scenario.STANDARD,8)));
 }
 @Test void smallHistoryScenarioLimitsCount() {
  assertTrue(generator.generate(params(100,Scenario.SMALL_HISTORY,1)).size()<=12);
 }
 @Test void allModelsAreEvaluatedOnTheSameExamples() {
  var report=new ModelExperiment().run(generator.generate(params(60,Scenario.STANDARD,3)),"SYNTHETIC",3L,"STANDARD");
  assertEquals(5,report.rows().size());
  assertTrue(report.rows().stream().allMatch(r->r.examples()==report.examples()));
  assertTrue(report.rows().stream().allMatch(r->r.mapePercent()>=0&&r.rmse()>=r.mae()-1e-9));
 }
 @Test void tooLittleHistoryProducesNoComparison() {
  var report=new ModelExperiment().run(generator.generate(params(5,Scenario.STANDARD,3)),"SYNTHETIC",3L,"STANDARD");
  assertTrue(report.rows().isEmpty());assertNotNull(report.note());
 }
 @Test void csvKeepsSourceSeparateAndHasHeaderPlusRows() {
  var report=new ModelExperiment().run(generator.generate(params(60,Scenario.NONLINEAR,3)),"SYNTHETIC",3L,"NONLINEAR");
  var lines=ModelExperiment.toCsv(report).split("\n");
  assertEquals(1+report.rows().size(),lines.length);
  assertTrue(lines[1].startsWith("SYNTHETIC,3,NONLINEAR"));
 }
}
