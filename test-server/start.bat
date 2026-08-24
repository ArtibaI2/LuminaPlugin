@echo off
title LuminaDrop Test Server (Purpur 1.21.4 - Low RAM Mode)
echo =======================================================================
echo   Starting LuminaDrop Local Test Server (Purpur 1.21.4 - Java 21)
echo =======================================================================
java -Xms64M -Xmx1024M -XX:+UseSerialGC -Xss256k -XX:CICompilerCount=2 -jar server.jar --nogui
pause
