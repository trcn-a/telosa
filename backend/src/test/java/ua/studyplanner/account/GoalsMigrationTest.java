package ua.studyplanner.account;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class GoalsMigrationTest {
 @Test void keepsLegacyRewardsAndEnforcesLedgerRules(){
  var source=ua.studyplanner.support.TestDatabase.dataSource("test_goalsmigration");
  try {
   Flyway.configure().dataSource(source).target("27").load().migrate();var db=new JdbcTemplate(source);
   var user=UUID.fromString("00000000-0000-0000-0000-000000000001");
   db.update("INSERT INTO completion_rewards(id,task_id,user_id,points) VALUES(?,?,?,10)",UUID.randomUUID(),UUID.randomUUID(),user);
   db.update("INSERT INTO completion_rewards(id,task_id,user_id,points) VALUES(?,?,?,5)",UUID.randomUUID(),UUID.randomUUID(),user);
   Flyway.configure().dataSource(source).target("32").load().migrate();
   assertEquals(15,db.queryForObject("SELECT SUM(points) FROM completion_rewards WHERE user_id=?",Integer.class,user));
   assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM completion_rewards WHERE rules_version=1 AND basis<>''",Integer.class));
   assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM completion_rewards WHERE kind='SUBTASK_COMPLETION'",Integer.class));
   assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update("INSERT INTO completion_rewards(id,user_id,points,kind,basis) VALUES(?,?,25,'GOAL_ACHIEVEMENT','x')",UUID.randomUUID(),user));
   assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update("INSERT INTO completion_rewards(id,task_id,user_id,points,kind,basis) VALUES(?,?,?,1,'UNKNOWN','x')",UUID.randomUUID(),UUID.randomUUID(),user));
  }finally{source.destroy();}
 }
}
