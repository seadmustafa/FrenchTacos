# Instalon French Tacos si shërbim Windows, mbi PostgreSQL-in e këtij kompjuteri.
# Çdo pyetje mund të përgjigjet edhe nga një variabël FT_<EMRI>, p.sh. FT_DB_PASSWORD (për testet).
$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$source = $PSScriptRoot
$app = 'C:\FrenchTacos'
$config = "$app\config\application.properties"

function Fail($text) { Write-Host "`nGABIM: $text" -ForegroundColor Red; exit 1 }

function Ask($key, $text, $default = '', [switch]$Secret) {
    $preset = [Environment]::GetEnvironmentVariable("FT_$key")
    if ($preset) { return $preset }
    if ($Secret) {
        $typed = (New-Object Net.NetworkCredential('', (Read-Host $text -AsSecureString))).Password
        # Në këtë dritare Ctrl+V nuk ngjit: shkruan shenjën 0x16. E zëvendësojmë me tekstin e kopjuar.
        if ($typed.Contains("$([char]0x16)")) { $typed = $typed.Replace("$([char]0x16)", "$(Get-Clipboard -Raw)") }
        $typed = ($typed -replace '[\p{Cc}\p{Cf}]').Trim()
        if ($typed) { Write-Host "  U lexuan $($typed.Length) shenja." }
        return $typed
    }
    $hint = if ($default) { " [$default]" } else { '' }
    $answer = (Read-Host "$text$hint").Trim()
    if ($answer) { $answer } else { $default }
}

# Rregullat e java.util.Properties, dhe "${" që Spring do ta lexonte si variabël.
function Escape($value) {
    $text = $value.Replace('\', '\\').Replace('${', '\\${')
    $text = -join ($text.ToCharArray() | ForEach-Object { if ([int]$_ -gt 126) { '\u{0:x4}' -f [int]$_ } else { $_ } })
    if ($text.StartsWith(' ')) { "\$text" } else { $text }
}

function Psql($database, $sql) {
    $ErrorActionPreference = 'Continue'
    $out = & $psql -w -h localhost -p $values.DB_PORT -U $values.DB_USER -d $database -XqAtc $sql 2>&1
    [pscustomobject]@{ Ok = $LASTEXITCODE -eq 0; Lines = @($out | ForEach-Object { "$_" }) }
}

function Read-Mail($suggested) {
    Write-Host "`n3. Emaili që dërgon kodet" -ForegroundColor Yellow
    $values.MAIL_HOST = Ask 'MAIL_HOST' 'Serveri SMTP' 'smtp.mail.me.com'
    $values.MAIL_PORT = Ask 'MAIL_PORT' 'Porta' '587'
    $local = $values.MAIL_HOST -eq 'localhost'
    $values.MAIL_AUTH = "$(-not $local)".ToLower()
    $values.MAIL_STARTTLS = $values.MAIL_AUTH
    if ($local) {
        $values.MAIL_FROM = 'French Tacos <no-reply@frenchtacos.local>'
        return
    }
    $icloud = $values.MAIL_HOST -eq 'smtp.mail.me.com'
    if ($icloud) {
        Write-Host 'Duhet një app-specific password nga https://account.apple.com, jo fjalëkalimi i Apple ID.'
        Write-Host 'Ka formën xxxx-xxxx-xxxx-xxxx, 19 shenja. Ngjite me klik të djathtë.'
    }
    while ($true) {
        $values.MAIL_USERNAME = Ask 'MAIL_USERNAME' 'Adresa' $suggested
        $suggested = $values.MAIL_USERNAME
        $values.MAIL_PASSWORD = Ask 'MAIL_PASSWORD' 'App-specific password (Enter për ta lënë për më vonë)' -Secret
        $values.MAIL_FROM = "French Tacos <$($values.MAIL_USERNAME)>"
        if (-not $values.MAIL_PASSWORD) {
            Write-Host 'Pa këtë, klientët nuk e marrin kodin. Hap INSTALO përsëri për ta shtuar.' -ForegroundColor Red
            return
        }
        if ($icloud -and $values.MAIL_PASSWORD -notmatch '^[a-z]{4}(-[a-z]{4}){3}$') {
            Write-Host 'Kujdes: nuk ka formën e një app-specific password. Ndoshta nuk u ngjit i plotë.' -ForegroundColor Yellow
        }
        Write-Host 'Po dërgoj një email prove...'
        try {
            $smtp = New-Object Net.Mail.SmtpClient($values.MAIL_HOST, [int]$values.MAIL_PORT)
            $smtp.EnableSsl = $true
            $smtp.Timeout = 20000
            $smtp.Credentials = New-Object Net.NetworkCredential($values.MAIL_USERNAME, $values.MAIL_PASSWORD)
            $smtp.Send($values.MAIL_USERNAME, $values.MAIL_USERNAME, 'French Tacos: prova e emailit', 'Dërgimi i kodeve punon.')
            Write-Host "Emaili i provës u dërgua te $($values.MAIL_USERNAME)." -ForegroundColor Green
            return
        } catch {
            Write-Host "Emaili i provës nuk u dërgua: $($_.Exception.GetBaseException().Message)" -ForegroundColor Red
            if ($env:FT_MAIL_PASSWORD) { Fail 'emaili i provës nuk u dërgua.' }
            Write-Host 'Provoje përsëri, ose shtyp Enter te fjalëkalimi për ta lënë për më vonë.'
        }
    }
}

function Port-Busy($port) { [bool](Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) }

if ([Environment]::OSVersion.Version.Major -lt 10) { Fail 'duhet Windows 10 ose më i ri.' }
if (-not [Environment]::Is64BitOperatingSystem) { Fail 'duhet Windows 64-bit.' }

Write-Host "`n=== French Tacos ===`n" -ForegroundColor Yellow

$keep = (Test-Path $config) -and ((Ask 'KEEP_CONFIG' 'U gjet një instalim i mëparshëm. A t''i mbaj vlerat e tij? (po/jo)' 'po') -ne 'jo')
$values = [ordered]@{}

if (-not $keep) {
    Write-Host '1. Databaza' -ForegroundColor Yellow
    $values.DB_HOST = 'localhost'
    $values.DB_PORT = Ask 'DB_PORT' 'Porta e PostgreSQL' '5432'
    $values.DB_USER = Ask 'DB_USER' 'Përdoruesi' 'postgres'
    $psql = Get-Item "$env:ProgramFiles\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object { [int]($_.Directory.Parent.Name -replace '\D.*') } | Select-Object -Last 1 -ExpandProperty FullName
    if (-not $psql) { Fail "nuk e gjeta PostgreSQL-in te $env:ProgramFiles\PostgreSQL." }
    # Një PGPASSWORD i vendosur në Windows do të kishte përparësi ndaj asaj që shkruhet këtu.
    $env:PGPASSWORD = $null
    $env:PGPASSFILE = [IO.Path]::GetTempFileName()
    try {
        while ($true) {
            $values.DB_PASSWORD = Ask 'DB_PASSWORD' 'Fjalëkalimi i PostgreSQL' -Secret
            # Skedar UTF-8 në vend të PGPASSWORD, që do t'i prishte shkronjat si "ë".
            $escaped = $values.DB_PASSWORD.Replace('\', '\\').Replace(':', '\:')
            [IO.File]::WriteAllText($env:PGPASSFILE, "*:*:*:*:$escaped`n")
            $found = Psql 'postgres' "select datname from pg_database where not datistemplate and datname <> 'postgres' order by 1"
            if ($found.Ok) { break }
            Write-Host ($found.Lines -join "`n") -ForegroundColor Red
            if ($env:FT_DB_PASSWORD) { Fail 'nuk u lidha me PostgreSQL.' }
            Write-Host 'Provoje përsëri.'
        }
        Write-Host "Lidhja punon. Databazat që gjeta: $($found.Lines -join ', ')" -ForegroundColor Green
        $suggested = if ($found.Lines.Count -eq 1) { $found.Lines[0] } else { 'frenchtacos' }
        $values.DB_NAME = Ask 'DB_NAME' 'Cilën të përdor? Nëse nuk ekziston, e krijoj' $suggested
        if ($found.Lines -cnotcontains $values.DB_NAME) {
            & (Join-Path (Split-Path $psql) 'createdb.exe') -w -h localhost -p $values.DB_PORT -U $values.DB_USER -E UTF8 -T template0 $values.DB_NAME
            if ($LASTEXITCODE -ne 0) { Fail 'databaza nuk u krijua.' }
            Write-Host "Databaza $($values.DB_NAME) u krijua." -ForegroundColor Green
        }
    } finally { Remove-Item $env:PGPASSFILE -Force }

    Write-Host "`n2. Hyrja e pronarit te paneli" -ForegroundColor Yellow
    $values.OWNER_NAME = Ask 'OWNER_NAME' 'Emri' 'Pronari'
    do { $values.OWNER_EMAIL = Ask 'OWNER_EMAIL' 'Emaili' } until ($values.OWNER_EMAIL -match '^\S+@\S+\.\S+$')
    while ($true) {
        $values.OWNER_PASSWORD = Ask 'OWNER_PASSWORD' 'Zgjidh një fjalëkalim, të paktën 12 shenja' -Secret
        if ($values.OWNER_PASSWORD.Length -lt 12) {
            if ($env:FT_OWNER_PASSWORD) { Fail 'fjalëkalimi i pronarit është i shkurtër.' }
            Write-Host 'Shumë i shkurtër.' -ForegroundColor Red
        } elseif ($values.OWNER_PASSWORD -cne (Ask 'OWNER_PASSWORD' 'Shkruaje përsëri' -Secret)) {
            Write-Host 'Nuk përputhen.' -ForegroundColor Red
        } else { break }
    }

    Read-Mail $values.OWNER_EMAIL
} else {
    $saved = [IO.File]::ReadAllLines($config)
    $missing = ($saved -contains 'MAIL_AUTH=true') -and -not ($saved -match '^MAIL_PASSWORD=.')
    if ((Ask 'CHANGE_MAIL' 'A do ta vendosësh emailin që dërgon kodet? (po/jo)' $(if ($missing) { 'po' } else { 'jo' })) -eq 'po') {
        Read-Mail ("$($saved -match '^OWNER_EMAIL=')" -replace '^OWNER_EMAIL=')
    }
}

Write-Host "`n4. Instalimi" -ForegroundColor Yellow
if (Get-Service FrenchTacos -ErrorAction SilentlyContinue) { Stop-Service FrenchTacos -Force }
New-Item -ItemType Directory -Force "$app\config", "$app\logs" | Out-Null

# SID-të: administratorët, SYSTEM, përdoruesit, LocalService. Fjalëkalimet i lexon vetëm shërbimi dhe administratori.
icacls $app /inheritance:r /grant:r '*S-1-5-32-544:(OI)(CI)F' '*S-1-5-18:(OI)(CI)F' '*S-1-5-32-545:(OI)(CI)RX' '*S-1-5-19:(OI)(CI)RX' /q | Out-Null
icacls "$app\config" /inheritance:r /grant:r '*S-1-5-32-544:(OI)(CI)F' '*S-1-5-18:(OI)(CI)F' '*S-1-5-19:(OI)(CI)RX' /q | Out-Null
icacls "$app\logs" /grant '*S-1-5-19:(OI)(CI)M' /q | Out-Null

foreach ($part in 'jre', 'web') {
    if (Test-Path "$app\$part") { Remove-Item "$app\$part" -Recurse -Force }
    Copy-Item "$source\$part" "$app\$part" -Recurse
}
Copy-Item "$source\loyalty-api.jar", "$source\FrenchTacos.exe", "$source\FrenchTacos.xml" $app -Force

if ($keep) {
    $port = [int]((Select-String -Path $config -Pattern '^PORT=(\d+)').Matches[0].Groups[1].Value)
    if ($values.Count) {
        $lines = @($saved -notmatch '^MAIL_') + @($values.GetEnumerator() | ForEach-Object { "$($_.Key)=$(Escape $_.Value)" })
        [IO.File]::WriteAllLines($config, [string[]]$lines, [Text.Encoding]::ASCII)
    }
} else {
    $port = 3000
    while (Port-Busy $port) { $port++ }
    $values.PORT = "$port"
    $values.PUBLIC_URL = "http://localhost:$port"
    $values.SECURE_COOKIES = 'false'
    $values.API_DOCS_ENABLED = 'false'
    $lines = $values.GetEnumerator() | ForEach-Object { "$($_.Key)=$(Escape $_.Value)" }
    [IO.File]::WriteAllLines($config, [string[]]$lines, [Text.Encoding]::ASCII)
}

if (-not (Get-Service FrenchTacos -ErrorAction SilentlyContinue)) {
    & "$app\FrenchTacos.exe" install | Out-Null
    if ($LASTEXITCODE -ne 0) { Fail 'shërbimi nuk u regjistrua.' }
}
# Llogari pa të drejta administratori
sc.exe config FrenchTacos obj= 'NT AUTHORITY\LocalService' | Out-Null
if ($LASTEXITCODE -ne 0) { Fail 'llogaria e shërbimit nuk u vendos.' }
Start-Service FrenchTacos

$url = "http://localhost:$port"
Write-Host 'Po niset, zakonisht nën një minutë...'
$ready = $false
$deadline = (Get-Date).AddMinutes(3)
while (-not $ready -and (Get-Date) -lt $deadline) {
    Start-Sleep 2
    try { $ready = (Invoke-WebRequest "$url/actuator/health" -UseBasicParsing -TimeoutSec 5).StatusCode -eq 200 } catch { }
}
if (-not $ready) {
    Get-Content "$app\logs\french-tacos.log", "$app\logs\FrenchTacos.err.log" -Tail 25 -Encoding UTF8 -ErrorAction SilentlyContinue
    Fail "aplikacioni nuk u nis. Dërgo rreshtat më sipër ose skedarët te $app\logs."
}

$desktop = "$env:PUBLIC\Desktop"
Set-Content "$desktop\French Tacos.url" "[InternetShortcut]`r`nURL=$url/" -Encoding ASCII
Set-Content "$desktop\French Tacos - Paneli.url" "[InternetShortcut]`r`nURL=$url/paneli" -Encoding ASCII
$link = (New-Object -ComObject WScript.Shell).CreateShortcut("$desktop\French Tacos - Log-et.lnk")
$link.TargetPath = "$app\logs"
$link.Save()

Write-Host "`nGATI. Aplikacioni punon te $url dhe niset vetë bashkë me kompjuterin." -ForegroundColor Green
Write-Host "Paneli i pronarit: $url/paneli"
Write-Host "Log-et e çdo dite: $app\logs"
if (-not $env:FT_OWNER_EMAIL) { Start-Process $url }
