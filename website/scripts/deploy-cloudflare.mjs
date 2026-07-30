import { execFileSync, spawn } from "node:child_process";
import path from "node:path";
import { fileURLToPath } from "node:url";

const siteRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repositoryRoot = path.resolve(siteRoot, "..");
const commitSha = execFileSync("git", ["rev-parse", "HEAD"], {
  cwd: repositoryRoot,
  encoding: "utf8",
}).trim();
const wrangler = path.join(siteRoot, "node_modules", ".bin", "wrangler");
const successMarker = "Current Version ID:";
let outputTail = "";
let deploymentSucceeded = false;
let stopTimer;

const child = spawn(
  wrangler,
  [
    "deploy",
    "--config",
    path.join(siteRoot, "dist/server/wrangler.json"),
    "--name",
    "unilog",
    "--domain",
    "uni-log.flyfish.group",
    "--message",
    `UniLog website ${commitSha}`,
    "--tag",
    commitSha.slice(0, 8),
  ],
  {
    cwd: siteRoot,
    env: {
      ...process.env,
      WRANGLER_LOG_PATH: path.join(siteRoot, ".wrangler", "wrangler.log"),
      WRANGLER_SEND_METRICS: "false",
    },
    stdio: ["inherit", "pipe", "pipe"],
  },
);

function forwardOutput(chunk, destination) {
  const text = chunk.toString();
  destination.write(text);
  outputTail = `${outputTail}${text}`.slice(-512);

  if (!deploymentSucceeded && outputTail.includes(successMarker)) {
    deploymentSucceeded = true;
    // Wrangler 4.92 can retain an OAuth telemetry handle after deployment.
    // Once Cloudflare returns the immutable version ID, terminate that idle
    // process so CI and local releases finish deterministically.
    stopTimer = setTimeout(() => child.kill("SIGTERM"), 750);
    stopTimer.unref();
  }
}

child.stdout.on("data", (chunk) => forwardOutput(chunk, process.stdout));
child.stderr.on("data", (chunk) => forwardOutput(chunk, process.stderr));

const safetyTimer = setTimeout(
  () => child.kill("SIGTERM"),
  10 * 60 * 1000,
);
safetyTimer.unref();

const { code, signal } = await new Promise((resolve, reject) => {
  child.once("error", reject);
  child.once("exit", (exitCode, exitSignal) => {
    resolve({ code: exitCode, signal: exitSignal });
  });
});

clearTimeout(safetyTimer);
clearTimeout(stopTimer);

if (deploymentSucceeded) {
  console.log(`Cloudflare release recorded for Git commit ${commitSha}.`);
} else {
  console.error(
    `Cloudflare deployment did not return a version ID (exit ${code ?? signal ?? "unknown"}).`,
  );
  process.exitCode = code || 1;
}
