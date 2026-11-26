param(
    [string]$Malha = 'data/rn.txt',
    [string]$PastaDados = 'data/sistema',
    [switch]$Testes
)

$ErrorActionPreference = 'Stop'
$jdkLocalProjeto = Get-ChildItem -Path (Join-Path $PSScriptRoot 'build/jdk') -Filter javac.exe -Recurse -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($jdkLocalProjeto) {
    $compiladorProjeto = $jdkLocalProjeto.FullName
} elseif ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/javac.exe'))) {
    $compiladorProjeto = Join-Path $env:JAVA_HOME 'bin/javac.exe'
} else {
    $comandoCompilador = Get-Command javac.exe -ErrorAction SilentlyContinue
    if (-not $comandoCompilador) { throw 'Configure um JDK 21 ou superior no JAVA_HOME ou PATH.' }
    $compiladorProjeto = $comandoCompilador.Source
}
$javaProjeto = Join-Path (Split-Path -Parent $compiladorProjeto) 'java.exe'
$versaoCompilador = & $compiladorProjeto -version 2>&1 | Out-String
if ($versaoCompilador -notmatch 'javac (\d+)' -or [int]$Matches[1] -lt 21) {
    throw 'É necessário usar JDK 21 ou superior.'
}

Push-Location -LiteralPath $PSScriptRoot
try {
    New-Item -ItemType Directory -Path build/classes -Force | Out-Null
    $fontesProjeto = Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.java' | Select-Object -ExpandProperty FullName
    & $compiladorProjeto -encoding UTF-8 -Xlint:all -d build/classes $fontesProjeto
    if ($LASTEXITCODE -ne 0) { throw 'A compilação falhou.' }
    if ($Testes) { & $javaProjeto -cp build/classes TestesSistema }
    else { & $javaProjeto -cp build/classes Main $Malha $PastaDados }
    if ($LASTEXITCODE -ne 0) { throw 'A execução falhou.' }
} finally {
    Pop-Location
}
