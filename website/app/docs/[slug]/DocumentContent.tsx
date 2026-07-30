"use client";

import { ArrowLeft, ArrowRight, BookOpen, GitFork, ListTree } from "lucide-react";
import Link from "next/link";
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
          <div className="markdown-body" dangerouslySetInnerHTML={{ __html: html }} />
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
