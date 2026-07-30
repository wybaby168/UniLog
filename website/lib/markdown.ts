import hljs from "highlight.js/lib/core";
import bash from "highlight.js/lib/languages/bash";
import groovy from "highlight.js/lib/languages/groovy";
import java from "highlight.js/lib/languages/java";
import plaintext from "highlight.js/lib/languages/plaintext";
import xml from "highlight.js/lib/languages/xml";
import yaml from "highlight.js/lib/languages/yaml";
import { marked, Renderer } from "marked";
import { documents, documentToc } from "@/lib/content";

hljs.registerLanguage("bash", bash);
hljs.registerLanguage("groovy", groovy);
hljs.registerLanguage("java", java);
hljs.registerLanguage("text", plaintext);
hljs.registerLanguage("xml", xml);
hljs.registerLanguage("yaml", yaml);

const supportedLanguages = new Set(["bash", "groovy", "java", "text", "xml", "yaml"]);

function rewriteRepositoryLinks(markdown: string) {
  const slugByPath = new Map(
    documents.map((document) => [document.sourcePath.toLowerCase(), document.slug]),
  );

  return markdown.replace(/\]\(([^)#]+\.md)(#[^)]+)?\)/gi, (full, link, hash = "") => {
    const normalized = String(link)
      .replace(/^\.\//, "")
      .replace(/^\.\.\//, "")
      .toLowerCase();
    const direct = slugByPath.get(normalized);
    const fromDocs = slugByPath.get(`docs/${normalized}`);
    const slug = direct ?? fromDocs;
    return slug ? `](/docs/${slug}${hash})` : full;
  });
}

function escapeHtml(value: string) {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function renderCodeBlock(code: string, languageHint?: string) {
  const language = languageHint?.trim().split(/\s+/)[0].toLowerCase() || "text";

  if (language === "mermaid") {
    return [
      '<figure class="mermaid-block" data-mermaid-state="pending">',
      '<figcaption class="mermaid-toolbar">',
      "<span>Mermaid</span>",
      '<span class="mermaid-status" aria-live="polite">正在渲染…</span>',
      "</figcaption>",
      '<div class="mermaid-canvas" role="img" aria-label="UniLog 架构图"></div>',
      '<pre class="mermaid-source"><code class="language-mermaid">',
      escapeHtml(code),
      "</code></pre>",
      "</figure>",
    ].join("");
  }

  const normalizedLanguage = supportedLanguages.has(language) ? language : "text";
  const highlighted =
    normalizedLanguage === "text"
      ? escapeHtml(code)
      : hljs.highlight(code, { language: normalizedLanguage }).value;

  return [
    `<div class="code-block" data-language="${normalizedLanguage}">`,
    '<div class="code-block-toolbar">',
    `<span>${normalizedLanguage}</span>`,
    '<button type="button" data-copy-code aria-label="复制代码">复制</button>',
    "</div>",
    `<pre><code class="hljs language-${normalizedLanguage}">${highlighted}</code></pre>`,
    "</div>",
  ].join("");
}

export function renderDocument(markdown: string) {
  const toc = documentToc(markdown);
  let headingIndex = 0;
  const renderer = new Renderer();
  renderer.code = ({ text, lang }) => renderCodeBlock(text, lang);
  const rendered = marked.parse(rewriteRepositoryLinks(markdown), {
    gfm: true,
    breaks: false,
    renderer,
  }) as string;

  return rendered.replace(/<h([23])>([\s\S]*?)<\/h\1>/g, (full, depth, title) => {
    const item = toc[headingIndex++];
    return item
      ? `<h${depth} id="${item.id}"><a class="heading-anchor" href="#${item.id}" aria-label="链接到本节">#</a>${title}</h${depth}>`
      : full;
  });
}
