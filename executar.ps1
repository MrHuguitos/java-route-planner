param(
    [string]$Malha = 'data/rn.txt',
    [string]$PastaDados = 'data/sistema',
    [switch]$Testes,
    [ValidateSet('auto', 'sempre', 'nunca')]
    [string]$Cores = 'auto'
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
$modoConsoleAnterior = $null
$handleConsoleProjeto = [IntPtr]::Zero
try {
    New-Item -ItemType Directory -Path build/classes -Force | Out-Null
    $fontesProjeto = Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.java' | Select-Object -ExpandProperty FullName
    & $compiladorProjeto -encoding UTF-8 -Xlint:all -d build/classes $fontesProjeto
    if ($LASTEXITCODE -ne 0) { throw 'A compilação falhou.' }
    $ansiConsoleProjeto = $false
    $larguraConsoleProjeto = 76
    if (-not [Console]::IsOutputRedirected) {
        try {
            $larguraConsoleProjeto = [Console]::WindowWidth - 1
            if ($Cores -ne 'nunca') {
                if (-not ('RoutePlannerConsole' -as [type])) {
                    Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
public static class RoutePlannerConsole {
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern IntPtr GetStdHandle(int nStdHandle);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool GetConsoleMode(IntPtr handle, out uint mode);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool SetConsoleMode(IntPtr handle, uint mode);
}
'@
                }
                $handleConsoleProjeto = [RoutePlannerConsole]::GetStdHandle(-11)
                [uint32]$modoAtualProjeto = 0
                if ([RoutePlannerConsole]::GetConsoleMode($handleConsoleProjeto, [ref]$modoAtualProjeto)) {
                    $ansiConsoleProjeto = [RoutePlannerConsole]::SetConsoleMode($handleConsoleProjeto, ($modoAtualProjeto -bor 4))
                    if ($ansiConsoleProjeto) { $modoConsoleAnterior = $modoAtualProjeto }
                }
            }
        } catch { $ansiConsoleProjeto = $false }
    }
    $parametrosJavaProjeto = @("-Drouteplanner.cores=$Cores",
        "-Drouteplanner.ansi=$($ansiConsoleProjeto.ToString().ToLowerInvariant())",
        "-Drouteplanner.largura=$larguraConsoleProjeto")
    if ($Testes) { & $javaProjeto @parametrosJavaProjeto -cp build/classes TestesSistema }
    else { & $javaProjeto @parametrosJavaProjeto -cp build/classes Main $Malha $PastaDados }
    if ($LASTEXITCODE -ne 0) { throw 'A execução falhou.' }
} finally {
    if ($null -ne $modoConsoleAnterior) {
        [void][RoutePlannerConsole]::SetConsoleMode($handleConsoleProjeto, $modoConsoleAnterior)
    }
    Pop-Location
}
