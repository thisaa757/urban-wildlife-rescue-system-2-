# Finds a JDK when /usr/bin/java is only the macOS stub.
find_jdk() {
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
        if "$JAVA_HOME/bin/javac" -version >/dev/null 2>&1; then
            return 0
        fi
    fi
    for candidate in \
        "$HOME/Library/Java/JavaVirtualMachines/ms-21.0.11/Contents/Home" \
        "/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home" \
        "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home" \
        "/Applications/IntelliJ IDEA.app/Contents/jbr/Contents/Home"
    do
        if [ -x "$candidate/bin/javac" ] && "$candidate/bin/javac" -version >/dev/null 2>&1; then
            JAVA_HOME=$candidate
            export JAVA_HOME
            return 0
        fi
    done
    return 1
}
