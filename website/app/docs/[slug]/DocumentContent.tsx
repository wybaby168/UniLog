"use client";

import { ArrowLeft, ArrowRight, BookOpen, GitFork, ListTree } from "lucide-react";
import Link from "next/link";
import { useEffect, useRef } from "react";
import { SiteFooter } from "../../components/SiteFooter";
import { SiteHeader } from "../../components/SiteHeader";

type DocumentLink = { slug: string; title: string };
type TocLink = { depth: number; title: string; id: string };

type DocumentContentProps = {
  document: {
    slug: string;
    title: string;
    section: string;
    sourceUrl: string;
  };
  html: string;
  groups: { section: string; documents: DocumentLink[] }[];
  toc: TocLink[];
  previous?: DocumentLink;
  next?: DocumentLink;
};

function cleanTitle(title: string) {
  return title.replace(/^UniLog[：:]\s*/, "");
}

function MarkdownDocument({ html }: { html: string }) {
  const rootRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const root = rootRef.current;
    if (!root) return;

    async function renderDiagrams() {
      const { default: mermaid } = await import("mermaid");
      mermaid.initialize({
        startOnLoad: false,
        securityLevel: "strict",
        suppressErrorRendering: true,
        theme: "base",
        themeVariables: {
          background: "#0e0e16",
          primaryColor: "#191629",
          primaryTextColor: "#eeedf3",
          primaryBorderColor: "#9c7cff",
          lineColor: "#7bdcff",
          secondaryColor: "#111c28",
          secondaryTextColor: "#d9f8ff",
          secondaryBorderColor: "#4fc9dd",
          tertiaryColor: "#10101a",
          tertiaryTextColor: "#c9c6d4",
          tertiaryBorderColor: "#353345",
          edgeLabelBackground: "#0e0e16",
          fontFamily: 'Inter, "PingFang SC", system-ui, sans-serif',
        },
        flowchart: {
          curve: "basis",
          htmlLabels: true,
          padding: 18,
        },
      });

      const diagrams = root.querySelectorAll<HTMLElement>(
        '.mermaid-block[data-mermaid-state="pending"]',
      );

      await Promise.all(
        [...diagrams].map(async (diagram, index) => {
          const source = diagram.querySelector("code")?.textContent?.trim();
          const canvas = diagram.querySelector<HTMLElement>(".mermaid-canvas");
          const status = diagram.querySelector<HTMLElement>(".mermaid-status");
          if (!source || !canvas) return;

          diagram.dataset.mermaidState = "rendering";

          try {
            const id = `unilog-mermaid-${Date.now()}-${index}`;
            const { svg, bindFunctions } = await mermaid.render(id, source);
            if (!diagram.isConnected) return;
            canvas.innerHTML = svg;
            bindFunctions?.(canvas);
            diagram.dataset.mermaidState = "rendered";
            if (status) status.textContent = "交互图表";
          } catch (error) {
            diagram.dataset.mermaidState = "error";
            if (status) status.textContent = "渲染失败 · 已显示源码";
            console.error("Unable to render Mermaid diagram", error);
          }
        }),
      );
    }

    function copyCode(event: MouseEvent) {
      const target = event.target as HTMLElement;
      const button = target.closest<HTMLButtonElement>("[data-copy-code]");
      if (!button) return;

      const code = button
        .closest<HTMLElement>(".code-block")
        ?.querySelector("code")
        ?.textContent;
      if (!code) return;

      void navigator.clipboard.writeText(code).then(() => {
        button.textContent = "已复制";
        button.dataset.copied = "true";
        window.setTimeout(() => {
          button.textContent = "复制";
          delete button.dataset.copied;
        }, 1600);
      });
    }

    root.addEventListener("click", copyCode);
    void renderDiagrams();

    return () => root.removeEventListener("click", copyCode);
  }, [html]);

  return (
    <div
      className="markdown-body"
      dangerouslySetInnerHTML={{ __html: html }}
      ref={rootRef}
    />
  );
}

export function DocumentContent({
  document,
  html,
  groups,
  toc,
  previous,
  next,
}: DocumentContentProps) {
  return (
    <main className="site-frame inner-page">
      <SiteHeader />
      <div className="document-shell shell">
        <aside className="docs-sidebar">
          <Link className="sidebar-back" href="/docs">
            <ArrowLeft size={15} /> 文档中心
          </Link>
          <nav aria-label="文档章节">
            {groups.map((group) => (
              <div className="sidebar-group" key={group.section}>
                <span>{group.section}</span>
                {group.documents.map((entry) => (
                  <Link
                    className={entry.slug === document.slug ? "active" : undefined}
                    href={`/docs/${entry.slug}`}
                    key={entry.slug}
                  >
                    {cleanTitle(entry.title)}
                  </Link>
                ))}
              </div>
            ))}
          </nav>
        </aside>

        <article className="document-main">
          <div className="document-breadcrumb">
            <Link href="/docs">文档</Link>
            <span>/</span>
            <span>{document.section}</span>
          </div>
          <MarkdownDocument html={html} />
          <div className="document-source">
            <GitFork size={16} />
            <span>这篇文档来自源码仓库</span>
            <a href={document.sourceUrl}>查看或编辑原文</a>
          </div>
          <nav className="document-pagination" aria-label="上一篇和下一篇">
            {previous ? (
              <Link href={`/docs/${previous.slug}`}>
                <ArrowLeft size={17} />
                <span>
                  <small>上一篇</small>
                  <strong>{cleanTitle(previous.title)}</strong>
                </span>
              </Link>
            ) : (
              <i />
            )}
            {next ? (
              <Link href={`/docs/${next.slug}`}>
                <span>
                  <small>下一篇</small>
                  <strong>{cleanTitle(next.title)}</strong>
                </span>
                <ArrowRight size={17} />
              </Link>
            ) : null}
          </nav>
        </article>

        <aside className="toc-sidebar">
          <span>
            <ListTree size={15} /> 本页内容
          </span>
          {toc.length ? (
            <nav aria-label="页内目录">
              {toc.map((item) => (
                <a
                  className={item.depth === 3 ? "toc-child" : undefined}
                  href={`#${item.id}`}
                  key={item.id}
                >
                  {item.title}
                </a>
              ))}
            </nav>
          ) : (
            <p>
              <BookOpen size={15} /> 概览
            </p>
          )}
        </aside>
      </div>
      <SiteFooter />
    </main>
  );
}
