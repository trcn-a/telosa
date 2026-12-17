@echo off
cd /d "%~dp0"
if exist "backend\config\database.cmd" call "backend\config\database.cmd"
set "DOCKER_DB=docker --context desktop-linux compose exec -T db"
if defined STUDYPLANNER_DB_CONTAINER (
  docker --context desktop-linux start "%STUDYPLANNER_DB_CONTAINER%"
  set "DOCKER_DB=docker --context desktop-linux exec %STUDYPLANNER_DB_CONTAINER%"
) else (
  docker --context desktop-linux compose up -d --wait db
)
if errorlevel 1 (
  echo PostgreSQL could not start. Open Docker Desktop and try again.
  exit /b 1
)
%DOCKER_DB% psql -U studyplanner -d studyplanner -c "DROP DATABASE IF EXISTS telosa_testdata WITH (FORCE)"
%DOCKER_DB% psql -U studyplanner -d studyplanner -c "CREATE DATABASE telosa_testdata"
cd backend
call mvnw.cmd -B -ntp spring-boot:run -Dspring-boot.run.profiles=postgres,testdata -Dspring-boot.run.jvmArguments=-Duser.timezone=UTC
