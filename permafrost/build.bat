@echo off
echo Building Permafrost (needs Java 17)...
call gradlew.bat build
echo.
echo Done. The mod jar is in build\libs\  (permafrost-1.19.2-0.1.0.jar)
pause
