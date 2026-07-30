"use client";

import { BookOpen, Braces, GitFork, Menu } from "lucide-react";
import Link from "next/link";

const navigation = [
  { href: "/#capabilities", label: "能力" },
  { href: "/#architecture", label: "架构" },
  { href: "/docs", label: "文档", icon: BookOpen },
  { href: "/api", label: "API", icon: Braces },
];

export function SiteHeader() {
  return (
    <header className="site-header">
      <div className="shell header-inner">
        <Link className="brand" href="/" aria-label="UniLog 首页">
          <span className="brand-mark" aria-hidden="true">
            U
          </span>
          <span className="brand-name">UniLog</span>
        </Link>

        <nav className="desktop-nav" aria-label="主导航">
          {navigation.map(({ href, label }) => (
            <Link href={href} key={href}>
              {label}
            </Link>
          ))}
        </nav>

        <div className="header-actions">
          <a
            className="icon-link"
            href="https://github.com/wybaby168/UniLog"
            target="_blank"
            rel="noreferrer"
            aria-label="在 GitHub 查看 UniLog"
          >
            <GitFork size={18} aria-hidden="true" />
          </a>
          <Link className="button button-small button-primary" href="/docs/04-integration-guide">
            开始接入
          </Link>
          <details className="mobile-menu">
            <summary aria-label="打开导航">
              <Menu size={21} aria-hidden="true" />
            </summary>
            <nav aria-label="移动端导航">
              {navigation.map(({ href, label, icon: Icon }) => (
                <Link href={href} key={href}>
                  {Icon ? <Icon size={17} aria-hidden="true" /> : null}
                  {label}
                </Link>
              ))}
              <a href="https://github.com/wybaby168/UniLog">GitHub</a>
            </nav>
          </details>
        </div>
      </div>
    </header>
  );
}
