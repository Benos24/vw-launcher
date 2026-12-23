# Windows version of build.sh: builds VW-Launcher.apk with the Android SDK tools only (no Gradle).
#   powershell -ExecutionPolicy Bypass -File build.ps1            build and sign
#   powershell -ExecutionPolicy Bypass -File build.ps1 -NoSign    build only (build\aligned.apk)
# Unlike build.sh, never creates a signing key: another key would make Android refuse the update.
param([switch]$NoSign)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr" }
$bt = "$sdk\build-tools\35.0.0"
$jar = "$sdk\platforms\android-33\android.jar"
$java = "$env:JAVA_HOME\bin\java.exe"
$javac = "$env:JAVA_HOME\bin\javac.exe"
$certificate = 'd5b1fe855de57aeee5f5fbdd98d4ee74abf3c70a24f6ac357c60f1c6b1fab016'
foreach ($f in $bt, $jar, $java, $javac) { if (-not (Test-Path $f)) { throw "Introuvable : $f" } }

function Assert-Ok($step) { if ($LASTEXITCODE -ne 0) { throw "ECHEC : $step" } }
# javac and d8 read long lists from a file: Windows limits the length of a command line
function Write-List($path, $lines) { [IO.File]::WriteAllLines($path, [string[]]$lines) }

if (Test-Path build) { Remove-Item build -Recurse -Force }
New-Item -ItemType Directory build\gen, build\classes, build\dex | Out-Null

& "$bt\aapt2.exe" compile --dir res -o build\res.zip
Assert-Ok 'aapt2 compile'
& "$bt\aapt2.exe" link -I $jar -A assets --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 33 `
  --java build\gen -o build\base.apk build\res.zip
Assert-Ok 'aapt2 link'

Write-List "$PSScriptRoot\build\sources.txt" (Get-ChildItem src, build\gen -Recurse -Filter *.java |
  ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' })
& $javac -nowarn -source 8 -target 8 -encoding UTF-8 -cp $jar -d build\classes '@build\sources.txt'
Assert-Ok 'javac'

Write-List "$PSScriptRoot\build\classes.txt" (Get-ChildItem build\classes -Recurse -Filter *.class | ForEach-Object FullName)
& $java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib $jar --output build\dex '@build\classes.txt'
Assert-Ok 'd8'

Copy-Item build\base.apk build\unsigned.apk
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open("$PSScriptRoot\build\unsigned.apk", 'Update')
try { [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$PSScriptRoot\build\dex\classes.dex", 'classes.dex') }
finally { $zip.Dispose() }
& "$bt\zipalign.exe" -f -p 4 build\unsigned.apk build\aligned.apk
Assert-Ok 'zipalign'
if ($NoSign) { 'COMPILATION OK (non signe) : build\aligned.apk'; exit 0 }

if (-not (Test-Path release.keystore)) { throw 'release.keystore manquant : copier la cle d''origine ici (ne jamais en creer une autre).' }
$hadPass = [bool]$env:KS_PASS
if (-not $hadPass) {
  if (Test-Path keystore.pass) { $env:KS_PASS = (Get-Content keystore.pass -TotalCount 1).Trim() }
  else {
    $secret = Read-Host 'Mot de passe de la cle' -AsSecureString
    $env:KS_PASS = (New-Object Net.NetworkCredential '', $secret).Password
  }
}
try {
  & $java -jar "$bt\lib\apksigner.jar" sign --ks release.keystore --ks-pass env:KS_PASS --key-pass env:KS_PASS `
    --out build\signed.apk build\aligned.apk
  Assert-Ok 'signature'
} finally { if (-not $hadPass) { Remove-Item Env:KS_PASS -ErrorAction SilentlyContinue } }

$report = & $java -jar "$bt\lib\apksigner.jar" verify --print-certs build\signed.apk
Assert-Ok 'verification'
if (-not ($report -match $certificate)) { throw 'Mauvaise cle : Android refuserait cette mise a jour.' }
Copy-Item build\signed.apk VW-Launcher.apk -Force
"COMPILATION OK : VW-Launcher.apk ($([math]::Round((Get-Item VW-Launcher.apk).Length / 1KB)) Ko)"
