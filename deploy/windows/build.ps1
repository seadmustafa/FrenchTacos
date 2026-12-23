# Ndërton FrenchTacos-Windows.zip. JAVA_HOME duhet të tregojë një JRE 21 për Windows x64.
$ErrorActionPreference = 'Stop'
$root = Resolve-Path "$PSScriptRoot\..\.."
$out = "$root\dist-windows\FrenchTacos-Windows"
$files = "$out\skedaret"
if (Test-Path "$root\dist-windows") { Remove-Item "$root\dist-windows" -Recurse -Force }
New-Item -ItemType Directory $files | Out-Null

Invoke-WebRequest 'https://github.com/winsw/winsw/releases/download/v2.12.0/WinSW.NET461.exe' -OutFile "$files\FrenchTacos.exe" -UseBasicParsing
if ((Get-FileHash "$files\FrenchTacos.exe").Hash -ne 'B5066B7BBDFBA1293E5D15CDA3CAAEA88FBEAB35BD5B38C41C913D492AADFC4F') { throw 'WinSW: SHA-256 i gabuar' }

Copy-Item "$PSScriptRoot\INSTALO.cmd", "$PSScriptRoot\HIQE.cmd", "$PSScriptRoot\LEXOME.txt" $out
Copy-Item "$PSScriptRoot\FrenchTacos.xml" $files
# Windows PowerShell 5.1 i lexon shkronjat "ë" dhe "ç" saktë vetëm me BOM.
foreach ($script in 'install.ps1', 'uninstall.ps1') {
    $text = [IO.File]::ReadAllText("$PSScriptRoot\$script", [Text.Encoding]::UTF8)
    [IO.File]::WriteAllText("$files\$script", $text, (New-Object Text.UTF8Encoding $true))
}
Copy-Item "$root\backend\target\loyalty-api.jar" $files
Copy-Item "$root\frontend\dist" "$files\web" -Recurse
Copy-Item $env:JAVA_HOME "$files\jre" -Recurse
Compress-Archive $out "$root\dist-windows\FrenchTacos-Windows.zip"
