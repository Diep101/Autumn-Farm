#!/bin/sh
# Biên dịch và chạy game (cần JDK 17 trở lên)
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java") && java -cp out farm.Main
