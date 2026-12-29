#!/bin/bash
# V33 jar + changed classes + new clips = V34
. /tmp/claude-0/s/354283365423/scratchpad/env.sh; cd $S; set -e
rm -rf out reob stage; mkdir out reob stage
( cd src; $JAVA_HOME/bin/javac -Xmaxerrs 100 -nowarn -proc:none -g -encoding UTF-8 -cp $NAMED:$LIBS -d ../out $(for x in $(cat ../files); do echo $x.java; done) 2>&1 | grep -v '^Note' || true )
$JAVA_HOME/bin/java -cp rt:$ASM Remap reobf srg.tsv out reob $SRGJ
$JAVA_HOME/bin/java -cp ptools:$ASM Patch jar reob
cp orig/Crossed-Blades-Forge-1.20.1-33.0.0.jar stage/v34.jar
mkdir -p stage/x/assets/denji/animations stage/x/META-INF
cp -r reob/dev stage/x/; cp anims/*.json stage/x/assets/denji/animations/
sed -e 's/^version="33.0.0"/version="34.0.0"/' jar/META-INF/mods.toml > stage/x/META-INF/mods.toml
[ -f notes34.txt ] && cp notes34.txt stage/x/META-INF/cb34-bitirisler.txt
( cd stage/x; zip -q -r ../v34.jar . )
mkdir -p dist; cp stage/v34.jar dist/Crossed-Blades-Forge-1.20.1-34.0.0.jar; ls -l dist
