name: Build APK from Source ZIP

on:
  push:
    branches: [ main, master ]
    paths:
      - 'source/*.zip'
  workflow_dispatch:
    inputs:
      zip_file:
        description: 'ZIP path in repository (e.g. source/aurora-ronzw2a.zip)'
        required: false
        default: 'source/aurora-ronzw2a.zip'

jobs:
  build-apk:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Extract source ZIP
        run: |
          rm -rf work
          mkdir -p work
          TARGET_ZIP="${{ github.event.inputs.zip_file }}"
          if [ -z "$TARGET_ZIP" ] || [ ! -f "$TARGET_ZIP" ]; then
            TARGET_ZIP=$(ls -t source/*.zip 2>/dev/null | head -n 1)
          fi
          echo "Extracting: $TARGET_ZIP"
          test -n "$TARGET_ZIP" && test -f "$TARGET_ZIP"
          unzip -o "$TARGET_ZIP" -d work

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v3

      - name: Assemble Debug APK
        run: |
          PROJECT_DIR="work"
          if [ ! -f "$PROJECT_DIR/build.gradle.kts" ] && [ ! -f "$PROJECT_DIR/build.gradle" ]; then
            FOUND_GRADLE=$(find work -maxdepth 3 -name "build.gradle.kts" -o -name "build.gradle" | head -n 1)
            if [ -n "$FOUND_GRADLE" ]; then
              PROJECT_DIR=$(dirname "$FOUND_GRADLE")
            fi
          fi
          echo "Building in: $PROJECT_DIR"
          cd "$PROJECT_DIR"
          if [ ! -f "./gradlew" ]; then
            gradle wrapper --gradle-version 8.7
          fi
          chmod +x ./gradlew
          ./gradlew assembleDebug --no-daemon

      - name: Upload APK artifact
        uses: actions/upload-artifact@v4
        with:
          name: ronz-w2a-apk
          path: work/**/app/build/outputs/apk/debug/*.apk
          if-no-files-found: error
