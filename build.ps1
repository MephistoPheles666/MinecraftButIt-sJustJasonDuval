param([switch]$GameTest)
$ErrorActionPreference = 'Stop'
$voiceProbeInfo = New-Object System.Diagnostics.ProcessStartInfo
$voiceProbeInfo.FileName = 'java'
$voiceProbeInfo.Arguments = '-XshowSettings:properties -version'
$voiceProbeInfo.UseShellExecute = $false
$voiceProbeInfo.CreateNoWindow = $true
$voiceProbeInfo.RedirectStandardError = $true
$voiceProbeProcess = [System.Diagnostics.Process]::Start($voiceProbeInfo)
$voiceProbeText = $voiceProbeProcess.StandardError.ReadToEnd()
$voiceProbeProcess.WaitForExit()
$voiceProbeProcess.Dispose()
$voiceJavaHomeLine = ($voiceProbeText -split "`n" | Select-String 'java.home =').ToString()
$voiceJavaHome = ($voiceJavaHomeLine -split '=',2)[1].Trim()
if (-not (Test-Path -LiteralPath (Join-Path $voiceJavaHome 'bin\javac.exe'))) { throw 'Java 25 JDK szükséges a fordításhoz.' }
$env:JAVA_HOME = $voiceJavaHome
Push-Location $PSScriptRoot
try {
    $voicePreviousPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    if ($GameTest) { & .\gradlew.bat build runClientGameTest --console=plain }
    else { & .\gradlew.bat build --console=plain }
    $ErrorActionPreference = $voicePreviousPreference
    if ($LASTEXITCODE -ne 0) { throw 'A Gradle fordítás vagy teszt nem sikerült.' }
} finally { Pop-Location }
