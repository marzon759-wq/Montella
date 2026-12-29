#!/bin/bash
# run.sh NAME CASES SLOW W H [extra -D]
. /tmp/claude-0/s/354283365423/scratchpad/env.sh; cd $S; N=$1; G=$S/forge/run_$N
rm -rf probe/o_$N probe/r_$N; mkdir -p probe/o_$N probe/r_$N $G/mods $G/config
$JAVA_HOME/bin/javac -nowarn -proc:none -g -encoding UTF-8 -cp out:$NAMED:$LIBS -d probe/o_$N probe/src/dev/rev/denji/Probe.java 2>&1 | grep -A3 error && exit 1
cp -r out/dev probe/o_$N/ ; $JAVA_HOME/bin/java -cp rt:$ASM Remap reobf srg.tsv probe/o_$N probe/r_$N $SRGJ >/dev/null
rm -f $G/mods/*; install -m644 dist/Crossed-Blades-Forge-1.20.1-34.0.0.jar $G/mods/cb.jar; cp forge/geckolib-*.jar $G/mods/
(cd probe/r_$N; zip -q -r $G/mods/cb.jar $(find . -name 'Probe*.class'))
printf 'version:3465\nonboardAccessibility:false\npauseOnLostFocus:false\nrenderDistance:6\nsimulationDistance:5\nmaxFps:260\nenableVsync:false\nguiScale:2\ngraphicsMode:1\ntutorialStep:none\nskipMultiplayerWarning:true\nfov:0.0\nbobView:false\nnarrator:0\nentityShadows:true\nrenderClouds:"false"\n' > $G/options.txt
M=$S/forge/mc; J=$M/versions/1.20.1-forge-47.4.10/1.20.1-forge-47.4.10.json
mapfile -t A < <(python3 -I - $M $G <<'P'
import json,sys,os
m,g=sys.argv[1:3]; L=m+'/libraries'
f=json.load(open(m+'/versions/1.20.1-forge-47.4.10/1.20.1-forge-47.4.10.json')); v=json.load(open(m+'/versions/1.20.1/1.20.1.json'))
cp=[];seen=set()
for l in f['libraries']+v['libraries']:
    a=l.get('downloads',{}).get('artifact')
    if not a: continue
    if any(r.get('os',{}).get('name') not in (None,'linux') for r in l.get('rules',[]) if r['action']=='allow'): continue
    p=L+'/'+a['path']; k=':'.join(l['name'].split(':')[:2]+l['name'].split(':')[3:])
    if k in seen or not os.path.exists(p): continue
    seen.add(k); cp.append(p)
cp.append(m+'/versions/1.20.1/1.20.1.jar')
for a in f['arguments']['jvm']: print(a.replace('${library_directory}',L).replace('${classpath_separator}',':').replace('${version_name}','1.20.1'))
print('-cp');print(':'.join(cp));print(f['mainClass'])
for a in f['arguments']['game']: print(a)
P
)
D=$((60+RANDOM%900)); Xvfb :$D -screen 0 1400x900x24 >/dev/null 2>&1 & X=$!
cd $G; export DISPLAY=:$D LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null
timeout ${LIMIT:-560} $JAVA_HOME/bin/java -Xmx2G -Dprobe.cases=$2 -Dprobe.out=$S/probe/out_$N -Dprobe.slow=$3 $6 $7 "${A[@]}" --username Tester --version 1.20.1 --gameDir $G --assetsDir $M/assets --assetIndex 5 --uuid 00000000-0000-0000-0000-000000000001 --accessToken 0 --userType legacy --width $4 --height $5 > $S/probe/run_$N.log 2>&1
echo "exit $?"; kill $X
