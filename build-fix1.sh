#!/bin/bash
cd ~/workspace/roya-vpn-carbon
export JAVA_HOME=~/workspace/tools/jdk21 GRADLE_USER_HOME=~/workspace/tools/gradle-home GRADLE_OPTS="-Xmx1536m -Djava.net.preferIPv4Stack=true"
for i in $(seq 1 30); do
  ./gradlew :app:assembleRelease --no-daemon --max-workers=1 -Dkotlin.compiler.execution.strategy=in-process > build-2512-fix1.log 2>&1 && echo OK >> build-2512-fix1.log && exit 0
  sleep 30
done
echo FAILED >> build-2512-fix1.log
