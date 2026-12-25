# CreativeRedo java agent build — javac(JDK8) + jar, no Maven/Gradle.
# Usage: powershell -File java/agent/build.ps1
$ErrorActionPreference = 'Stop'

$root  = Split-Path -Parent $MyInvocation.MyCommand.Path
$src   = Join-Path $root 'src'
$libs  = Join-Path $root 'libs'
$out   = Join-Path $root 'out'
$classes = Join-Path $out 'classes'

# JDK8 寻径（照 LegacyMCLocalization 纪律）：JDK8_HOME > 本机 dev 钉值 > JAVA_HOME（CI leg：
# setup-java temurin@8 导出 JAVA_HOME）。
$jdk8Home = if ($env:JDK8_HOME) { $env:JDK8_HOME }
            elseif (Test-Path 'C:\Program Files\Java\jdk1.8.0_202\bin\javac.exe') { 'C:\Program Files\Java\jdk1.8.0_202' }
            elseif ($env:JAVA_HOME) { $env:JAVA_HOME }
            else { throw 'no JDK8 found: set JDK8_HOME or JAVA_HOME' }
$JDK8 = Join-Path $jdk8Home 'bin'
if (-not (Test-Path (Join-Path $JDK8 'javac.exe'))) { throw "JDK8 javac missing under $jdk8Home" }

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

# --- asm-commons: build-only relocation dep (fat jar 制式, 用户裁定 2026-12-25 照搬
# LegacyMCLocalization T1 方案) — NOT embedded in the agent jar ---
$asmCommons = Join-Path $libs 'asm-commons-9.7.jar'
if (-not (Test-Path $asmCommons)) {
    New-Item -ItemType Directory -Force $libs | Out-Null
    Write-Host 'fetching asm-commons-9.7.jar ...'
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/ow2/asm/asm-commons/9.7/asm-commons-9.7.jar' -OutFile $asmCommons -UseBasicParsing
}
$commonsSha = (Get-FileHash $asmCommons -Algorithm SHA1).Hash.ToLower()
if ($commonsSha -ne 'e86dda4696d3c185fcc95d8d311904e7ce38a53f') { throw "asm-commons-9.7.jar SHA1 mismatch: $commonsSha" }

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

# --- 5H-i dead-leaf cleanup (2026-12-20 user ruling): the 0223 container pass and the
# 5g picker shell pass are GONE — all their targets (0110/0111/0122/1231/0124-1/0130/0223)
# are engine-converted (containerRefs/pickerRefs engine:true), so the compiled leaves were
# dead weight and a mis-weave hazard (0122-window VerifyError precedent). Engine + anchors
# are the only live path now; stubs/net subtree + stubs-5g/stubs-0223/src-5g/src-0223/
# tools/Relocate0223.java deleted with them.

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

# --- ASM shading (fat jar, 照搬 LegacyMCLocalization T1 案卷㉝): 发布件零外部 asm 依赖。
# 不走 appendToBootstrapClassLoaderSearch 老路——bootstrap append 劫持全 JVM
# org.objectweb.asm.*，宿主带第二份 ASM 即炸（qcl-android 活证）；具名私有副本零劫持。
# 防回归门：jar 内出现 org/objectweb/asm 或缺 shaded 树＝build fail。 ---
if (Test-Path (Join-Path $classes 'org')) { Remove-Item -Recurse -Force (Join-Path $classes 'org') }
$shaded = Join-Path $classes 'com\creativeredo\agent\shaded'
if (Test-Path $shaded) { Remove-Item -Recurse -Force $shaded }
& (Join-Path $JDK8 'javac.exe') -encoding UTF-8 -cp "$asm;$asmCommons" -d $toolClasses (Join-Path $tools 'AsmRelocate.java')
if ($LASTEXITCODE -ne 0) { throw 'AsmRelocate javac failed' }
& (Join-Path $JDK8 'java.exe') -cp "$asm;$asmCommons;$toolClasses" AsmRelocate $classes $asm
if ($LASTEXITCODE -ne 0) { throw 'AsmRelocate failed' }
$shadedCount = @(Get-ChildItem -Recurse -Filter *.class $shaded -ErrorAction SilentlyContinue).Count
if ($shadedCount -lt 30) { throw "shaded asm tree too small: $shadedCount" }
Write-Host "asm shaded: $shadedCount classes -> com/creativeredo/agent/shaded/asm"

# --- b1.8 creative GUI slice (Phase 3 spec §3.2.1 用户裁定 2026-12-13 资产豁免, AGENTS.md) ---
# allitems.png (0,0)-(176,224) → 256x256 透明片表（背景 176x208 @0,0 ＋滚动条 16x16 @0,208,
# UV 对齐 b1.8 蓝本 /256 惯例）→ classes/gui/cr_creative.png 入 agent jar。
# 切片母本寻径（CI 可复现制式，照 LegacyMCLocalization：官方 jar 不入仓，CDN 下载＋SHA1 断言）：
#   $env:CR_B18_JAR > 仓内 .ci/jars/b1.8.jar（ci.yml 落位）> 本机 .betacraft 弹药。
$b18 = $env:CR_B18_JAR
if (-not $b18 -or -not (Test-Path $b18)) {
    $ciJar = Join-Path (Split-Path -Parent (Split-Path -Parent $root)) '.ci\jars\b1.8.jar'
    if (Test-Path $ciJar) { $b18 = $ciJar }
    else { $b18 = Join-Path ([Environment]::GetFolderPath('ApplicationData')) '.betacraft\versions\b1.8.jar' }
}
$b18Sha = '3139E9C29B2C74F59EA04DE760AC2AF5BC21B410'
if (-not (Test-Path $b18)) { throw 'b1.8.jar missing for creative GUI slice (set CR_B18_JAR or run ci leg download; b18-baseline 在册件)' }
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
