import { mkdir, readFile, readdir, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const siteRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repositoryRoot = path.resolve(siteRoot, "..");
const outputRoot = path.join(siteRoot, "content");

const sectionNames = {
  "00": "快速开始",
  "01": "快速开始",
  "02": "日志规范",
  "03": "日志规范",
  "04": "接入与配置",
  "05": "运维与安全",
  "06": "运维与安全",
  "07": "运维与安全",
  "08": "迁移与排障",
  "09": "迁移与排障",
  "10": "治理与参考",
  "11": "治理与参考",
  "12": "治理与参考",
  "13": "治理与参考",
  "14": "迁移与排障",
  "15": "治理与参考",
  "16": "运维与安全",
  "17": "审计与追溯",
  "18": "发布与版本",
};

function plainJavadoc(value = "") {
  return value
    .split("\n")
    .map((line) => line.replace(/^\s*\*\s?/, "").trim())
    .filter((line) => line && !line.startsWith("@"))
    .join(" ")
    .replace(/\{@code\s+([^}]+)\}/g, "`$1`")
    .replace(/\{@link\s+([^}\s]+)(?:\s+([^}]+))?\}/g, "$2")
    .replace(/<[^>]+>/g, "")
    .replace(/\s+/g, " ")
    .trim();
}

function extractTitle(markdown, fallback) {
  return markdown.match(/^#\s+(.+)$/m)?.[1]?.replace(/`/g, "").trim() ?? fallback;
}

function extractDescription(markdown) {
  const withoutCode = markdown.replace(/```[\s\S]*?```/g, "");
  const paragraph = withoutCode
    .split(/\n\s*\n/)
    .map((block) => block.replace(/^>\s?/gm, "").trim())
    .find((block) => block && !block.startsWith("#") && !block.startsWith("|"));
  return (paragraph ?? "UniLog 项目文档")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/[*_`]/g, "")
    .replace(/\s+/g, " ")
    .slice(0, 180);
}

function documentSlug(filename) {
  return filename === "README.md"
    ? "overview"
    : filename.toLowerCase().replace(/\.md$/, "");
}

async function buildDocuments() {
  const docsDirectory = path.join(repositoryRoot, "docs");
  const filenames = (await readdir(docsDirectory))
    .filter((name) => name.endsWith(".md"))
    .sort((left, right) => left.localeCompare(right, "en"));

  const sources = [
    { filename: "README.md", sourcePath: "README.md", section: "项目概览" },
    ...filenames.map((filename) => ({
      filename,
      sourcePath: `docs/${filename}`,
      section: sectionNames[filename.slice(0, 2)] ?? "项目文档",
    })),
  ];

  return Promise.all(
    sources.map(async ({ filename, sourcePath, section }, index) => {
      const markdown = await readFile(path.join(repositoryRoot, sourcePath), "utf8");
      return {
        slug: documentSlug(filename),
        order: index,
        title: extractTitle(markdown, filename.replace(/\.md$/, "")),
        description: extractDescription(markdown),
        section,
        sourcePath,
        sourceUrl: `https://github.com/wybaby168/UniLog/blob/main/${sourcePath}`,
        markdown,
      };
    }),
  );
}

async function walk(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  const nested = await Promise.all(
    entries.map(async (entry) => {
      const target = path.join(directory, entry.name);
      return entry.isDirectory() ? walk(target) : [target];
    }),
  );
  return nested.flat();
}

function findTypeDescription(source, declarationIndex) {
  const prefix = source.slice(0, declarationIndex);
  const matches = [...prefix.matchAll(/\/\*\*([\s\S]*?)\*\//g)];
  return plainJavadoc(matches.at(-1)?.[1]);
}

function exportedSignatures(source) {
  const scrubbed = source
    .replace(/\/\*[\s\S]*?\*\//g, "")
    .replace(/\/\/.*$/gm, "");
  const signatures = [];
  let buffer = "";

  for (const rawLine of scrubbed.split("\n")) {
    const line = rawLine.trim();
    if (!buffer && !line.startsWith("public ")) continue;
    buffer = `${buffer} ${line}`.trim();
    if (!/[{;]\s*$/.test(line)) continue;

    const signature = buffer
      .replace(/\s+/g, " ")
      .replace(/\s*[{;]\s*$/, "")
      .trim();
    buffer = "";

    if (
      signature &&
      !signature.includes(" class ") &&
      !signature.includes(" interface ") &&
      !signature.includes(" enum ") &&
      !signature.includes(" record ")
    ) {
      signatures.push(signature);
    }
  }

  return [...new Set(signatures)];
}

async function buildApiReference() {
  const allFiles = await walk(repositoryRoot);
  const javaFiles = allFiles
    .filter((filename) => filename.includes(`${path.sep}src${path.sep}main${path.sep}java${path.sep}`))
    .filter((filename) => !filename.includes(`${path.sep}examples${path.sep}`))
    .filter((filename) => !filename.endsWith(`${path.sep}package-info.java`))
    .sort((left, right) => left.localeCompare(right, "en"));

  const entries = [];
  for (const filename of javaFiles) {
    const source = await readFile(filename, "utf8");
    const declaration = /public\s+(?:(?:final|abstract|sealed|non-sealed)\s+)*(class|interface|enum|record)\s+([A-Za-z0-9_]+)/.exec(source);
    const packageName = /package\s+([A-Za-z0-9_.]+)\s*;/.exec(source)?.[1];
    if (!declaration || !packageName) continue;

    const sourcePath = path.relative(repositoryRoot, filename).split(path.sep).join("/");
    const moduleName = sourcePath.split("/")[0];
    entries.push({
      name: declaration[2],
      kind: declaration[1],
      packageName,
      moduleName,
      description:
        findTypeDescription(source, declaration.index) ||
        `${packageName}.${declaration[2]} 的公开扩展接口。`,
      signatures: exportedSignatures(source),
      sourcePath,
      sourceUrl: `https://github.com/wybaby168/UniLog/blob/main/${sourcePath}`,
    });
  }
  return entries;
}

await mkdir(outputRoot, { recursive: true });
const [documents, api] = await Promise.all([buildDocuments(), buildApiReference()]);
await Promise.all([
  writeFile(path.join(outputRoot, "docs.generated.json"), `${JSON.stringify(documents, null, 2)}\n`),
  writeFile(path.join(outputRoot, "api.generated.json"), `${JSON.stringify(api, null, 2)}\n`),
]);

console.log(`Synced ${documents.length} documents and ${api.length} public API types.`);
