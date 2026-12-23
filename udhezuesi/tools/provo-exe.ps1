# Hap FrenchTacos-Udhezuesi.exe, kalon disa hapa me tastierë dhe fotografon ekranin.
param([string]$Exe, [string]$Out)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
New-Item -ItemType Directory -Force $Out | Out-Null
function Screen($name) {
    $b = [Windows.Forms.Screen]::PrimaryScreen.Bounds
    $bmp = New-Object Drawing.Bitmap $b.Width, $b.Height
    [Drawing.Graphics]::FromImage($bmp).CopyFromScreen(0, 0, 0, 0, $bmp.Size)
    $bmp.Save("$Out\$name.png")
}
$shell = New-Object -ComObject WScript.Shell
$p = Start-Process $Exe -PassThru
Start-Sleep 7
$p.Refresh()
"Titulli: $($p.MainWindowTitle)"
if ($p.HasExited -or $p.MainWindowTitle -notlike 'French Tacos*') { Screen 'exe-gabim'; throw 'dritarja nuk u hap' }
Screen 'exe-1'
$shell.AppActivate($p.Id) | Out-Null
foreach ($i in 1..5) { [Windows.Forms.SendKeys]::SendWait('{RIGHT}'); Start-Sleep -Milliseconds 300 }
Start-Sleep 1
Screen 'exe-2'
$p.CloseMainWindow() | Out-Null
if (-not $p.WaitForExit(8000)) { throw 'nuk u mbyll' }

# Pa WebView2 duhet të hapet në Edge.
$env:WEBVIEW2_BROWSER_EXECUTABLE_FOLDER = 'C:\nuk-ekziston'
$p = Start-Process $Exe -PassThru
Start-Sleep 8
Screen 'exe-edge'
if (-not (Get-CimInstance Win32_Process -Filter "Name='msedge.exe'" | Where-Object CommandLine -like '*--app=http://127.0.0.1*')) { throw 'Edge nuk u hap' }
Get-Process msedge | Stop-Process -Force
if (-not $p.WaitForExit(8000)) { throw 'mbeti hapur pas Edge' }
