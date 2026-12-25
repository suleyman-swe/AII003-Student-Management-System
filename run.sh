#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"

# Prefer the configured JDK. PyCharm on macOS also includes a Java compiler.
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
elif [ -x "/Applications/PyCharm.app/Contents/jbr/Contents/Home/bin/javac" ]; then
    export PATH="/Applications/PyCharm.app/Contents/jbr/Contents/Home/bin:$PATH"
fi

mkdir -p out
javac --release 17 -encoding UTF-8 -d out src/*.java tests/*.java
case "${1:-}" in
    test) shift; exec java -cp out StudentApiTest "$@" ;;
    demo) exec java -cp out Main ;;
    *) exec java -cp out StudentApp "$@" ;;
esac
