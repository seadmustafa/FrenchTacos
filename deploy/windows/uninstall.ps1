$ErrorActionPreference = 'Stop'
$app = 'C:\FrenchTacos'
if (Get-Service FrenchTacos -ErrorAction SilentlyContinue) {
    Stop-Service FrenchTacos -Force
    & "$app\FrenchTacos.exe" uninstall
}
foreach ($part in 'jre', 'web', 'loyalty-api.jar', 'FrenchTacos.exe', 'FrenchTacos.xml') {
    Remove-Item "$app\$part" -Recurse -Force -ErrorAction SilentlyContinue
}
Remove-Item "$env:PUBLIC\Desktop\French Tacos*" -Force -ErrorAction SilentlyContinue
Write-Host "Aplikacioni u hoq. Databaza, konfigurimi dhe log-et mbetën te $app dhe PostgreSQL."
