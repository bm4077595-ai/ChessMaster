@echo off
rem ChessMaster Gradle launcher for Windows.
rem The official gradle-wrapper.jar is not bundled. Install Gradle 8.7+ (https://gradle.org/install/)
rem and run:  gradle wrapper --gradle-version 8.7
rem After that, this file is replaced by the official wrapper script. Until then use `gradle` directly.
if exist "%~dp0gradle\wrapper\gradle-wrapper.jar" (
  java -classpath "%~dp0gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
) else (
  gradle %*
)
