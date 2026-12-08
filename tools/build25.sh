#!/bin/bash
# Compiles the labs that need Java 25 (java25/) into target/java25, against target/classes (run mvn package first).
#   tools/build25.sh JAVA25_HOME
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf target/java25 && mkdir -p target/java25
"$1/bin/javac" --release 25 --add-modules jdk.incubator.vector -Xlint:all -cp target/classes -d target/java25 \
  $(find java25 -name '*.java') 2>&1 | grep -v incubator || true
ls target/java25/speed/java25/Labs25.class > /dev/null
