$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $out = 'build\timing'
    New-Item -ItemType Directory -Force -Path $out | Out-Null
    & javac.exe -encoding UTF-8 -d $out app\src\main\java\dev\depth\extender\WaitFuture.java tools\WallClock.java
    if ($LASTEXITCODE -ne 0) { throw 'Desktop compilation failed.' }
    & java.exe -cp $out dev.depth.extender.WallClock
    if ($LASTEXITCODE -ne 0) { throw 'Timing tests failed.' }
} finally { Pop-Location }
