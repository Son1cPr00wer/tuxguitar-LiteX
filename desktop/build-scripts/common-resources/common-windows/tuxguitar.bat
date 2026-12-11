@ECHO OFF

::SCRIPT DIR
SET "TG_START=%cd%"
cd %~dp0
SET "TG_DIR=."
::JAVA
SET "JAVA=jre\bin\java"
::LIBRARY_PATH
SET "JAVA_LIBRARY_PATH=%JAVA_LIBRARY_PATH%;lib\"
::CLASSPATH
SET "JAVA_CLASSPATH=%JAVA_CLASSPATH%;lib\*"
SET "JAVA_CLASSPATH=%JAVA_CLASSPATH%;share\"
SET "JAVA_CLASSPATH=%JAVA_CLASSPATH%;dist\"
::MAINCLASS
SET "TG_MAIN_CLASS=app.tuxguitar.app.TGMainSingleton"
::JVM OPTIONS (access to the JDK software synthesizer used by TuxGuitar Synthesizer)
SET "TG_JVM_OPTS="
FOR /F "tokens=2 delims= " %%i IN ('%JAVA% -version 2^>^&1 ^| FINDSTR /i "version"') DO SET "TG_JAVA_VERSION=%%~i"
IF NOT "%TG_JAVA_VERSION:~0,2%"=="1." SET "TG_JVM_OPTS=--add-exports java.desktop/com.sun.media.sound=ALL-UNNAMED"
::LAUNCH
%JAVA% -cp %JAVA_CLASSPATH% %TG_JVM_OPTS% -Dtuxguitar.home.path=%TG_DIR% -Dtuxguitar.share.path="share" -Djava.library.path=%JAVA_LIBRARY_PATH% %TG_MAIN_CLASS% %1 %2 %3 %4 %5 %6 %7 %8 %9 %10
cd %TG_START%
