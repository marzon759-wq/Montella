#!/bin/bash
# pv.sh out yaw pitch dist ty [anim t]
D=${PVDIR:-/tmp/claude-0/s/545075250140/scratchpad/prev}
mkdir -p $D
G=../common/src/main/resources/assets/wendigo
EXTRA=""
[ -n "$6" ] && EXTRA="--anim $G/animations/wendigo.animation.json animation.wendigo.$6 --t ${7:-0}"
FOG0=${FOG0:-2000} BRIGHT=${BRIGHT:-1.6} python3 preview.py $G/geo/wendigo.geo.json $G/textures/entity/wendigo.png $D/$1.png --yaw $2 --pitch $3 --dist $4 --ty $5 --size ${SIZE:-640} $EXTRA
