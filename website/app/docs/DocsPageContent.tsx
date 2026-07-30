"use client";

import { ArrowRight, BookOpenCheck, Braces, Clock3, GitFork, Sparkles } from "lucide-react";
import Link from "next/link";
import { SiteFooter } from "../components/SiteFooter";
import { SiteHeader } from "../components/SiteHeader";
import { DocsExplorer } from "./DocsExplorer";

type DocumentSummary = {
  slug: string;
  order: number;
  title: string;
  description: string;
  section: string;
};

export default function DocsPageContent({
  summaries,
}: {
  summaries: DocumentSummary[];
}) {
  return (
    <main className="site-frame inner-page">
      <SiteHeader />
      <section className="inner-hero docs-hero">
        <div className="hero-grid" aria-hidden="true" />
        <div className="shell inner-hero-content">
          <span className="section-label">
            <BookOpenCheck size={14} /> UNILOG DOCUMENTATION
          </span>
          <h1>
            从接入到治理，
            <br />
            <span className="gradient-text">每一步都有答案。</span>
          </h1>
          <p>全部项目文档与源码保持同步，覆盖开发、运维、安全、审计和组织级推广。</p>
          <div className="inner-hero-actions">
            <Link className="button button-primary" href="/docs/04-integration-guide">
              阅读接入指南 <ArrowRight size={16} />
            </Link>
            <Link className="button button-ghost" href="/api">
              <Braces size={16} /> API 参考
            </Link>
          </div>
          <div className="docs-hero-stats">
            <span>
              <strong>{summaries.length}</strong>
              完整章节
            </span>
            <span>
              <Clock3 size={15} />
              约 3,000 行技术说明
            </span>
            <span>
              <Sparkles size={15} />
              中文原生内容
            </span>
          </div>
        </div>
      </section>

      <section className="docs-index-section">
        <div className="shell">
          <DocsExplorer documents={summaries} />
        </div>
      </section>

      <section className="docs-contribute">
        <div className="shell docs-contribute-card">
          <div>
            <GitFork size={23} />
            <span>
              <strong>发现文档问题？</strong>
              文档与代码在同一仓库共同演进，欢迎提交改进。
            </span>
          </div>
          <a className="button button-ghost" href="https://github.com/wybaby168/UniLog/tree/main/docs">
            在 GitHub 查看
            <ArrowRight size={15} />
          </a>
        </div>
      </section>
      <SiteFooter />
    </main>
  );
}
