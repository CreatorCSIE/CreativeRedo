#!/usr/bin/env node
/*
 * CreativeRedo 实跑 harness（承 MCWorldAgent launch-poc.cjs 路线 A，Phase 1 泛化）：
 * require @attic/runtime dist → dryRunLaunch 拿 LaunchConfig → 注入 -javaagent → 自行 spawn。
 * Attic 仓库零改动；Classic 系 applet 形态（jar 无 main、无 Main-Class）且官方 .info
 * 不在本地清单时，走 LaunchRequest.launchMethod 一次性合成（如 ClassicMpWithSaving）。
 *
 * 用法：
 *   node integrations/attic/launch-smoke.cjs --version <id> --sha <hex> \
 *       [--launch-method <m>] [--no-agent] [--out <dir>] \
 *       [--timeout <s>] [--dry-run]
 * 例：
 *   ... --version c0.30-c --sha 51bc9515... --launch-method ClassicMpWithSaving
 *   ... --version b1.8 --sha 3139e9c2... --no-agent --out out/b18-baseline
 * 三态准入闸门：SHA1 对表（考古仓 §8 钉值）后才投放进 Attic 数据根。
 */
'use strict';

const path = require('path');
const fs = require('fs');
const crypto = require('crypto');
const { spawn } = require('child_process');

const ATTIC_RUNTIME_DIST =
  'e:/4k/github-projects/Attic-Minecraft-Launcher/packages/runtime/dist/index.js';
const JAVA8 = 'C:\\Program Files\\Java\\jdk1.8.0_202\\bin\\java.exe';

const REPO = path.resolve(__dirname, '..', '..');
const AGENT_JAR = path.join(REPO, 'java', 'agent', 'out', 'creativeredo-agent.jar');
const ASM_JAR = path.join(REPO, 'java', 'agent', 'libs', 'asm-9.7.jar');

const ROOT = path.join(process.env.APPDATA, '.attic');

function sha1(file) {
  return crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex');
}
function die(msg) {
  console.error('[launch-smoke] FATAL: ' + msg);
  process.exit(2);
}

function parseArgs(argv) {
  const out = { timeout: 300, dryRun: false, noAgent: false };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === '--dry-run') out.dryRun = true;
    else if (a === '--no-agent') out.noAgent = true;
    else if (a === '--version') out.version = argv[++i];
    else if (a === '--sha') out.sha = argv[++i].toLowerCase();
    else if (a === '--launch-method') out.launchMethod = argv[++i];
    else if (a === '--out') out.out = argv[++i];
    else if (a === '--timeout') out.timeout = parseInt(argv[++i], 10);
    else die('unknown arg: ' + a);
  }
  if (!out.version || !out.sha) {
    die('need --version <id> --sha <hex> (锚表纪律：SHA1 对表才准入)');
  }
  if (!/^[0-9a-f]{40}$/.test(out.sha)) die('bad sha1: ' + out.sha);
  out.outDir = path.resolve(__dirname, out.out || ('phase1-' + out.version));
  return out;
}

// ---------- 三态准入闸门：SHA1 对表后才投放进 Attic 数据根 ----------
function ensureJarStaged(opts) {
  if (!opts.noAgent) {
    if (!fs.existsSync(AGENT_JAR)) die('agent jar missing, run java/agent/build.ps1 first: ' + AGENT_JAR);
    if (!fs.existsSync(ASM_JAR)) die('asm jar missing: ' + ASM_JAR);
  }
  const betacraftJar = path.join(process.env.APPDATA, '.betacraft', 'versions', opts.version + '.jar');
  const stagedJar = path.join(ROOT, 'versions', opts.version + '.jar');
  if (fs.existsSync(stagedJar)) {
    const h = sha1(stagedJar);
    if (h !== opts.sha) die('staged jar SHA1 mismatch: ' + h + ' != ' + opts.sha);
    console.log('[gate] staged jar OK (SHA1 match, reused): ' + stagedJar);
    return;
  }
  if (!fs.existsSync(betacraftJar)) die('betacraft base jar missing: ' + betacraftJar);
  const srcHash = sha1(betacraftJar);
  if (srcHash !== opts.sha) die('source jar SHA1 mismatch: ' + srcHash + ' != ' + opts.sha);
  fs.mkdirSync(path.dirname(stagedJar), { recursive: true });
  fs.copyFileSync(betacraftJar, stagedJar);
  if (sha1(stagedJar) !== opts.sha) die('copied jar SHA1 mismatch');
  console.log('[gate] staged jar copied + verified: ' + stagedJar);
}

async function main() {
  const opts = parseArgs(process.argv.slice(2));
  ensureJarStaged(opts);
  fs.mkdirSync(opts.outDir, { recursive: true });

  const { AtticRuntime } = require(ATTIC_RUNTIME_DIST);
  const runtime = new AtticRuntime({ version: '0.1.0' });

  const request = {
    versionId: opts.version,
    javaPath: JAVA8,
  };
  if (opts.launchMethod) request.launchMethod = opts.launchMethod;
  if (!opts.noAgent) {
    request.extraJvmArgs = ['-javaagent:' + AGENT_JAR + '=verbose=true'];
  }
  const config = await runtime.dryRunLaunch(request);

  // agent 依赖经 classpath 追加（单系统类加载器；同 MCWorldAgent 纪律）
  const classpath = opts.noAgent
    ? config.classpath
    : [...config.classpath, AGENT_JAR, ASM_JAR];

  if (opts.dryRun) {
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
  const out = fs.createWriteStream(path.join(opts.outDir, 'game-stdout.log'));
  const err = fs.createWriteStream(path.join(opts.outDir, 'game-stderr.log'));
  child.stdout.pipe(out);
  child.stderr.pipe(err);
  child.stdout.on('data', (b) => process.stdout.write(b));
  child.stderr.on('data', (b) => process.stderr.write(b));

  const killer = setTimeout(() => {
    console.log('[smoke] timeout ' + opts.timeout + 's -> kill');
    child.kill();
  }, opts.timeout * 1000);
  child.on('error', (e) => { clearTimeout(killer); die('spawn failed: ' + e.message); });
  child.on('exit', (code, signal) => {
    clearTimeout(killer);
    console.log('[smoke] game exit code=' + code + ' signal=' + signal);
    console.log('[smoke] logs: ' + opts.outDir);
  });
}

main().catch((e) => die(e && e.stack ? e.stack : String(e)));
