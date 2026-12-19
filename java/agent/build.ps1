# CreativeRedo java agent build — javac(JDK8) + jar, no Maven/Gradle.
# Usage: powershell -File java/agent/build.ps1
$ErrorActionPreference = 'Stop'

$root  = Split-Path -Parent $MyInvocation.MyCommand.Path
$src   = Join-Path $root 'src'
$libs  = Join-Path $root 'libs'
$out   = Join-Path $root 'out'
$classes = Join-Path $out 'classes'

$JDK8 = 'C:\Program Files\Java\jdk1.8.0_202\bin'
if (-not (Test-Path (Join-Path $JDK8 'javac.exe'))) { throw "JDK8 not found at $JDK8" }

# --- ASM dependency (fetch if missing; SHA1 pinned, same artifact as MCWorldAgent) ---
$asm = Join-Path $libs 'asm-9.7.jar'
if (-not (Test-Path $asm)) {
    New-Item -ItemType Directory -Force $libs | Out-Null
    Write-Host 'fetching asm-9.7.jar ...'
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/ow2/asm/asm/9.7/asm-9.7.jar' -OutFile $asm -UseBasicParsing
}
$asmSha = (Get-FileHash $asm -Algorithm SHA1).Hash.ToLower()
if ($asmSha -ne '073d7b3086e14beb604ced229c302feff6449723') { throw "asm-9.7.jar SHA1 mismatch: $asmSha" }

# --- compile ---
Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $classes | Out-Null
# Compile-time stubs (0110 GuiScreen lineage; phase2 spec section 7 route a) -> out/stubs only, never jarred.
$stubs = Join-Path $root 'stubs'
$stubClasses = Join-Path $out 'stubs'
New-Item -ItemType Directory -Force $stubClasses | Out-Null
$stubFiles = @(Get-ChildItem -Recurse -Filter *.java $stubs | ForEach-Object { $_.FullName })
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -d $stubClasses $stubFiles
if ($LASTEXITCODE -ne 0) { throw 'stub javac failed' }
$files = @(Get-ChildItem -Recurse -Filter *.java $src | ForEach-Object { $_.FullName })
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -cp "$asm;$stubClasses" -d $classes $files
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }

# --- 0223 container pass (4A-2): era-specific stub tree. IInventory net/minecraft/a/b
# collides with the 0130 stub (stack return type a/b/k vs a/c/i, same FQCN) -> separate
# stubs-0223 + src-0223 compiled against core classes only. Container is loaded via
# Class.forName(newScreen) at runtime, so no compile-time coupling to core src.
$stubs223 = Join-Path $root 'stubs-0223'
$stub223Classes = Join-Path $out 'stubs-0223'
New-Item -ItemType Directory -Force $stub223Classes | Out-Null
$stub223Files = @(Get-ChildItem -Recurse -Filter *.java $stubs223 | ForEach-Object { $_.FullName })
$stub223Files += @(Get-ChildItem -Recurse -Filter *.java (Join-Path $stubs 'org') | ForEach-Object { $_.FullName })
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -d $stub223Classes $stub223Files
if ($LASTEXITCODE -ne 0) { throw '0223 stub javac failed' }
$src223 = Join-Path $root 'src-0223'
$files223 = @(Get-ChildItem -Recurse -Filter *.java $src223 | ForEach-Object { $_.FullName })
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -cp "$stub223Classes;$classes" -d $classes $files223
if ($LASTEXITCODE -ne 0) { throw '0223 container javac failed' }
# bx/k alias -> real a/b/k remap (javac type-shadows-package workaround, see tools/Relocate0223.java).
$toolsDir = Join-Path $root 'tools'
$toolOut  = Join-Path $out 'tools223'
New-Item -ItemType Directory -Force $toolOut | Out-Null
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -cp $asm -d $toolOut (Join-Path $toolsDir 'Relocate0223.java')
if ($LASTEXITCODE -ne 0) { throw 'Relocate0223 javac failed' }
$c223 = @(Get-ChildItem (Join-Path $classes 'com\creativeredo\agent') -Filter 'CreativeContainer0223*.class' | ForEach-Object { $_.FullName })
if ($c223.Count -lt 1) { throw 'CreativeContainer0223 classes missing' }
& (Join-Path $JDK8 'java.exe') -cp "$asm;$toolOut" Relocate0223 $c223
if ($LASTEXITCODE -ne 0) { throw 'Relocate0223 failed' }

# --- 5G window picker shells (5F-0d): b/i (0122/0124-1) + c/m (1231) lineages. FQCN
# collision b/i=0110 font, b/l=0130 font in the core stub tree -> isolated stubs-5g
# (stubs-0223 precedent). Loaded at runtime via Class.forName(l2NewScreen) in doOpen.
$stubs5g = Join-Path $root 'stubs-5g'
$stub5gClasses = Join-Path $out 'stubs-5g'
New-Item -ItemType Directory -Force $stub5gClasses | Out-Null
$stub5gFiles = @(Get-ChildItem -Recurse -Filter *.java $stubs5g | ForEach-Object { $_.FullName })
$stub5gFiles += @(Get-ChildItem -Recurse -Filter *.java (Join-Path $stubs 'org') | ForEach-Object { $_.FullName })
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -d $stub5gClasses $stub5gFiles
if ($LASTEXITCODE -ne 0) { throw '5g stub javac failed' }
$src5g = Join-Path $root 'src-5g'
$files5g = @(Get-ChildItem -Recurse -Filter *.java $src5g | ForEach-Object { $_.FullName })
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -cp "$stub5gClasses;$classes" -d $classes $files5g
if ($LASTEXITCODE -ne 0) { throw '5g picker javac failed' }

# --- relocate Cr* classes: default package -> com/creativeredo/agent (signer collision, 3B window) ---
# b1.7.3 jar 系 Mojang 签名件：同 loader 同默认包混装未签名 Cr* ＝ SecurityException
# （本窗 LinkCheck 实证）。字节码层允许命名包跨包继承默认包 public 类，ASM 改挂即可。
$tools = Join-Path $root 'tools'
$toolClasses = Join-Path $out 'tools'
New-Item -ItemType Directory -Force $toolClasses | Out-Null
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -cp $asm -d $toolClasses (Join-Path $tools 'CrRelocate.java')
if ($LASTEXITCODE -ne 0) { throw 'CrRelocate javac failed' }
$crFiles = @(Get-ChildItem $classes -Filter 'Cr*.class' | ForEach-Object { $_.FullName })
if ($crFiles.Count -ne 7) { throw "expected 7 Cr*.class, got $($crFiles.Count)" }
& (Join-Path $JDK8 'java.exe') -cp "$asm;$toolClasses" CrRelocate $crFiles
if ($LASTEXITCODE -ne 0) { throw 'CrRelocate failed' }
$leftover = @(Get-ChildItem $classes -Filter 'Cr*.class' -ErrorAction SilentlyContinue)
if ($leftover.Count -ne 0) { throw 'Cr* default-package copies survived relocation' }

# --- b1.8 creative GUI slice (Phase 3 spec §3.2.1 用户裁定 2026-12-13 资产豁免, AGENTS.md) ---
# allitems.png (0,0)-(176,224) → 256x256 透明片表（背景 176x208 @0,0 ＋滚动条 16x16 @0,208,
# UV 对齐 b1.8 蓝本 /256 惯例）→ classes/gui/cr_creative.png 入 agent jar。
$b18 = Join-Path ([Environment]::GetFolderPath('ApplicationData')) '.betacraft\versions\b1.8.jar'
$b18Sha = '3139E9C29B2C74F59EA04DE760AC2AF5BC21B410'
if (-not (Test-Path $b18)) { throw 'b1.8.jar missing for creative GUI slice (b18-baseline 在册件)' }
$b18Hash = (Get-FileHash $b18 -Algorithm SHA1).Hash
if ($b18Hash -ne $b18Sha) { throw "b1.8.jar SHA1 mismatch: $b18Hash" }
Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead($b18)
try {
    $allitems = $zip.GetEntry('gui/allitems.png')
    if (-not $allitems) { throw 'gui/allitems.png absent in b1.8.jar' }
    $in = $allitems.Open()
    try {
        $src = [Drawing.Image]::FromStream($in)
        $sheet = New-Object Drawing.Bitmap 256, 256
        $gfx = [Drawing.Graphics]::FromImage($sheet)
        $dst = New-Object Drawing.Rectangle 0, 0, 176, 224
        $gfx.DrawImage($src, $dst, 0, 0, 176, 224, [Drawing.GraphicsUnit]::Pixel)
        $gfx.Dispose()
        $src.Dispose()
        $texDir = Join-Path $classes 'gui'
        New-Item -ItemType Directory -Force $texDir | Out-Null
        $png = Join-Path $texDir 'cr_creative.png'
        $sheet.Save($png, [Drawing.Imaging.ImageFormat]::Png)
        $sheet.Dispose()
        # 切片钉值（本窗 2026-12-13 首生成实测；System.Drawing PNG 编码本机确定性）。
        $slicePin = 'db39eaa744404112b2618ff2393bd924d30b8580'
        $sliceHash = (Get-FileHash $png -Algorithm SHA1).Hash.ToLower()
        if ($sliceHash -ne $slicePin) { throw "cr_creative.png SHA1 mismatch: $sliceHash" }
        Write-Host "creative slice: $png  sha1=$sliceHash (pinned)"
    } finally {
        $in.Dispose()
    }
} finally {
    $zip.Dispose()
}

# --- anchor resources (fingerprints/*.json -> jar resources; route A data, AGENTS.md 锚表纪律) ---
$fpSrc = Join-Path $root 'registry\fingerprints'
$fpDst = Join-Path $classes 'fingerprints'
New-Item -ItemType Directory -Force $fpDst | Out-Null
Copy-Item (Join-Path $fpSrc '*.json') $fpDst -Force -ErrorAction SilentlyContinue
Write-Host "fingerprint resources: $((Get-ChildItem $fpDst -Filter *.json).Count) json -> jar"

# --- jar with Premain-Class + Agent-Class manifest ---
$manifest = Join-Path $out 'MANIFEST.MF'
@(
    'Manifest-Version: 1.0'
    'Premain-Class: com.creativeredo.agent.CreativeRedo'
    'Agent-Class: com.creativeredo.agent.CreativeRedo'
    'Can-Retransform-Classes: true'
    ''
) | Set-Content -Encoding ASCII $manifest

$jar = Join-Path $out 'creativeredo-agent.jar'
& (Join-Path $JDK8 'jar.exe') cfm $jar $manifest -C $classes .
if ($LASTEXITCODE -ne 0) { throw 'jar failed' }

Write-Host "built: $jar"
