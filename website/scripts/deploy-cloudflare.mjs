import { execFileSync, spawnSync } from "node:child_process";
import path from "node:path";
import { fileURLToPath } from "node:url";

const siteRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repositoryRoot = path.resolve(siteRoot, "..");
const commitSha = execFileSync("git", ["rev-parse", "HEAD"], {
  cwd: repositoryRoot,
  encoding: "utf8",
}).trim();
const wrangler = path.join(siteRoot, "node_modules", ".bin", "wrangler");

const result = spawnSync(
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
    stdio: "inherit",
  },
);

if (result.error) throw result.error;
if (result.status !== 0) {
  process.exitCode = result.status ?? 1;
}
