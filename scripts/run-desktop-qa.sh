#!/usr/bin/env bash
# Test-only agent and isolated Gephi/preferences/server runtime. Requires Xvfb and JDK17.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p target
jdk=${QA_JDK:-/usr/lib/jvm/temurin-17-jdk-amd64}
if test "${QA_USE_BUILT_ARTIFACTS:-0}" != 1; then
 MAVEN_SKIP_RC=1 MAVEN_OPTS="" JAVA_HOME="$jdk" mvn -B -ntp -f modules/Text2Gephi/pom.xml package > target/qa-plugin-build.log 2>&1
 MAVEN_SKIP_RC=1 MAVEN_OPTS="" JAVA_HOME="$jdk" mvn -B -ntp -f server/pom.xml package > target/qa-server-build.log 2>&1
fi
mkdir -p target/qa/classes
if ! test -d target/runtime/gephi-0.11.1; then
 mvn -B -ntp dependency:unpack -Dartifact=org.gephi:gephi:0.11.1:tar.gz:linux-x64 -DoutputDirectory=target/runtime
fi
python3 - <<'PY'
from pathlib import Path
cp=':'.join(str(p) for p in Path('target/runtime/gephi-0.11.1').rglob('*.jar') if 'locale' not in p.parts)
Path('target/qa/javac.args').write_text('-encoding\nUTF-8\n-cp\n'+cp+':modules/Text2Gephi/target/text2gephi-0.2.1.jar\n-d\ntarget/qa/classes\nscripts/qa/DesktopProbe.java\nscripts/qa/DesktopScenario.java\n')
PY
"$jdk/bin/javac" @target/qa/javac.args
printf 'Premain-Class: qa.DesktopProbe\n\n' > target/qa/manifest.mf
"$jdk/bin/jar" cfm target/qa/desktop-probe.jar target/qa/manifest.mf -C target/qa/classes qa/DesktopProbe.class
"$jdk/bin/jar" cf target/qa/desktop-scenario.jar -C target/qa/classes qa/DesktopScenario.class
cp -a modules/Text2Gephi/target/nbm/clusters/plugins target/runtime/gephi-0.11.1/
if ! rg -q '^plugins$' target/runtime/gephi-0.11.1/etc/gephi.clusters; then printf 'plugins\n' >> target/runtime/gephi-0.11.1/etc/gephi.clusters; fi
# Fresh isolated test profile/outputs, never operator production ledger or saved preferences.
rm -f target/qa/desktop-error.txt target/qa/done target/qa/example.svg target/qa/example.png
profile="target/qa/profile-$(date +%s)"
mkdir -p "$profile"
printf 'port=19065\nruntime.directory=%s/%s/fake-runtime\n' "$PWD" "$profile" > "$profile/fake.properties"
# Refuse a reused port before starting any diagnostic server.
python3 - <<'PYPORT'
import socket
with socket.socket() as probe:
 probe.setsockopt(socket.SOL_SOCKET,socket.SO_REUSEADDR,1)
 probe.bind(('127.0.0.1',19065))
PYPORT
Xvfb :94 -screen 0 1280x960x24 > target/qa/xvfb.log 2>&1 & xvfb=$!
"$jdk/bin/java" -Drouting.config="$profile/fake.properties" -jar server/target/routing-server-0.2.1.jar --fake > target/qa/fake-server.log 2>&1 & server=$!
for i in $(seq 1 30); do
 if rg -q 'FAKE diagnostic provider' target/qa/fake-server.log; then break; fi
 if ! kill -0 "$server" 2>/dev/null; then kill "$xvfb" 2>/dev/null || true; cat target/qa/fake-server.log; exit 1; fi
 sleep 1
done
if ! rg -q 'FAKE diagnostic provider' target/qa/fake-server.log; then kill "$server" "$xvfb" 2>/dev/null || true; exit 1; fi
DISPLAY=:94 setsid target/runtime/gephi-0.11.1/bin/gephi --jdkhome "$jdk" --userdir "$PWD/$profile/gephi-userdir" --cachedir "$PWD/$profile/gephi-cache" --locale en:US -J-Xmx2g -J-Djava.util.prefs.userRoot="$PWD/$profile/preferences" -J-javaagent:"$PWD/target/qa/desktop-probe.jar"="$PWD/target/qa/desktop-scenario.jar" > target/qa/gephi.log 2>&1 & gephi=$!
trap 'kill "$gephi" "$server" "$xvfb" 2>/dev/null || true' EXIT
for i in $(seq 1 180); do
 if test -f target/qa/done || test -f target/qa/desktop-error.txt; then break; fi
 sleep 1
done
cat target/qa/desktop-report.txt 2>/dev/null || true
if test -f target/qa/desktop-error.txt; then cat target/qa/desktop-error.txt; exit 1; fi
test -f target/qa/done
