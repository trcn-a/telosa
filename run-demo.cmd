@echo off
rem Запуск бекенду з демо-даними за листопад (окрема база telosa_demo).
rem Вхід у застосунок: demo@telosa.app / telosa-demo
cd /d "%~dp0"
if not "%~1"=="" set "TELOSA_DEMO_DATE=%~1"
if exist "backend\config\database.cmd" call "backend\config\database.cmd"
if defined STUDYPLANNER_DB_CONTAINER goto saved_database
docker --context desktop-linux compose up -d --wait db
docker --context desktop-linux compose exec -T db psql -U studyplanner -d studyplanner -tc "SELECT 1 FROM pg_database WHERE datname='telosa_demo'" | findstr 1 >nul || docker --context desktop-linux compose exec -T db psql -U studyplanner -d studyplanner -c "CREATE DATABASE telosa_demo"
goto database_checked
:saved_database
docker --context desktop-linux start "%STUDYPLANNER_DB_CONTAINER%"
docker --context desktop-linux exec "%STUDYPLANNER_DB_CONTAINER%" psql -U studyplanner -d studyplanner -tc "SELECT 1 FROM pg_database WHERE datname='telosa_demo'" | findstr 1 >nul || docker --context desktop-linux exec "%STUDYPLANNER_DB_CONTAINER%" psql -U studyplanner -d studyplanner -c "CREATE DATABASE telosa_demo"
:database_checked
if errorlevel 1 (
  echo PostgreSQL could not start. Open Docker Desktop and try again.
  exit /b 1
)
cd backend
call mvnw.cmd -B -ntp spring-boot:run -Dspring-boot.run.profiles=postgres,demo -Dspring-boot.run.jvmArguments=-Duser.timezone=UTC
