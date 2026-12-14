#!/usr/bin/env sh
set -eu
mkdir -p build
javac -d build src/*.java test/FieldServiceExportServiceTest.java
java -cp build FieldServiceExportServiceTest
java -cp build Main
