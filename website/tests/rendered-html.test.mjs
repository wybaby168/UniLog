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
  const routeResponses = await Promise.all([
    render("/docs"),
    render("/api"),
    render("/docs/04-integration-guide"),
    render("/docs/04a-spring-boot-2-logback"),
    render("/docs/04b-spring-boot-2-log4j2"),
    render("/docs/04c-spring-boot-3-logback"),
    render("/docs/04d-spring-boot-3-log4j2"),
    render("/docs/04e-spring-boot-4-logback"),
    render("/docs/04f-spring-boot-4-log4j2"),
    render("/docs/04g-business-catalog-and-lombok"),
    render("/docs/overview"),
  ]);
  const [docsData, apiData] = await Promise.all([
    readFile(new URL("../content/docs.generated.json", import.meta.url), "utf8"),
    readFile(new URL("../content/api.generated.json", import.meta.url), "utf8"),
  ]);
  const [
    docsResponse,
    apiResponse,
    guideResponse,
    ...integrationResponses
  ] = routeResponses;

  assert.ok(routeResponses.every((response) => response.status === 200));

  const [docsHtml, apiHtml, guideHtml, ...integrationHtml] = await Promise.all([
    docsResponse.text(),
    apiResponse.text(),
    guideResponse.text(),
    ...integrationResponses.map((response) => response.text()),
  ]);
  const businessGuideHtml = integrationHtml.at(-2);
  const readmeHtml = integrationHtml.at(-1);
  const documents = JSON.parse(docsData);
  const apiEntries = JSON.parse(apiData);

  assert.ok(documents.length >= 28);
  assert.ok(apiEntries.length >= 50);
  assert.match(docsHtml, /每一步都有答案/);
  assert.match(
    docsHtml,
    new RegExp(`${documents.length}(?:<!-- -->)? 篇完整文档`),
  );
  assert.match(docsHtml, /Maven Central 发布指南/);
  assert.match(apiHtml, /所有公开 API/);
  assert.match(apiHtml, /AuditEvent/);
  assert.match(apiHtml, /StandardAuditAction/);
  assert.match(apiHtml, /LogEventName/);
  assert.match(guideHtml, /快速接入导航/);
  assert.match(guideHtml, /查看或编辑原文/);
  assert.match(guideHtml, /class="code-block"/);
  assert.match(guideHtml, /class="hljs language-bash"/);
  assert.match(businessGuideHtml, /业务日志目录、Lombok 与审计接入/);
  assert.match(businessGuideHtml, /OrderLogCatalog/);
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
