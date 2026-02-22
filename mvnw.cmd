@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    http://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.3.2
@REM
@REM Optional ENV vars:
@REM   JAVA_HOME - location of a JDK home dir, required when JAVA is not on PATH
@REM   MAVEN_OPTS - parameters passed to the Java VM when running Maven
@REM   MAVEN_SKIP_RC - flag to disable loading of mavenrc files
@REM ----------------------------------------------------------------------------

@IF "%OS%"=="Windows_NT" @SETLOCAL

@REM --- Detect project base dir (where .mvn folder is) ---
SET MAVEN_PROJECTBASEDIR=%MAVEN_BASEDIR%
IF NOT "%MAVEN_PROJECTBASEDIR%"=="" GOTO endDetectBaseDir

SET EXEC_DIR=%CD%
SET WD=%EXEC_DIR%
:findBaseDir
IF EXIST "%WD%\.mvn" GOTO baseDirFound
cd ..
IF "%WD%"=="%CD%" GOTO baseDirNotFound
SET WD=%CD%
GOTO findBaseDir

:baseDirFound
SET MAVEN_PROJECTBASEDIR=%WD%
cd "%EXEC_DIR%"
GOTO endDetectBaseDir

:baseDirNotFound
SET MAVEN_PROJECTBASEDIR=%EXEC_DIR%
cd "%EXEC_DIR%"

:endDetectBaseDir

@REM --- Read distribution URL from properties ---
SET MAVEN_WRAPPER_PROPERTIES=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.properties
SET DISTRIBUTION_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip

FOR /F "usebackq tokens=1,2 delims==" %%a IN ("%MAVEN_WRAPPER_PROPERTIES%") DO (
  IF "%%a"=="distributionUrl" SET DISTRIBUTION_URL=%%b
)

@REM --- Resolve wrapper home ---
IF "%MAVEN_USER_HOME%"=="" SET MAVEN_USER_HOME=%USERPROFILE%\.m2

FOR %%F IN ("%DISTRIBUTION_URL%") DO SET DISTRIBUTION_FILENAME=%%~nxF
FOR %%F IN ("%DISTRIBUTION_FILENAME%") DO SET DISTRIBUTION_FOLDERNAME=%%~nF

SET WRAPPER_DIR=%MAVEN_USER_HOME%\wrapper\dists\%DISTRIBUTION_FOLDERNAME%

IF NOT EXIST "%WRAPPER_DIR%" MKDIR "%WRAPPER_DIR%"

SET ZIP_FILE=%WRAPPER_DIR%\%DISTRIBUTION_FILENAME%

@REM --- Download zip if not present ---
IF NOT EXIST "%ZIP_FILE%" (
  echo Downloading %DISTRIBUTION_URL%
  powershell -NoProfile -Command "(New-Object System.Net.WebClient).DownloadFile('%DISTRIBUTION_URL%', '%ZIP_FILE%')"
  IF ERRORLEVEL 1 (
    echo ERROR: Failed to download Maven distribution >&2
    EXIT /B 1
  )
)

@REM --- Find mvn.cmd inside WRAPPER_DIR (handles hash subfolders) ---
SET MAVEN_CMD=
FOR /F "usebackq delims=" %%F IN (`powershell -NoProfile -Command "Get-ChildItem -Path '%WRAPPER_DIR%' -Filter 'mvn.cmd' -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName"`) DO SET MAVEN_CMD=%%F

@REM --- If not found, extract zip and search again ---
IF NOT DEFINED MAVEN_CMD (
  powershell -NoProfile -Command "Add-Type -AssemblyName System.IO.Compression.FileSystem; [System.IO.Compression.ZipFile]::ExtractToDirectory('%ZIP_FILE%', '%WRAPPER_DIR%')" 2>NUL
  FOR /F "usebackq delims=" %%F IN (`powershell -NoProfile -Command "Get-ChildItem -Path '%WRAPPER_DIR%' -Filter 'mvn.cmd' -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName"`) DO SET MAVEN_CMD=%%F
)

IF NOT DEFINED MAVEN_CMD (
  echo ERROR: Maven binary mvn.cmd not found in %WRAPPER_DIR% >&2
  EXIT /B 1
)

"%MAVEN_CMD%" %*

IF "%OS%"=="Windows_NT" @ENDLOCAL
