#!/bin/sh
set +e

./gradlew connectedDebugAndroidTest
result=$?
adb logcat -d > emulator.log
if [ $result -eq 0 ]; then
  echo "Instrumented tests executed successfully"
else
  echo "Instrumented tests failed"
  exit $result
fi
