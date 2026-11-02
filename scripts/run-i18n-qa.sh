#!/usr/bin/env bash
# Existing verified artifacts, five isolated real Gephi launches; no routing server/provider.
set -euo pipefail
cd "$(dirname "$0")/.."
jdk=${QA_JDK:-/usr/lib/jvm/temurin-17-jdk-amd64}
mkdir -p target/qa/i18n/classes
python3 - <<'PY'
from pathlib import Path
cp=':'.join(str(p) for p in Path('target/runtime/gephi-0.11.1').rglob('*.jar') if 'locale' not in p.parts)
Path('target/qa/i18n/javac.args').write_text('-encoding\nUTF-8\n-cp\n'+cp+':modules/Text2Gephi/target/text2gephi-0.2.1.jar\n-d\ntarget/qa/i18n/classes\nscripts/qa/LanguageProbe.java\nscripts/qa/LanguageScenario.java\n')
PY
"$jdk/bin/javac" @target/qa/i18n/javac.args
printf 'Premain-Class: qa.LanguageProbe\n\n' > target/qa/i18n/manifest.mf
"$jdk/bin/jar" cfm target/qa/i18n/probe.jar target/qa/i18n/manifest.mf -C target/qa/i18n/classes qa/LanguageProbe.class
"$jdk/bin/jar" cf target/qa/i18n/scenario.jar -C target/qa/i18n/classes qa/LanguageScenario.class
cp -a modules/Text2Gephi/target/nbm/clusters/plugins target/runtime/gephi-0.11.1/
if ! rg -q '^plugins$' target/runtime/gephi-0.11.1/etc/gephi.clusters; then printf 'plugins\n' >> target/runtime/gephi-0.11.1/etc/gephi.clusters; fi
Xvfb :95 -screen 0 1280x960x24 > target/qa/i18n/xvfb.log 2>&1 & xvfb=$!
gephi=""
trap 'if test -n "$gephi"; then kill "$gephi" 2>/dev/null || true; fi; kill "$xvfb" 2>/dev/null || true' EXIT
for native in en:US fr:FR zh:CN it:IT de:DE; do
 lang=${native%:*}; output="$PWD/target/qa/i18n/$lang"; mkdir -p "$output"
 rm -f "$output/done" "$output/error.txt" "$output/layout-error.txt"
 profile="$output/profile-$(date +%s)"
 DISPLAY=:95 setsid target/runtime/gephi-0.11.1/bin/gephi --jdkhome "$jdk" --userdir "$profile/userdir" --cachedir "$profile/cache" --locale "$native" -J-Xmx2g -J-Djava.util.prefs.userRoot="$profile/preferences" -J-Di18n.qa.language="$lang" -J-Di18n.qa.output="$output" -J-javaagent:"$PWD/target/qa/i18n/probe.jar"="$PWD/target/qa/i18n/scenario.jar" > "$output/gephi.log" 2>&1 & gephi=$!
 for i in $(seq 1 150); do
  if test -f "$output/done" || test -f "$output/error.txt"; then break; fi
  if ! kill -0 "$gephi" 2>/dev/null; then break; fi
  sleep 1
 done
 kill "$gephi" 2>/dev/null || true; wait "$gephi" 2>/dev/null || true; gephi=""
 if test -f "$output/error.txt"; then cat "$output/error.txt"; exit 1; fi
 if ! test -f "$output/done"; then tail -40 "$output/gephi.log"; exit 1; fi
 printf '%s: ' "$native"; cat "$output/done"
done
