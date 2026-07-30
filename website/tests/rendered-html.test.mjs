import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const templateRoot = new URL("../", import.meta.url);

async function render(pathname = "/") {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("test", `${process.pid}-${Date.now()}-${pathname}`);
  const { default: worker } = await import(workerUrl.href);

  return worker.fetch(
    new Request(`http://localhost${pathname}`, {
      headers: { accept: "text/html" },
    }),
    {
      ASSETS: {
        fetch: async () => new Response("Not found", { status: 404 }),
      },
    },
    {
      waitUntil() {},
      passThroughOnException() {},
    },
  );
}

test("server-renders the finished UniLog homepage", async () => {
  const response = await render("/");
  assert.equal(response.status, 200);
  assert.match(response.headers.get("content-type") ?? "", /^text\/html\b/i);

  const html = await response.text();
  assert.match(
    html,
    /<title>UniLog — Spring Boot 企业统一日志框架 · UniLog<\/title>/i,
  );
  assert.match(html, /让每一条日志/);
  assert.match(html, /5 分钟开始接入/);
  assert.match(html, /一次接入，统一应用、访问与审计日志/);
  assert.match(html, /href="\/docs"/);
  assert.match(html, /href="\/api"/);
  assert.doesNotMatch(html, /codex-preview|Your site is taking shape|react-loading-skeleton/i);
});

test("publishes the complete documentation and API entrypoints", async () => {
  const [docsResponse, apiResponse, guideResponse, readmeResponse, docsData, apiData] =
    await Promise.all([
      render("/docs"),
      render("/api"),
      render("/docs/04-integration-guide"),
      render("/docs/overview"),
      readFile(new URL("../content/docs.generated.json", import.meta.url), "utf8"),
      readFile(new URL("../content/api.generated.json", import.meta.url), "utf8"),
    ]);

  assert.equal(docsResponse.status, 200);
  assert.equal(apiResponse.status, 200);
  assert.equal(guideResponse.status, 200);
  assert.equal(readmeResponse.status, 200);

  const [docsHtml, apiHtml, guideHtml, readmeHtml] = await Promise.all([
    docsResponse.text(),
    apiResponse.text(),
    guideResponse.text(),
    readmeResponse.text(),
  ]);
  const documents = JSON.parse(docsData);
  const apiEntries = JSON.parse(apiData);

  assert.equal(documents.length, 21);
  assert.ok(apiEntries.length >= 50);
  assert.match(docsHtml, /每一步都有答案/);
  assert.match(docsHtml, /21<!-- --> 篇完整文档|21 篇完整文档/);
  assert.match(docsHtml, /Maven Central 发布指南/);
  assert.match(apiHtml, /所有公开 API/);
  assert.match(apiHtml, /AuditEvent/);
  assert.match(guideHtml, /五分钟接入|接入指南/);
  assert.match(guideHtml, /查看或编辑原文/);
  assert.match(guideHtml, /class="code-block"/);
  assert.match(guideHtml, /class="hljs-/);
  assert.match(readmeHtml, /class="mermaid-block"/);
  assert.match(readmeHtml, /data-mermaid-state="pending"/);
});

test("keeps generated content wired to repository sources", async () => {
  const [packageJson, layout, page, docsData, apiData] = await Promise.all([
    readFile(new URL("../package.json", import.meta.url), "utf8"),
    readFile(new URL("../app/layout.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../content/docs.generated.json", import.meta.url), "utf8"),
    readFile(new URL("../content/api.generated.json", import.meta.url), "utf8"),
  ]);
  const documents = JSON.parse(docsData);
  const apiEntries = JSON.parse(apiData);

  assert.match(packageJson, /"sync:content": "node scripts\/sync-content\.mjs"/);
  assert.match(packageJson, /"deploy:cloudflare": "node scripts\/deploy-cloudflare\.mjs"/);
  assert.doesNotMatch(packageJson, /react-loading-skeleton/);
  assert.match(layout, /https:\/\/uni-log\.flyfish\.group/);
  assert.match(layout, /PointerGlow/);
  assert.match(layout, /favicon\.svg/);
  assert.doesNotMatch(layout, /Starter Project|codex-preview/);
  assert.match(page, /HomePage/);
  assert.ok(documents.every((entry) => entry.sourceUrl.includes("github.com/wybaby168/UniLog")));
  assert.ok(apiEntries.every((entry) => entry.sourcePath.endsWith(".java")));
  await assert.rejects(readFile(new URL("../app/_sites-preview/SkeletonPreview.tsx", import.meta.url)));
  assert.ok(templateRoot);
});
