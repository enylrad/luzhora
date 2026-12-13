# Shared by the hooks: runs Gradle from the repository root with a JDK and Android SDK.
# Android Studio's JDK and default SDK locations are used when JAVA_HOME / ANDROID_HOME aren't set.
cd "$(git rev-parse --show-toplevel)" || exit 1
if [ -z "$JAVA_HOME" ]; then
    for jdk in "/c/Program Files/Android/Android Studio/jbr" \
        "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
        "/opt/android-studio/jbr"; do
        if [ -d "$jdk" ]; then
            export JAVA_HOME="$jdk"
            break
        fi
    done
fi
if [ -z "$ANDROID_HOME" ] && [ -n "$LOCALAPPDATA" ] && [ -d "$LOCALAPPDATA/Android/Sdk" ]; then
    export ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
fi

gradle() {
    sh ./gradlew --quiet "$@"
}
