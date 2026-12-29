S=/tmp/claude-0/s/354283365423/scratchpad; P=/home/user/Montella/crossedblades
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 LC_ALL=C.UTF-8; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
L=$S/forge/mc/libraries; ASM=$(find $L/org/ow2/asm -name '*.jar' | sort -V | tr '\n' ':')
F=$L/net/minecraftforge/forge/1.20.1-47.4.10; C=$L/net/minecraft/client/1.20.1-20230612.114412
LIBS=$(find $L -name '*.jar' ! -path '*net/minecraft/client*' ! -path '*minecraftforge/forge/*' | tr '\n' ':')
NAMED=$S/named/1forge.jar:$S/named/2uni.jar:$S/named/3mc.jar:$S/named/4gecko.jar:$S/named/5denji.jar
SRGJ="$F/forge-1.20.1-47.4.10-client.jar $F/forge-1.20.1-47.4.10-universal.jar $C/client-1.20.1-20230612.114412-srg.jar $S/forge/geckolib-forge-1.20.1-4.8.6.jar $S/orig/Crossed-Blades-Forge-1.20.1-33.0.0.jar"
