# ==========================================================
# LuminaDrop Build Script
# ==========================================================
$ErrorActionPreference = "Stop"

$root = $PSScriptRoot
$cpJars = (Get-ChildItem -Recurse -Filter "*.jar" -Path "$root\test-server\libraries", "$root\test-server\versions").FullName -join ";"
$javaFiles = (Get-ChildItem -Recurse -Filter "*.java" -Path "$root\src\main\java").FullName
$buildDir = "$root\build_temp"

if (Test-Path $buildDir) { Remove-Item -Recurse -Force $buildDir }
New-Item -ItemType Directory -Force -Path $buildDir | Out-Null

Write-Host "Compiling LuminaDrop Java 21 sources..." -ForegroundColor Cyan
javac -encoding UTF-8 -proc:none -cp $cpJars -d $buildDir $javaFiles

if ($LASTEXITCODE -eq 0) {
    Write-Host "Java compilation succeeded! Packaging JAR..." -ForegroundColor Green
    Copy-Item -Recurse -Path "$root\src\main\resources\*" -Destination $buildDir
    
    $pluginJar = "$root\test-server\plugins\LuminaDrop-1.0.0.jar"
    jar cvf $pluginJar -C $buildDir . | Out-Null
    Remove-Item -Recurse -Force $buildDir
    
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host " [SUCCESS] LuminaDrop-1.0.0.jar built and deployed to test-server/plugins/" -ForegroundColor Green
    Write-Host "==========================================================" -ForegroundColor Green
} else {
    Write-Host "[ERROR] Compilation failed with code $LASTEXITCODE" -ForegroundColor Red
}
