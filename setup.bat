@echo off
echo === DPS Meter 1.12.2 Forge Setup ===
echo.
echo Copying Gradle wrapper from parent project...
if exist "..\dps-meter\gradlew.bat" (
    copy "..\dps-meter\gradlew.bat" "gradlew.bat" >nul
    if not exist "gradle\wrapper" mkdir "gradle\wrapper"
    copy "..\dps-meter\gradle\wrapper\gradle-wrapper.jar" "gradle\wrapper\gradle-wrapper.jar" >nul
    echo Wrapper copied. Running setupDecompWorkspace...
    echo.
    call gradlew setupDecompWorkspace
) else (
    echo Could not find ..\dps-meter\gradlew.bat
    echo Please manually place gradle\wrapper\gradle-wrapper.jar (standard Gradle wrapper JAR)
    echo then run: gradlew setupDecompWorkspace
)
pause
