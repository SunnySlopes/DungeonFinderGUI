@echo off
setlocal enabledelayedexpansion
rem Launch newest build\libs\DungeonFinder-*.jar
set "JAR="
for /f "delims=" %%f in ('dir /b /o-d "build\libs\DungeonFinder-*.jar" 2^>nul') do (
    if not defined JAR set "JAR=build\libs\%%f"
)
if not defined JAR (
    echo [ERROR] No jar under build\libs. Build first: gradlew.bat buildNative DungeonFinderJar
    pause
    exit /b 1
)
echo Running %JAR%
java -jar "%JAR%"
pause
