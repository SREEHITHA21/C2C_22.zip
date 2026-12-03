@echo off
setlocal enabledelayedexpansion

set MAVEN_PROJECTBASEDIR=%~dp0
set MAVEN_HOME=%MAVEN_PROJECTBASEDIR%.mvn\apache-maven-3.9.9
set MAVEN_ZIP=%MAVEN_PROJECTBASEDIR%.mvn\apache-maven-3.9.9-bin.zip
set MAVEN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip

if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  if not exist "%MAVEN_PROJECTBASEDIR%.mvn" mkdir "%MAVEN_PROJECTBASEDIR%.mvn"
  echo Downloading Apache Maven 3.9.9...
  powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%MAVEN_URL%' -OutFile '%MAVEN_ZIP%'; Expand-Archive -Path '%MAVEN_ZIP%' -DestinationPath '%MAVEN_PROJECTBASEDIR%.mvn' -Force; Remove-Item '%MAVEN_ZIP%' -Force"
  if errorlevel 1 (
    echo Failed to bootstrap Apache Maven 3.9.9
    exit /b 1
  )
)

call "%MAVEN_HOME%\bin\mvn.cmd" %*
