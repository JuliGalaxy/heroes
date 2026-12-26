param([switch]$Verify)

$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    $lib = 'libs/heroes_task_lib-1.0-SNAPSHOT.jar'
    $classes = 'build/classes'
    $jar = 'obf.jar'
    New-Item -ItemType Directory -Force -Path $classes | Out-Null
    $sources = Get-ChildItem -LiteralPath 'src/programs' -Filter '*.java' -File
    & javac --release 17 -encoding UTF-8 -cp $lib -d $classes $sources.FullName
    if ($LASTEXITCODE -ne 0) { throw 'javac failed to compile the project.' }

    if ($Verify) {
        $testClasses = 'build/test-classes'
        New-Item -ItemType Directory -Force -Path $testClasses | Out-Null
        $testSources = Get-ChildItem -LiteralPath 'tests/programs' -Filter '*.java' -File
        & javac --release 17 -encoding UTF-8 -cp "$lib;$classes" -d $testClasses $testSources.FullName
        if ($LASTEXITCODE -ne 0) { throw 'javac failed to compile the tests.' }
        & java -cp "$lib;$classes;$testClasses" programs.AlgorithmsTest
        if ($LASTEXITCODE -ne 0) { throw 'Algorithm tests failed.' }
    }

    & jar --create --file $jar -C $classes programs
    if ($LASTEXITCODE -ne 0) { throw 'jar failed to create the plugin.' }
}
finally {
    Pop-Location
}
