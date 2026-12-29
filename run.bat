@echo off
setlocal enabledelayedexpansion
title Nexi's Playground
cd /d "%~dp0pc-desktop"

set "ROOT_DIR=%~dp0"
set "PC_DIR=%ROOT_DIR%pc-desktop"
set "DIST_LAUNCHER=%PC_DIR%\build\compose\binaries\main\app\NexisPlayground\NexisPlayground.exe"
set "JARS_DIR=%PC_DIR%\build\compose\jars"
set "PORTABLE_JDK_ROOT=%LOCALAPPDATA%\NexisPlayground"
set "PORTABLE_JDK_DIR=%PORTABLE_JDK_ROOT%\jdk21"

if /i "%~1"=="--gradle" goto :ensure_jdk_and_run
if /i "%~1"=="--build" goto :ensure_jdk_and_run
if /i "%~1"=="--rebuild" goto :ensure_jdk_and_run

if exist "%DIST_LAUNCHER%" (
    call :check_sources_fresh "%DIST_LAUNCHER%"
    if !ERRORLEVEL! equ 0 (
        if not exist "%ROOT_DIR%Nexi's Playground.lnk" call :create_shortcut
        echo Launching Nexi's Playground...
        start "" "%DIST_LAUNCHER%" %*
        exit /b 0
    )
    echo Source updates detected, rebuilding Nexi's Playground...
    goto :ensure_jdk_and_run
)

:ensure_jdk_and_run
call :resolve_jdk17
if not defined FOUND_JDK_HOME (
    if /i not "%~1"=="--build" if /i not "%~1"=="--rebuild" if /i not "%~1"=="--gradle" (
        call :find_uber_jar
        if defined UBER_JAR (
            call :resolve_jre17
            if defined FOUND_JDK_HOME goto :java_ready
        )
    )
    call :download_portable_jdk
    call :resolve_jdk17
)

:java_ready
if not defined FOUND_JDK_HOME (
    echo.
    echo [ERROR] Could not locate or fetch a portable Java 21 runtime.
    echo Check your internet connection and try running run.bat again.
    echo.
    pause
    exit /b 1
)

set "JAVA_HOME=%FOUND_JDK_HOME%"
set "JAVA_EXE=%FOUND_JDK_HOME%\bin\java.exe"
set "JAVAW_EXE=%FOUND_JDK_HOME%\bin\javaw.exe"
if not exist "%JAVAW_EXE%" set "JAVAW_EXE=%JAVA_EXE%"
set "PATH=%FOUND_JDK_HOME%\bin;%PATH%"

if /i "%~1"=="--gradle" goto run_gradle
if /i "%~1"=="--build" goto do_build
if /i "%~1"=="--rebuild" goto do_build

call :find_uber_jar
if defined UBER_JAR if exist "%ROOT_DIR%Nexi's Playground.lnk" (
    call :check_sources_fresh "!UBER_JAR!"
    if !ERRORLEVEL! equ 0 (
        echo Launching Nexi's Playground...
        start "" "%JAVAW_EXE%" -Dsun.java2d.dpiaware=true -jar "!UBER_JAR!" %*
        exit /b 0
    )
    echo Source updates detected, rebuilding Nexi's Playground...
)

:do_build
echo Building Nexi's Playground ^(first launch or --build^)...
call "%PC_DIR%\gradlew.bat" --no-daemon createDistributable
if !ERRORLEVEL! equ 0 if exist "%DIST_LAUNCHER%" (
    call :create_shortcut
    echo Launching Nexi's Playground...
    start "" "%DIST_LAUNCHER%"
    exit /b 0
)

echo Native app bundle unavailable, falling back to universal runnable JAR...
call "%PC_DIR%\gradlew.bat" --no-daemon packageUniversalJar
if !ERRORLEVEL! neq 0 (
    echo.
    echo [ERROR] Build failed. Check the Gradle output above.
    pause
    exit /b !ERRORLEVEL!
)

call :find_uber_jar
if defined UBER_JAR (
    call :create_jar_shortcut
    echo Launching Nexi's Playground...
    start "" "%JAVAW_EXE%" -Dsun.java2d.dpiaware=true -jar "!UBER_JAR!"
    exit /b 0
)

:run_gradle
echo Launching Nexi's Playground via Gradle...
call "%PC_DIR%\gradlew.bat" --no-daemon run
if !ERRORLEVEL! neq 0 (
    echo.
    echo [ERROR] Launch failed. Check the Gradle output above.
    pause
    exit /b !ERRORLEVEL!
)
exit /b 0

:create_shortcut
set "LNK_PATH=%ROOT_DIR%Nexi's Playground.lnk"
set "ICO_PATH=%PC_DIR%\src\main\resources\images\nexi_app_icon.ico"
powershell -NoProfile -Command "$ws = New-Object -ComObject WScript.Shell; $s = $ws.CreateShortcut($env:LNK_PATH); $s.TargetPath = $env:DIST_LAUNCHER; $s.WorkingDirectory = (Split-Path $env:DIST_LAUNCHER); if (Test-Path $env:ICO_PATH) { $s.IconLocation = $env:ICO_PATH }; $s.Save()" >nul 2>&1
exit /b 0

:create_jar_shortcut
set "LNK_PATH=%ROOT_DIR%Nexi's Playground.lnk"
set "ICO_PATH=%PC_DIR%\src\main\resources\images\nexi_app_icon.ico"
powershell -NoProfile -Command "$ws = New-Object -ComObject WScript.Shell; $s = $ws.CreateShortcut($env:LNK_PATH); $s.TargetPath = $env:JAVAW_EXE; $s.Arguments = '-Dsun.java2d.dpiaware=true -jar \"' + $env:UBER_JAR + '\"'; $s.WorkingDirectory = $env:PC_DIR; if (Test-Path $env:ICO_PATH) { $s.IconLocation = $env:ICO_PATH }; $s.Save()" >nul 2>&1
exit /b 0

:find_uber_jar
set "UBER_JAR="
if exist "%JARS_DIR%" (
    for %%F in ("%JARS_DIR%\NexisPlayground-*.jar") do (
        set "UBER_JAR=%%~fF"
    )
)
exit /b 0

:check_sources_fresh
set "TARGET_ART=%~1"
powershell -NoProfile -Command "$t = (Get-Item -LiteralPath $env:TARGET_ART).LastWriteTimeUtc; $roots = @((Join-Path $env:PC_DIR 'src'), (Join-Path $env:ROOT_DIR 'app\src\main')); $newer = Get-ChildItem -Path $roots -Recurse -File -ErrorAction SilentlyContinue | Where-Object { $_.LastWriteTimeUtc -gt $t } | Select-Object -First 1; if (-not $newer) { $gradleFile = Join-Path $env:PC_DIR 'build.gradle.kts'; if ((Test-Path $gradleFile) -and ((Get-Item -LiteralPath $gradleFile).LastWriteTimeUtc -gt $t)) { exit 1 }; exit 0 } else { exit 1 }"
exit /b %ERRORLEVEL%

:resolve_jdk17
set "FOUND_JDK_HOME="
set "FOUND_JAVA_VER="
set "NEED_JAVAC=1"
if defined JAVA_HOME call :try_java_home "%JAVA_HOME%"
if defined FOUND_JDK_HOME exit /b 0

call :try_java_home "%PORTABLE_JDK_DIR%"
if defined FOUND_JDK_HOME exit /b 0

for /f "delims=" %%J in ('where java 2^>nul') do (
    if not defined FOUND_JDK_HOME (
        for %%P in ("%%~dpJ..") do call :try_java_home "%%~fP"
    )
)
if defined FOUND_JDK_HOME exit /b 0

call :scan_standard_jdks
exit /b 0

:resolve_jre17
set "FOUND_JDK_HOME="
set "FOUND_JAVA_VER="
set "NEED_JAVAC=0"
if defined JAVA_HOME call :try_java_home "%JAVA_HOME%"
if defined FOUND_JDK_HOME exit /b 0

call :try_java_home "%PORTABLE_JDK_DIR%"
if defined FOUND_JDK_HOME exit /b 0

for /f "delims=" %%J in ('where java 2^>nul') do (
    if not defined FOUND_JDK_HOME (
        for %%P in ("%%~dpJ..") do call :try_java_home "%%~fP"
    )
)
if defined FOUND_JDK_HOME exit /b 0

call :scan_standard_jdks
exit /b 0

:scan_standard_jdks
for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%ProgramFiles%\Java\jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%ProgramFiles%\Microsoft\jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%ProgramFiles%\Zulu\zulu*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%ProgramFiles%\Amazon Corretto\jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%ProgramFiles%\BellSoft\LibericaJDK*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%ProgramFiles%\Semeru\jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
if not defined FOUND_JDK_HOME call :try_java_home "%ProgramFiles%\Android\Android Studio\jbr"
if not defined FOUND_JDK_HOME call :try_java_home "%LOCALAPPDATA%\Programs\Android Studio\jbr"
for /d %%D in ("%ProgramFiles%\JetBrains\*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD\jbr"
for /d %%D in ("%USERPROFILE%\.jdks\*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%USERPROFILE%\.gradle\jdks\*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD"
for /d %%D in ("%USERPROFILE%\scoop\apps\*jdk*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD\current"
for /d %%D in ("%USERPROFILE%\scoop\apps\temurin*") do if not defined FOUND_JDK_HOME call :try_java_home "%%~fD\current"
exit /b 0

:try_java_home
if defined FOUND_JDK_HOME exit /b 0
set "CAND=%~1"
if "%CAND%"=="" exit /b 1
if "%CAND:~-1%"=="\" set "CAND=%CAND:~0,-1%"
if not exist "%CAND%\bin\java.exe" exit /b 1
if "%NEED_JAVAC%"=="1" if not exist "%CAND%\bin\javac.exe" exit /b 1
set "VER_TMP=%TEMP%\nexi_javaver.txt"
"%CAND%\bin\java.exe" -version >"%VER_TMP%" 2>&1
set "VER_STR="
for /f "usebackq tokens=1-3 delims= " %%A in ("%VER_TMP%") do (
    if not defined VER_STR (
        if /i "%%B"=="version" set "VER_STR=%%~C"
    )
)
del /q "%VER_TMP%" >nul 2>&1
if not defined VER_STR exit /b 1

:check_ver_num
if not defined VER_STR exit /b 1
set "MAJ="
set "MIN="
for /f "tokens=1,2 delims=._-+" %%A in ("%VER_STR%") do (
    set "MAJ=%%A"
    set "MIN=%%B"
)
if "%MAJ%"=="1" set "MAJ=%MIN%"
set /a "MAJ_NUM=0+%MAJ%" 2>nul
if %MAJ_NUM% geq 17 (
    set "FOUND_JDK_HOME=%CAND%"
    set "FOUND_JAVA_VER=%VER_STR%"
    exit /b 0
)
exit /b 1

:download_portable_jdk
echo First-time setup: downloading portable Java 21 runtime ^(no installation required^)...
if not exist "%PORTABLE_JDK_ROOT%" mkdir "%PORTABLE_JDK_ROOT%"
set "ARCH=x64"
if /i "%PROCESSOR_ARCHITECTURE%"=="ARM64" set "ARCH=aarch64"
if /i "%PROCESSOR_ARCHITEW6432%"=="ARM64" set "ARCH=aarch64"
set "JDK_URL=https://api.adoptium.net/v3/binary/latest/21/ga/windows/%ARCH%/jdk/hotspot/normal/eclipse"
set "JDK_ZIP=%PORTABLE_JDK_ROOT%\jdk21.zip"
set "JDK_TMP=%PORTABLE_JDK_ROOT%\extract_tmp"
powershell -NoProfile -Command "$ErrorActionPreference = 'Stop'; try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 -bor [Net.SecurityProtocolType]::Tls13 } catch { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 }; $ProgressPreference = 'SilentlyContinue'; Invoke-WebRequest -Uri $env:JDK_URL -OutFile $env:JDK_ZIP -UseBasicParsing; if (Test-Path $env:JDK_TMP) { Remove-Item -Recurse -Force $env:JDK_TMP }; Expand-Archive -Path $env:JDK_ZIP -DestinationPath $env:JDK_TMP -Force; Remove-Item -Force $env:JDK_ZIP; $inner = Get-ChildItem -Path $env:JDK_TMP -Directory | Select-Object -First 1; if (-not $inner) { throw 'Portable JDK archive was empty.' }; if (Test-Path $env:PORTABLE_JDK_DIR) { Remove-Item -Recurse -Force $env:PORTABLE_JDK_DIR }; Move-Item -Path $inner.FullName -Destination $env:PORTABLE_JDK_DIR; Remove-Item -Recurse -Force $env:JDK_TMP"
exit /b %ERRORLEVEL%
