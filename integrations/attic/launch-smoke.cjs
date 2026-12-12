#!/usr/bin/env node
/*
 * CreativeRedo Phase 0 冒烟 harness（承 MCWorldAgent launch-poc.cjs 路线 A）：
 * require @attic/runtime dist → dryRunLaunch 拿 LaunchConfig → 注入 -javaagent → 自行 spawn。
 * Attic 仓库零改动；c0.30-c 为 applet 形态（jar 无 main、无 Main-Class），
 * 官方 .info 不在本地清单 → 走 LaunchRequest.launchMethod 一次性合成（ClassicMpWithSaving）。
 *
 * 用法：
 *   node integrations/attic/launch-smoke.cjs --dry-run          # 只核对 LaunchConfig
 *   node integrations/attic/launch-smoke.cjs [--timeout <s>]    # 实跑，日志落 out/<run>/
 */
'use strict';

const path = require('path');
const fs = require('fs');
const crypto = require('crypto');
const { spawn } = require('child_process');

const ATTIC_RUNTIME_DIST =
  'e:/4k/github-projects/Attic-Minecraft-Launcher/packages/runtime/dist/index.js';
const VERSION_ID = 'c0.30-c';
const LAUNCH_METHOD = 'ClassicMpWithSaving'; // 案卷/母本 .info 同款（c0.30-c-1900.info）
const JAR_SHA1 = '51bc951530207b538596941a6f353f87dfc24233'; // 考古仓索引=原始件
const JAVA8 = 'C:\\Program Files\\Java\\jdk1.8.0_202\\bin\\java.exe';

const REPO = path.resolve(__dirname, '..', '..');
const AGENT_JAR = path.join(REPO, 'java', 'agent', 'out', 'creativeredo-agent.jar');
const ASM_JAR = path.join(REPO, 'java', 'agent', 'libs', 'asm-9.7.jar');
const OUT_DIR = path.join(__dirname, 'out', 'phase0-smoke');

const ROOT = path.join(process.env.APPDATA, '.attic');
const BETACRAFT_JAR = path.join(process.env.APPDATA, '.betacraft', 'versions', VERSION_ID + '.jar');
const STAGED_JAR = path.join(ROOT, 'versions', VERSION_ID + '.jar');

function sha1(file) {
  return crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}
function die(msg) {
  console.error('[launch-smoke] FATAL: ' + msg);
  process.exit(2);
}

// ---------- 三态准入闸门：SHA1 对表后才投放进 Attic 数据根 ----------
function ensureJarStaged() {
  if (!fs.existsSync(AGENT_JAR)) die('agent jar missing, run java/agent/build.ps1 first: ' + AGENT_JAR);
  if (!fs.existsSync(ASM_JAR)) die('asm jar missing: ' + ASM_JAR);
  if (fs.existsSync(STAGED_JAR)) {
    const h = sha1(STAGED_JAR);
    if (h !== JAR_SHA1) die('staged jar SHA1 mismatch: ' + h + ' != ' + JAR_SHA1);
    console.log('[gate] staged jar OK (SHA1 match, reused): ' + STAGED_JAR);
    return;
  }
  if (!fs.existsSync(BETACRAFT_JAR)) die('betacraft base jar missing: ' + BETACRAFT_JAR);
  const srcHash = sha1(BETACRAFT_JAR);
  if (srcHash !== JAR_SHA1) die('source jar SHA1 mismatch: ' + srcHash + ' != ' + JAR_SHA1);
  fs.mkdirSync(path.dirname(STAGED_JAR), { recursive: true });
  fs.copyFileSync(BETACRAFT_JAR, STAGED_JAR);
  if (sha1(STAGED_JAR) !== JAR_SHA1) die('copied jar SHA1 mismatch');
  console.log('[gate] staged jar copied + verified: ' + STAGED_JAR);
}

async function main() {
  const argv = process.argv.slice(2);
  const dryRun = argv.includes('--dry-run');
  const tIdx = argv.indexOf('--timeout');
  const timeoutS = tIdx >= 0 ? parseInt(argv[tIdx + 1], 10) : 300;

  ensureJarStaged();
  fs.mkdirSync(OUT_DIR, { recursive: true });

  const { AtticRuntime } = require(ATTIC_RUNTIME_DIST);
  const runtime = new AtticRuntime({ version: '0.1.0' });

  const agentArg = '-javaagent:' + AGENT_JAR + '=verbose=true';
  const config = await runtime.dryRunLaunch({
    versionId: VERSION_ID,
    launchMethod: LAUNCH_METHOD,
    javaPath: JAVA8,
    extraJvmArgs: [agentArg],
  });

  // agent 依赖经 classpath 追加（单系统类加载器；同 MCWorldAgent 纪律）
  const classpath = [...config.classpath, AGENT_JAR, ASM_JAR];

  if (dryRun) {
    console.log(JSON.stringify({ ...config, classpath }, null, 2));
    return;
  }

  const cmd = [...config.jvmArgs, '-cp', classpath.join(path.delimiter),
    config.mainClass, ...config.gameArgs];
  console.log('[smoke] spawn: ' + config.javaPath);
  console.log('[smoke] args : ' + JSON.stringify(cmd));
  console.log('[smoke] cwd  : ' + config.gameDir);

  const child = spawn(config.javaPath, cmd, { cwd: config.gameDir, stdio: ['ignore', 'pipe', 'pipe'] });
  console.log('[smoke] pid  : ' + child.pid);
  const out = fs.createWriteStream(path.join(OUT_DIR, 'game-stdout.log'));
  const err = fs.createWriteStream(path.join(OUT_DIR, 'game-stderr.log'));
  child.stdout.pipe(out);
  child.stderr.pipe(err);
  child.stdout.on('data', (b) => process.stdout.write(b));
  child.stderr.on('data', (b) => process.stderr.write(b));

  const killer = setTimeout(() => {
    console.log('[smoke] timeout ' + timeoutS + 's -> kill');
    child.kill();
  }, timeoutS * 1000);
  child.on('error', (e) => { clearTimeout(killer); die('spawn failed: ' + e.message); });
  child.on('exit', (code, signal) => {
    clearTimeout(killer);
    console.log('[smoke] game exit code=' + code + ' signal=' + signal);
    console.log('[smoke] logs: ' + OUT_DIR);
  });
}

main().catch((e) => die(e && e.stack ? e.stack : String(e)));
