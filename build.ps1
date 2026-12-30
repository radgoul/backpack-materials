# Builds bpmaterials-1.1.0.jar with plain javac against the jars your Prism instance already uses.
# Only reads from the instance / Prism libraries; writes only inside this folder.
$ErrorActionPreference = 'Stop'
$instance = "Miladycraft_1.6_ALPHA"   # your Prism instance name
$root = $PSScriptRoot
$lib  = "$env:APPDATA\PrismLauncher\libraries"
$mods = "$env:APPDATA\PrismLauncher\instances\$instance\.minecraft\mods"

$cp = @(
  "$lib\net\minecraft\client\1.21.1-20240808.144430\client-1.21.1-20240808.144430-srg.jar",
  "$lib\net\neoforged\neoforge\21.1.264\neoforge-21.1.264-client.jar",
  "$lib\net\neoforged\neoforge\21.1.264\neoforge-21.1.264-universal.jar",
  "$lib\net\neoforged\fancymodloader\loader\4.0.45\loader-4.0.45.jar",
  "$lib\net\neoforged\bus\8.0.5\bus-8.0.5.jar",
  "$lib\net\neoforged\mergetool\2.0.0\mergetool-2.0.0-api.jar",
  "$lib\com\mojang\brigadier\1.3.10\brigadier-1.3.10.jar",
  "$lib\com\mojang\datafixerupper\8.0.16\datafixerupper-8.0.16.jar",
  "$lib\com\mojang\logging\1.2.7\logging-1.2.7.jar",
  "$lib\it\unimi\dsi\fastutil\8.5.12\fastutil-8.5.12.jar",
  "$lib\com\google\guava\guava\32.1.2-jre\guava-32.1.2-jre.jar",
  "$lib\com\electronwill\night-config\core\3.8.3\core-3.8.3.jar",
  "$lib\io\netty\netty-buffer\4.1.97.Final\netty-buffer-4.1.97.Final.jar",
  "$lib\io\netty\netty-common\4.1.97.Final\netty-common-4.1.97.Final.jar",
  "$lib\org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar",
  "$lib\org\joml\joml\1.10.5\joml-1.10.5.jar",
  "$lib\net\fabricmc\sponge-mixin\0.16.4+mixin.0.8.7\sponge-mixin-0.16.4+mixin.0.8.7.jar",
  "$mods\forgematica-0.4.2+mc1.21.1.jar",
  "$mods\mafglib-0.4.3+mc1.21.1.jar",
  "$mods\sophisticatedbackpacks-1.21.1-3.26.14.2222.jar",
  "$mods\sophisticatedcore-1.21.1-1.5.17.2426.jar",
  "$mods\curios-neoforge-9.5.1+1.21.1.jar"
)
foreach ($j in $cp) { if (-not (Test-Path $j)) { throw "Missing classpath jar: $j" } }

# A UTF-8 byte-order mark makes NeoForge reject neoforge.mods.toml ("not a valid mod file").
Get-ChildItem "$root\src\main\resources" -Recurse -File | ForEach-Object {
  $b = [IO.File]::ReadAllBytes($_.FullName)
  if ($b.Length -ge 3 -and $b[0] -eq 0xEF -and $b[1] -eq 0xBB -and $b[2] -eq 0xBF) { throw "UTF-8 BOM in $($_.FullName): save it without BOM" }
}

$out = "$root\build"
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force "$out\classes" | Out-Null

$src = Get-ChildItem "$root\src\main\java" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 21 -proc:none -encoding UTF-8 -Xlint:-options -cp ($cp -join ';') -d "$out\classes" @src
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Copy-Item -Recurse "$root\src\main\resources\*" "$out\classes"
New-Item -ItemType Directory -Force "$root\dist" | Out-Null
$jar = "$root\dist\bpmaterials-1.1.0.jar"
if (Test-Path $jar) { Remove-Item $jar }
& jar --create --file $jar -C "$out\classes" .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }
Write-Host "Built $jar"
