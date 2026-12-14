# Sourced by the native QA entry points, from the project root.
version=${QA_GEPHI:-0.11.4}
case "$version" in
    0.11.1|0.11.4) ;;
    *) echo "Unsupported QA_GEPHI $version" >&2; exit 2 ;;
esac
export QA_RUNTIME="target/runtime/gephi-$version"
if ! test -x "$QA_RUNTIME/bin/gephi"; then
    MAVEN_SKIP_RC=1 MAVEN_OPTS="" JAVA_HOME="$jdk" mvn -B -ntp -f server/pom.xml \
        org.apache.maven.plugins:maven-dependency-plugin:3.9.0:unpack \
        "-Dartifact=org.gephi:gephi:$version:tar.gz:linux-x64" "-DoutputDirectory=$PWD/target/runtime"
fi
test -x "$QA_RUNTIME/bin/gephi"
cp -a modules/Text2Gephi/target/nbm/clusters/plugins "$QA_RUNTIME/"
if ! rg -q '^plugins$' "$QA_RUNTIME/etc/gephi.clusters"; then
    printf 'plugins\n' >> "$QA_RUNTIME/etc/gephi.clusters"
fi
echo "Testing Gephi $version with $jdk"
