#!/usr/bin/env sh
echo "Building Permafrost (needs Java 17)..."
./gradlew build && echo "Done. The mod jar is in build/libs/ (permafrost-1.19.2-0.1.0.jar)"
