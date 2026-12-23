# Instalon ZIP-in e publikuar duke iu përgjigjur pyetjeve si një njeri, dhe fotografon çdo hap.
# Vetëm për makinat e provës në GitHub: vlerat janë të shpikura.
param([string]$Zip, [string]$Out)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
Add-Type @'
using System; using System.Runtime.InteropServices;
public static class Win {
  [StructLayout(LayoutKind.Sequential)] public struct R { public int L, T, Rt, B; }
  [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);
  [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr h, int c);
  [DllImport("user32.dll")] public static extern bool MoveWindow(IntPtr h, int x, int y, int w, int t, bool r);
  [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern IntPtr FindWindow(string c, string t);
  [DllImport("user32.dll")] public static extern void keybd_event(byte k, byte s, uint f, UIntPtr e);
  [DllImport("user32.dll")] public static extern bool SetCursorPos(int x, int y);
  [DllImport("user32.dll")] public static extern void mouse_event(uint f, uint x, uint y, uint d, UIntPtr e);
  [DllImport("dwmapi.dll")] public static extern int DwmGetWindowAttribute(IntPtr h, int a, out R r, int s);
}
'@
New-Item -ItemType Directory -Force $Out | Out-Null

function Front($h) {
    # Pa një tast ALT, Windows nuk e lejon një proces tjetër të marrë fokusin.
    [Win]::keybd_event(0x12, 0, 0, [UIntPtr]::Zero); [Win]::keybd_event(0x12, 0, 2, [UIntPtr]::Zero)
    [Win]::SetForegroundWindow($h) | Out-Null
    Start-Sleep -Milliseconds 400
}
function Shot($h, $name, [switch]$NoFocus) {
    # ALT hap menytë e Explorer-it dhe të Services, ndaj ato fotografohen siç janë.
    if (-not $NoFocus) { Front $h }
    Start-Sleep -Milliseconds 700
    $r = New-Object Win+R
    [Win]::DwmGetWindowAttribute($h, 9, [ref]$r, 16) | Out-Null
    $bmp = New-Object Drawing.Bitmap ($r.Rt - $r.L), ($r.B - $r.T)
    $g = [Drawing.Graphics]::FromImage($bmp)
    $g.CopyFromScreen($r.L, $r.T, 0, 0, $bmp.Size)
    $bmp.Save("$Out\$name.png"); $g.Dispose(); $bmp.Dispose()
    Write-Host "$name $($r.Rt - $r.L)x$($r.B - $r.T)"
}
function Screen($name) {
    $b = [Windows.Forms.Screen]::PrimaryScreen.Bounds
    $bmp = New-Object Drawing.Bitmap $b.Width, $b.Height
    [Drawing.Graphics]::FromImage($bmp).CopyFromScreen(0, 0, 0, 0, $bmp.Size)
    $bmp.Save("$Out\$name.png")
}
function Window($class) {
    foreach ($i in 1..40) {
        $h = [Win]::FindWindow($class, [NullString]::Value)
        if ($h -ne [IntPtr]::Zero) { return $h }
        Start-Sleep -Milliseconds 500
    }
    throw "dritarja mungon: $class"
}
function Folder($path, $name, $wait = 4) {
    Start-Process explorer.exe $path
    try { $h = Window 'CabinetWClass' } catch { Screen "$name-ekrani"; return }
    Start-Sleep $wait
    [Win]::MoveWindow($h, 60, 60, 900, 460, $true) | Out-Null
    Start-Sleep 1
    Shot $h $name -NoFocus
    (New-Object -ComObject Shell.Application).Windows() | ForEach-Object { $_.Quit() }
    Start-Sleep 1
}

$dir = "$env:USERPROFILE\Downloads"
Expand-Archive $Zip $dir -Force
Folder "$dir\FrenchTacos-Windows" 'i-dosja' 25

Set-Content "$env:TEMP\nis.cmd" "@echo off`r`nmode con cols=96 lines=30`r`ntitle French Tacos`r`ncd /d `"$dir\FrenchTacos-Windows`"`r`ncall INSTALO.cmd" -Encoding ASCII
# Shkronja më të mëdha, që teksti të lexohet te udhëzuesi.
New-Item HKCU:\Console -Force | Out-Null
Set-ItemProperty HKCU:\Console FaceName 'Consolas'
Set-ItemProperty HKCU:\Console FontFamily 0x36 -Type DWord
Set-ItemProperty HKCU:\Console FontSize 0x00140000 -Type DWord
Start-Process conhost.exe "cmd /c `"$env:TEMP\nis.cmd`""
$console = Window 'ConsoleWindowClass'
[Win]::MoveWindow($console, 40, 40, 1130, 700, $true) | Out-Null
function Answer($text, $wait = 1.2) {
    Front $console
    [Windows.Forms.SendKeys]::SendWait("$text{ENTER}")
    Start-Sleep $wait
}
Start-Sleep 6
Answer ''                      # porta
Answer ''                      # përdoruesi
Answer 'ProveProve2026' 4      # PostgreSQL
Answer '' 4                    # databaza
Shot $console 'i-databaza'
Answer ''                      # emri
Answer 'pronari@example.com'
Answer 'vetem-per-prove-1'
Answer 'vetem-per-prove-1'
Shot $console 'i-pronari'
Answer ''                      # smtp
Answer ''                      # porta
Answer 'kodet@example.com'
Shot $console 'i-emaili'
Answer '' 2                    # pa fjalëkalim emaili
$ok = $false
foreach ($i in 1..60) { Start-Sleep 2; try { $ok = (Invoke-WebRequest http://localhost:3000/actuator/health -UseBasicParsing -TimeoutSec 4).StatusCode -eq 200 } catch { }; if ($ok) { break } }
Start-Sleep 8
Shot $console 'i-gati'
if (-not $ok) { throw 'aplikacioni nuk u nis' }

Folder 'C:\FrenchTacos\logs' 'n-loget'
Start-Process mmc.exe 'services.msc'
$mmc = Window 'MMCMainFrame'
Start-Sleep 4
[Win]::MoveWindow($mmc, 60, 60, 1000, 520, $true) | Out-Null
[Win]::SetCursorPos(480, 206) | Out-Null
[Win]::mouse_event(2, 0, 0, 0, [UIntPtr]::Zero); [Win]::mouse_event(4, 0, 0, 0, [UIntPtr]::Zero); Start-Sleep 1
[Windows.Forms.SendKeys]::SendWait('French T'); Start-Sleep 2
Shot $mmc 'n-sherbimi' -NoFocus
