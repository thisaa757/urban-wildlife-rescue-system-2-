#!/bin/sh
set -eu
cd "$(dirname "$0")"
. ./scripts/jdk.sh
if ! find_jdk; then
    echo "No JDK was found. Set JAVA_HOME to a JDK 17 or newer, then run this script again." >&2
    exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"

junit_cp=$(find lib/junit -name '*.jar' | tr '\n' ':')
mkdir -p out/production out/test
find src/main/java -name '*.java' > out/main-sources.txt
javac --release 17 -encoding UTF-8 -d out/production @out/main-sources.txt
find src/test/java -name '*.java' > out/test-sources.txt
javac --release 17 -encoding UTF-8 -cp "out/production:${junit_cp}" -d out/test @out/test-sources.txt
java -cp "out/production:out/test:${junit_cp}" cm2601.RunAllTests
