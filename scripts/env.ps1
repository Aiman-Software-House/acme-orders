$local = Join-Path $PSScriptRoot 'local.ps1'          # gitignored; defines $env:ACME_JDK21_HOME
if (Test-Path $local) { . $local }
if (-not $env:ACME_JDK21_HOME) { throw 'Create scripts\local.ps1 containing: $env:ACME_JDK21_HOME = "<path to JDK 21>"' }
$env:JAVA_HOME = $env:ACME_JDK21_HOME
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
