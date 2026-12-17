param(
    [string]$Lecturer = 'lec',
    [switch]$ValidateOnly
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$data = Join-Path $repo 'docs/toeic-sample-course.json'
$source = Join-Path $PSScriptRoot 'ImportToeicSample.java'
$mavenRepo = Join-Path $env:USERPROFILE '.m2/repository/org/mongodb'
$driverVersion = '5.0.1'
$classpath = @('bson', 'bson-record-codec', 'mongodb-driver-core', 'mongodb-driver-sync') | ForEach-Object {
    $jar = Join-Path $mavenRepo "$_/$driverVersion/$_-$driverVersion.jar"
    if (-not (Test-Path -LiteralPath $jar)) {
        throw "Missing the MongoDB driver dependency $($_)-$driverVersion.jar. Build EngMaster once to populate Maven's cache."
    }
    $jar
}

$javaName = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { 'java' }
$mode = if ($ValidateOnly) { 'validate' } else { 'import' }
& $javaName '-Dfile.encoding=UTF-8' -cp ($classpath -join [IO.Path]::PathSeparator) $source $data $Lecturer $mode
exit $LASTEXITCODE
