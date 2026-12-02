#!/usr/bin/env bash
# Prints a JAVA_HOME with JDK 21 or newer, for the Makefile. Order: $JAVA_HOME, macOS java_home,
# JDKs under ~/.jdks (where IntelliJ IDEA downloads them), then whatever `java` is on the PATH.
set -euo pipefail

major() { "$1/bin/java" -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.specification.version/ {print $2}' | cut -d. -f1; }
ok() { [[ -x "$1/bin/java" ]] && (( $(major "$1") >= 21 )); }

if [[ -n "${JAVA_HOME:-}" ]] && ok "$JAVA_HOME"; then echo "$JAVA_HOME"; exit 0; fi
if [[ -x /usr/libexec/java_home ]] && home=$(/usr/libexec/java_home -v 21+ 2>/dev/null) && ok "$home"; then echo "$home"; exit 0; fi
for home in "$HOME"/.jdks/*/Contents/Home "$HOME"/.jdks/*; do
  if ok "$home"; then echo "$home"; exit 0; fi
done
if command -v java >/dev/null; then
  home=$(java -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.home/ {print $2}')
  if ok "$home"; then echo "$home"; exit 0; fi
fi
echo "No JDK 21+ found. Install one (e.g. brew install --cask temurin@21) or set JAVA_HOME." >&2
exit 1
