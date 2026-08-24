Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   Starting LuminaDrop Local Test Server (Purpur 1.21.4)  " -ForegroundColor Yellow
Write-Host "==========================================================" -ForegroundColor Cyan
Set-Location -Path $PSScriptRoot
java -Xms64M -Xmx1024M -XX:+UseSerialGC -Xss256k -XX:CICompilerCount=2 -jar server.jar --nogui
