"use client";

import {
  ArrowRight,
  BadgeCheck,
  Boxes,
  Braces,
  Check,
  ChevronRight,
  CircleDot,
  Cloud,
  Code2,
  DatabaseZap,
  Fingerprint,
  Gauge,
  GitBranch,
  Layers3,
  LockKeyhole,
  Network,
  ScrollText,
  Search,
  ShieldCheck,
  Sparkles,
  TerminalSquare,
  Waypoints,
} from "lucide-react";
import Link from "next/link";
import { CopyButton } from "./components/CopyButton";
import { DocIcon } from "./components/DocIcon";
import { ScrollReveal } from "./components/ScrollReveal";
import { SiteFooter } from "./components/SiteFooter";
import { SiteHeader } from "./components/SiteHeader";
import { documents } from "@/lib/content";

const mavenSnippet = `<dependency>
  <groupId>dev.flyfish</groupId>
  <artifactId>unilog-spring-boot3-starter-logback</artifactId>
  <version>2.2.0</version>
</dependency>`;

const capabilities = [
  {
    icon: Braces,
    eyebrow: "STRUCTURED",
    title: "结构化，从第一行开始",
    description:
      "生产环境原生输出单行 ECS JSON。事件名、错误码、业务字段统一治理，Elastic 与 OpenSearch 开箱即用。",
    color: "violet",
  },
  {
    icon: Waypoints,
    eyebrow: "CORRELATED",
    title: "一次请求，全链路关联",
    description:
      "自动衔接 trace.id、span.id 与 request.id，同时安全补充用户、来源 IP 与匿名化 Session 引用。",
    color: "cyan",
  },
  {
    icon: Fingerprint,
    eyebrow: "AUDITABLE",
    title: "关键操作，可审计追溯",
    description:
      "强制事件时间、发起者、动作、描述与结果；同步记录本地证据，并提供 WORM 不可变存储扩展口。",
    color: "amber",
  },
  {
    icon: ShieldCheck,
    eyebrow: "SECURE",
    title: "默认安全，而非事后补救",
    description:
      "敏感键掩码、日志注入防护、长度限制、MDC 白名单与可信代理解析共同守住数据边界。",
    color: "green",
  },
  {
    icon: Layers3,
    eyebrow: "COMPATIBLE",
    title: "一套 API，跨越两代技术栈",
    description:
      "Java 8 / Boot 2.7 与 Java 17+ / Boot 3、4 共享核心 API，Logback 与 Log4j2 可自由选择。",
    color: "blue",
  },
  {
    icon: Gauge,
    eyebrow: "OPERATIONAL",
    title: "186 天留存，边界清晰",
    description:
      "文件按天与大小双滚动，容器与主机策略分离，提供 Filebeat、Fluent Bit、ILM 与 ISM 模板。",
    color: "rose",
  },
];

const featuredDocuments = documents.filter((document) =>
  [
    "04-integration-guide",
    "04g-business-catalog-and-lombok",
    "13-configuration-reference",
    "17-audit-traceability-integration",
    "18-maven-central-release",
    "06-security-and-audit",
    "05-operations-and-retention",
    "09-troubleshooting",
  ].includes(document.slug),
);

export default function Home() {
  return (
    <main className="site-frame">
      <ScrollReveal />
      <SiteHeader />

      <section className="hero">
        <div className="hero-grid" aria-hidden="true" />
        <div className="aurora aurora-one" aria-hidden="true" />
        <div className="aurora aurora-two" aria-hidden="true" />
        <div className="shell hero-layout">
          <div className="hero-copy">
            <a
              className="announcement"
              href="https://central.sonatype.com/artifact/dev.flyfish/unilog-bom/2.2.0"
            >
              <span className="announcement-dot" />
              UniLog 2.2.0 · Maven Central
              <ChevronRight size={15} aria-hidden="true" />
            </a>
            <p className="hero-kicker">ENTERPRISE LOGGING, FINALLY UNIFIED.</p>
            <h1>
              让每一条日志
              <br />
              <span className="gradient-text">都有标准。</span>
            </h1>
            <p className="hero-summary">
              面向 Spring Boot 的企业级统一日志框架。
              <br className="desktop-only" />
              一次接入，统一应用、访问与审计日志。
            </p>
            <div className="hero-actions">
              <Link className="button button-primary button-large" href="/docs/04-integration-guide">
                5 分钟开始接入
                <ArrowRight size={17} aria-hidden="true" />
              </Link>
              <a
                className="button button-ghost button-large"
                href="https://github.com/wybaby168/UniLog"
              >
                查看 GitHub
              </a>
            </div>
            <div className="hero-trust">
              <span>
                <Check size={14} /> Apache 2.0
              </span>
              <span>
                <Check size={14} /> Java 8–21
              </span>
              <span>
                <Check size={14} /> Boot 2.7–4.1
              </span>
            </div>
          </div>

          <div className="hero-visual" aria-label="UniLog 结构化日志示例">
            <div className="orbit orbit-one" aria-hidden="true" />
            <div className="orbit orbit-two" aria-hidden="true" />
            <div className="terminal-card">
              <div className="terminal-topbar">
                <div className="terminal-dots" aria-hidden="true">
                  <i />
                  <i />
                  <i />
                </div>
                <span>application.json</span>
                <span className="live-label">
                  <i />
                  LIVE
                </span>
              </div>
              <div className="terminal-body">
                <div className="log-line log-line-one">
                  <span className="log-time">10:24:18.042</span>
                  <span className="log-info">INFO</span>
                  <span className="log-event">order.created</span>
                </div>
                <div className="json-block">
                  <div>
                    <span className="json-key">&quot;@timestamp&quot;</span>
                    <span>: </span>
                    <span className="json-value">&quot;2026-07-30T02:24:18Z&quot;</span>
                  </div>
                  <div>
                    <span className="json-key">&quot;event.action&quot;</span>
                    <span>: </span>
                    <span className="json-highlight">&quot;order.created&quot;</span>
                  </div>
                  <div>
                    <span className="json-key">&quot;event.outcome&quot;</span>
                    <span>: </span>
                    <span className="json-success">&quot;success&quot;</span>
                  </div>
                  <div>
                    <span className="json-key">&quot;trace.id&quot;</span>
                    <span>: </span>
                    <span className="json-value">&quot;4bf92f3577b34da6...&quot;</span>
                  </div>
                  <div>
                    <span className="json-key">&quot;request.id&quot;</span>
                    <span>: </span>
                    <span className="json-value">&quot;req-8c1f97a2&quot;</span>
                  </div>
                  <div>
                    <span className="json-key">&quot;user.id&quot;</span>
                    <span>: </span>
                    <span className="json-value">&quot;usr_10482&quot;</span>
                  </div>
                </div>
                <div className="terminal-stream">
                  <span className="stream-pulse" />
                  <span>3 channels synchronized</span>
                  <span className="stream-count">27 evt/s</span>
                </div>
              </div>
            </div>
            <div className="floating-badge badge-a">
              <ScrollText size={17} />
              audit
              <BadgeCheck size={15} />
            </div>
            <div className="floating-badge badge-b">
              <Network size={17} />
              trace linked
            </div>
          </div>
        </div>

        <div className="shell stats-strip" data-reveal>
          <div>
            <strong>18</strong>
            <span>模块全量构建</span>
          </div>
          <div>
            <strong>54</strong>
            <span>自动化测试</span>
          </div>
          <div>
            <strong>6</strong>
            <span>端到端示例</span>
          </div>
          <div>
            <strong>186</strong>
            <span>天留存基线</span>
          </div>
        </div>
      </section>

      <section className="section capabilities-section" id="capabilities">
        <div className="shell">
          <div className="section-heading centered" data-reveal>
            <span className="section-label">
              <Sparkles size={14} /> WHAT UNILOG SOLVES
            </span>
            <h2>日志基础设施，不该每个项目重做一遍</h2>
            <p>把生产级日志的复杂度沉到框架里，让业务团队专注于值得记录的事件。</p>
          </div>
          <div className="capability-grid">
            {capabilities.map(({ icon: Icon, eyebrow, title, description, color }, index) => (
              <article
                className={`capability-card tone-${color}`}
                data-reveal
                style={{ "--delay": `${index * 70}ms` } as React.CSSProperties}
                key={title}
              >
                <div className="card-icon">
                  <Icon size={22} aria-hidden="true" />
                </div>
                <span>{eyebrow}</span>
                <h3>{title}</h3>
                <p>{description}</p>
                <i className="card-glow" aria-hidden="true" />
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="section architecture-section" id="architecture">
        <div className="shell">
          <div className="section-heading split-heading" data-reveal>
            <div>
              <span className="section-label">
                <Boxes size={14} /> ONE API, THREE CHANNELS
              </span>
              <h2>架构清晰，边界明确</h2>
            </div>
            <p>
              业务只依赖统一 API；框架负责结构化、安全与路由，平台负责采集、索引生命周期和不可变归档。
            </p>
          </div>

          <div className="pipeline" data-reveal>
            <div className="pipeline-node source-node">
              <div className="node-icon">
                <Code2 size={21} />
              </div>
              <span>Spring Boot</span>
              <strong>业务应用</strong>
            </div>
            <div className="pipeline-link">
              <i />
              <ChevronRight size={17} />
            </div>
            <div className="pipeline-node core-node">
              <div className="node-icon">
                <Layers3 size={22} />
              </div>
              <span>Unified API</span>
              <strong>UniLog Starter</strong>
              <em>sanitize · correlate · route</em>
            </div>
            <div className="pipeline-link split-link">
              <i />
              <ChevronRight size={17} />
            </div>
            <div className="channel-stack">
              <div>
                <CircleDot size={16} />
                <span>application</span>
              </div>
              <div>
                <Network size={16} />
                <span>access</span>
              </div>
              <div>
                <Fingerprint size={16} />
                <span>audit</span>
              </div>
            </div>
            <div className="pipeline-link">
              <i />
              <ChevronRight size={17} />
            </div>
            <div className="destination-stack">
              <div>
                <Cloud size={16} />
                <span>stdout</span>
              </div>
              <div>
                <DatabaseZap size={16} />
                <span>Elastic / OpenSearch</span>
              </div>
              <div>
                <LockKeyhole size={16} />
                <span>WORM archive</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="section audit-section">
        <div className="shell audit-layout">
          <div className="audit-visual" data-reveal>
            <div className="audit-ring ring-one" />
            <div className="audit-ring ring-two" />
            <div className="audit-shield">
              <Fingerprint size={42} strokeWidth={1.5} />
              <span>VERIFIED</span>
            </div>
            <div className="audit-event event-one">
              <span>event.id</span>
              <strong>8b7a…4f12</strong>
            </div>
            <div className="audit-event event-two">
              <span>actor</span>
              <strong>admin / 10482</strong>
            </div>
            <div className="audit-event event-three">
              <span>outcome</span>
              <strong>SUCCESS</strong>
            </div>
          </div>
          <div className="audit-copy" data-reveal>
            <span className="section-label">
              <LockKeyhole size={14} /> AUDIT BY CONSTRUCTION
            </span>
            <h2>不是“打印过”，而是“证明过”</h2>
            <p>
              UniLog 把审计要求落实到类型和运行时校验。缺少发起者、描述或明确结果的事件无法构建，
              不可变存储失败也不会被悄悄忽略。
            </p>
            <ul className="check-list">
              <li>
                <Check size={16} />
                自动生成稳定事件 ID 与 UTC 发生时间
              </li>
              <li>
                <Check size={16} />
                用户、可信来源 IP、Session 哈希引用统一关联
              </li>
              <li>
                <Check size={16} />
                本地同步证据 + 可插拔 AppendOnlyAuditSink 双写
              </li>
              <li>
                <Check size={16} />
                审计失败可选择 fail-closed 或显式恢复流程
              </li>
            </ul>
            <Link className="text-link" href="/docs/17-audit-traceability-integration">
              阅读审计追溯接入指南
              <ArrowRight size={16} />
            </Link>
          </div>
        </div>
      </section>

      <section className="section compatibility-section">
        <div className="shell compatibility-layout">
          <div className="compatibility-copy" data-reveal>
            <span className="section-label">
              <GitBranch size={14} /> COMPATIBILITY WITHOUT COMPROMISE
            </span>
            <h2>从 Java 8 到 Java 21，一路向前</h2>
            <p>
              Legacy 与 Modern 两条兼容线共享同一套核心 API。升级运行时，不需要改写业务日志调用。
            </p>
            <div className="compatibility-tags">
              <span>Java 8</span>
              <i />
              <span>Java 17</span>
              <i />
              <span>Java 21</span>
            </div>
          </div>
          <div className="matrix-card" data-reveal>
            <div className="matrix-header">
              <span>运行基线</span>
              <span>Spring Boot</span>
              <span>后端</span>
            </div>
            <div className="matrix-row">
              <strong>Legacy</strong>
              <span>2.7.18</span>
              <span>
                <i className="status-dot" /> Logback / Log4j2
              </span>
            </div>
            <div className="matrix-row matrix-highlight">
              <strong>Modern</strong>
              <span>3.5.16 / 4.1.0</span>
              <span>
                <i className="status-dot" /> Logback / Log4j2
              </span>
            </div>
            <div className="matrix-footer">
              <BadgeCheck size={16} />
              六套示例完成真实运行时端到端验证
            </div>
          </div>
        </div>
      </section>

      <section className="section quickstart-section">
        <div className="shell quickstart-layout">
          <div className="quickstart-copy" data-reveal>
            <span className="section-label">
              <TerminalSquare size={14} /> START IN MINUTES
            </span>
            <h2>一个 Starter，立即统一</h2>
            <p>
              导入 BOM，选择与你的 Spring Boot 和日志后端匹配的 Starter。其余交给自动配置。
            </p>
            <div className="step-list">
              <div>
                <span>01</span>
                <p>
                  <strong>导入 BOM</strong>
                  锁定全套 UniLog 模块版本
                </p>
              </div>
              <div>
                <span>02</span>
                <p>
                  <strong>选择 Starter</strong>
                  Boot 2 / 3 / 4 × Logback / Log4j2
                </p>
              </div>
              <div>
                <span>03</span>
                <p>
                  <strong>声明应用名</strong>
                  启动即获得统一 JSON 与请求关联
                </p>
              </div>
            </div>
          </div>
          <div className="code-card" data-reveal>
            <div className="code-card-header">
              <span>pom.xml</span>
              <CopyButton value={mavenSnippet} />
            </div>
            <pre>
              <code>
                <span className="code-muted">&lt;dependency&gt;</span>
                {"\n  "}
                <span className="code-key">&lt;groupId&gt;</span>
                dev.flyfish
                <span className="code-key">&lt;/groupId&gt;</span>
                {"\n  "}
                <span className="code-key">&lt;artifactId&gt;</span>
                unilog-spring-boot3-starter-logback
                <span className="code-key">&lt;/artifactId&gt;</span>
                {"\n  "}
                <span className="code-key">&lt;version&gt;</span>
                2.2.0
                <span className="code-key">&lt;/version&gt;</span>
                {"\n"}
                <span className="code-muted">&lt;/dependency&gt;</span>
              </code>
            </pre>
            <div className="code-result">
              <Check size={15} />
              Maven Central 2.2.0 · Auto-configured · Correlation ready
            </div>
          </div>
        </div>
      </section>

      <section className="section docs-section">
        <div className="shell">
          <div className="section-heading split-heading" data-reveal>
            <div>
              <span className="section-label">
                <BookOpenIcon /> DOCUMENTATION
              </span>
              <h2>从第一行代码，到 186 天之后</h2>
            </div>
            <Link className="button button-ghost" href="/docs">
              浏览全部 {documents.length} 篇文档
              <ArrowRight size={16} />
            </Link>
          </div>
          <div className="docs-grid">
            {featuredDocuments.map((document, index) => (
              <Link
                className="doc-card"
                data-reveal
                style={{ "--delay": `${index * 60}ms` } as React.CSSProperties}
                href={`/docs/${document.slug}`}
                key={document.slug}
              >
                <div className="doc-card-icon">
                  <DocIcon index={document.order} />
                </div>
                <div>
                  <span>{document.section}</span>
                  <h3>{document.title.replace(/^UniLog[：:]\s*/, "")}</h3>
                  <p>{document.description}</p>
                </div>
                <ArrowRight className="doc-arrow" size={17} />
              </Link>
            ))}
          </div>
        </div>
      </section>

      <section className="section final-cta">
        <div className="shell">
          <div className="cta-panel" data-reveal>
            <div className="cta-grid" aria-hidden="true" />
            <div>
              <span className="section-label">
                <Sparkles size={14} /> OPEN SOURCE · PRODUCTION READY
              </span>
              <h2>准备好让日志真正统一了吗？</h2>
              <p>从一个服务开始，让标准自然扩展到整个组织。</p>
            </div>
            <div className="cta-actions">
              <Link className="button button-primary button-large" href="/docs/04-integration-guide">
                开始接入
                <ArrowRight size={17} />
              </Link>
              <Link className="button button-ghost button-large" href="/api">
                <Search size={16} />
                浏览 API
              </Link>
            </div>
          </div>
        </div>
      </section>

      <SiteFooter />
    </main>
  );
}

function BookOpenIcon() {
  return <ScrollText size={14} aria-hidden="true" />;
}
