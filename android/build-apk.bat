@echo off
chcp 65001 > nul
echo ====================================================
echo  ElectroFurniture Mobile - تجميع تطبيق الأندرويد APK
echo ====================================================

if defined JAVA_HOME goto :check_java
if exist "C:\Program Files\Java\jdk-21.0.12" (
    set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.12"
) else if exist "C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot" (
    set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
)

:check_java
echo استخدام JAVA_HOME: %JAVA_HOME%
echo جارٍ بناء حزمة APK (assembleDebug)...

call gradlew.bat assembleDebug

if %ERRORLEVEL% equ 0 (
    echo.
    echo ====================================================
    echo  تم إنشاء التطبيق بنجاح!
    echo  مسار الـ APK الناتج:
    echo  app\build\outputs\apk\debug\app-debug.apk
    echo ====================================================
) else (
    echo.
    echo حدث خطأ أثناء البناء. يرجى مراجعة الرسائل أعلاه.
)

pause
