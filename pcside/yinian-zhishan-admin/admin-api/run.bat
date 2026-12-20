@echo off
chcp 65001 >nul
REM ============================================================
REM 一念之善管理端 API 启动脚本
REM 显式锁定 JDK 17，不受全局 JAVA_HOME(JDK8) 影响
REM ============================================================
set "JAVA_HOME=D:\studyfrontandbehind\17"
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo Using Java:
java -version

echo.
echo Starting yinian-admin-api on http://localhost:8080/api ...
java -jar target/yinian-admin-api-1.0.0.jar
