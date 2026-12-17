package ua.studyplanner.account;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class TaskDetailsSplitMigrationTest {
 @Test void upgradeMovesSnapshotAndClassroomDataToSeparateTables() {
  var source=ua.studyplanner.support.TestDatabase.dataSource("test_tasksplit");
  try {
   Flyway.configure().dataSource(source).target("33").load().migrate();
   var db=new JdbcTemplate(source);
   var user=UUID.fromString("00000000-0000-0000-0000-000000000001");
   var subject=UUID.randomUUID();var course=UUID.randomUUID();var local=UUID.randomUUID();var imported=UUID.randomUUID();
   db.update("INSERT INTO subjects(id,user_id,name,description,color,created_at,updated_at) VALUES(?,?,'Study','','#81583d',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",subject,user);
   db.update("INSERT INTO classroom_courses(id,user_id,external_id,name,selected,subject_id) VALUES(?,?,'c-1','Course',TRUE,?)",course,user,subject);
   db.update("INSERT INTO tasks(id,subject_id,title,description,status,priority,estimated_minutes,created_at,updated_at,"
     +"prediction_snapshot,initial_estimated_minutes,initial_priority,initial_task_type,initial_difficulty,characteristics_captured_at) "
     +"VALUES(?,?,'Lab','','DONE','HIGH',90,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,TRUE,60,'MEDIUM','LABORATORY','HIGH',CURRENT_TIMESTAMP)",local,subject);
   db.update("INSERT INTO tasks(id,subject_id,title,description,status,priority,created_at,updated_at,"
     +"source,classroom_course_id,external_id,external_url,external_state,submission_state,source_available) "
     +"VALUES(?,?,'Imported','','TODO','MEDIUM',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,'CLASSROOM',?,'w-1','https://example.test','PUBLISHED','TURNED_IN',FALSE)",imported,subject,course);

   Flyway.configure().dataSource(source).load().migrate();

   assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=current_schema() AND LOWER(table_name)='tasks' "
     +"AND LOWER(column_name) IN ('prediction_snapshot','initial_estimated_minutes','initial_priority','initial_task_type','initial_difficulty',"
     +"'characteristics_captured_at','classroom_course_id','external_id','external_url','external_state','submission_state','source_available','external_synced_at')",Integer.class));
   assertEquals(60,db.queryForObject("SELECT initial_estimated_minutes FROM task_prediction_snapshots WHERE task_id=?",Integer.class,local));
   assertEquals("LABORATORY",db.queryForObject("SELECT initial_task_type FROM task_prediction_snapshots WHERE task_id=?",String.class,local));
   assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM task_prediction_snapshots WHERE task_id=?",Integer.class,imported),"імпортоване завдання без знімка");
   assertEquals("TURNED_IN",db.queryForObject("SELECT submission_state FROM task_classroom_sources WHERE task_id=?",String.class,imported));
   assertFalse(db.queryForObject("SELECT source_available FROM task_classroom_sources WHERE task_id=?",Boolean.class,imported));
   assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM task_classroom_sources WHERE task_id=?",Integer.class,local),"локальне завдання без джерела");
   assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->db.update(
     "INSERT INTO task_classroom_sources(task_id,classroom_course_id,external_id) VALUES(?,?,'w-1')",local,course),"дублікат зовнішнього завдання");
   db.update("DELETE FROM tasks WHERE id IN (?,?)",local,imported);
   assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM task_prediction_snapshots",Integer.class));
   assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM task_classroom_sources",Integer.class));
  } finally {source.destroy();}
 }
}
