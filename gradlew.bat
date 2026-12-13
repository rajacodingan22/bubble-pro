@echo off
setlocal
cd /d "%~dp0"
if defined JAVA_HOME (
  set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVA_EXE=java.exe"
)
if not exist "%JAVA_EXE%" (
  echo JAVA_HOME is set to an invalid directory: %JAVA_HOME% 1>&2
  exit /b 1
)
"%JAVA_EXE%" -jar "%~dp0gradle\wrapper\gradle-wrapper.jar" %*
endlocal
