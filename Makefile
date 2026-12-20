.PHONY: devices build build-release install run logs test-device watch clean

APP_ID := id.rflihmmm.sakura
GRADLE := ./gradlew

devices:
	adb devices

build:
	$(GRADLE) :androidApp:assembleDebug

build-release:
	$(GRADLE) :androidApp:assembleRelease

install:
	$(GRADLE) :androidApp:installDebug

run:
	adb shell monkey -p $(APP_ID) 1

logs:
	adb logcat --pid="$$(adb shell pidof $(APP_ID))"

test-device: devices install run

watch: devices install run
	$(GRADLE) :androidApp:installDebug --continuous

clean:
	$(GRADLE) clean
