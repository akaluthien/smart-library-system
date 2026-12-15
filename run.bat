@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

where java >nul 2>&1
if %errorlevel% neq 0 (
    if defined JAVA_HOME (
        if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
    )
)

where java >nul 2>&1
if %errorlevel% neq 0 (
    echo [HATA] Java ^(JDK 17+^) bulunamadi. Lutfen JAVA_HOME ve PATH ayarlarinizi kontrol edin.
    pause
    exit /b 1
)

set "MVN_CMD="
where mvn >nul 2>&1
if %errorlevel% equ 0 set "MVN_CMD=mvn"

if not defined MVN_CMD if exist "%~dp0mvnw.cmd" set "MVN_CMD=%~dp0mvnw.cmd"
if not defined MVN_CMD if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" set "MVN_CMD=%MAVEN_HOME%\bin\mvn.cmd"
if not defined MVN_CMD if defined M2_HOME if exist "%M2_HOME%\bin\mvn.cmd" set "MVN_CMD=%M2_HOME%\bin\mvn.cmd"

if not defined MVN_CMD (
    for /d %%D in ("%USERPROFILE%\.maven\maven-*") do (
        if exist "%%~D\bin\mvn.cmd" set "MVN_CMD=%%~D\bin\mvn.cmd"
    )
)

if not defined MVN_CMD (
    for /d %%D in ("C:\Program Files\Apache\maven*" "C:\apache-maven*") do (
        if exist "%%~D\bin\mvn.cmd" set "MVN_CMD=%%~D\bin\mvn.cmd"
    )
)

if not defined MVN_CMD (
    echo [HATA] Apache Maven bulunamadi. Lutfen Maven kurulumunu ve PATH ayarini kontrol edin.
    pause
    exit /b 1
)

echo Akilli Kutuphane ve Calisma Alani Yonetim Sistemi baslatiliyor...
call "%MVN_CMD%" javafx:run

if %errorlevel% neq 0 (
    echo.
    echo [HATA] Uygulama baslatilirken bir hata olustu. Lutfen yukaridaki ciktiyi ve config.properties ayarlarini kontrol edin.
    pause
    exit /b %errorlevel%
)

endlocal
