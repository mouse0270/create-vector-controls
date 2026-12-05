param([switch]$Test)
$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    # build includes all default checks; -Test is retained for existing callers.
    & ./gradlew.bat build
    if($LASTEXITCODE -ne 0){throw "Gradle failed with exit code $LASTEXITCODE"}
} finally { Pop-Location }
