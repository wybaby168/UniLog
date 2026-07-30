"use client";

import { Heart, ShieldCheck } from "lucide-react";
import Link from "next/link";

export function SiteFooter() {
  return (
    <footer className="site-footer">
      <div className="shell footer-grid">
        <div>
          <Link className="brand footer-brand" href="/">
            <span className="brand-mark" aria-hidden="true">
              U
            </span>
            <span className="brand-name">UniLog</span>
          </Link>
          <p>一次接入，统一应用日志、访问日志与审计日志。</p>
        </div>
        <div className="footer-links">
          <div>
            <strong>探索</strong>
            <Link href="/docs">文档中心</Link>
            <Link href="/api">API 参考</Link>
            <Link href="/#architecture">架构</Link>
          </div>
          <div>
            <strong>开源</strong>
            <a href="https://github.com/wybaby168/UniLog">GitHub</a>
            <a href="https://github.com/wybaby168/UniLog/issues">Issues</a>
            <a href="https://github.com/wybaby168/UniLog/blob/main/CONTRIBUTING.md">
              贡献指南
            </a>
          </div>
        </div>
      </div>
      <div className="shell footer-bottom">
        <span>© 2026 Flyfish Open Source Studio · Apache License 2.0</span>
        <span className="footer-trust">
          <ShieldCheck size={15} aria-hidden="true" />
          Built for traceability
          <Heart size={14} aria-label="用心打造" />
        </span>
      </div>
    </footer>
  );
}
