"use client";

import { ArrowRight, Braces, Boxes, Code2, ShieldCheck } from "lucide-react";
import Link from "next/link";
import { SiteFooter } from "../components/SiteFooter";
import { SiteHeader } from "../components/SiteHeader";
import type { ApiEntry } from "@/lib/content";
import { ApiExplorer } from "./ApiExplorer";

export default function ApiPageContent({ entries }: { entries: ApiEntry[] }) {
  const packageCount = new Set(entries.map((entry) => entry.packageName)).size;
  const moduleCount = new Set(entries.map((entry) => entry.moduleName)).size;
  return (
    <main className="site-frame inner-page">
      <SiteHeader />
      <section className="inner-hero api-hero">
        <div className="hero-grid" aria-hidden="true" />
        <div className="shell inner-hero-content">
          <span className="section-label">
            <Braces size={14} /> JAVA API REFERENCE
          </span>
          <h1>
            所有公开 API，
            <br />
            <span className="gradient-text">一处查清。</span>
          </h1>
          <p>从业务日志到审计追溯，从请求上下文到后端扩展，签名直接由最新源码生成。</p>
          <div className="inner-hero-actions">
            <a className="button button-primary" href="#api-reference">
              浏览 API <ArrowRight size={16} />
            </a>
            <Link className="button button-ghost" href="/docs/04-integration-guide">
              <Code2 size={16} /> 接入示例
            </Link>
          </div>
          <div className="api-hero-stats">
            <span>
              <strong>{entries.length}</strong>
              公开类型
            </span>
            <span>
              <strong>{packageCount}</strong>
              Java 包
            </span>
            <span>
              <strong>{moduleCount}</strong>
              核心模块
            </span>
          </div>
        </div>
        <div className="api-hero-decoration" aria-hidden="true">
          <div>
            <Boxes size={22} />
            <span>dev.flyfish.unilog</span>
          </div>
          <div>
            <ShieldCheck size={19} />
            <span>typed · validated · safe</span>
          </div>
        </div>
      </section>

      <section className="api-section" id="api-reference">
        <div className="shell">
          <ApiExplorer entries={entries} />
        </div>
      </section>
      <SiteFooter />
    </main>
  );
}
