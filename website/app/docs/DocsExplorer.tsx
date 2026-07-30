"use client";

import { ArrowRight, Search, X } from "lucide-react";
import Link from "next/link";
import { useMemo, useState } from "react";
import { DocIcon } from "../components/DocIcon";

type DocumentSummary = {
  slug: string;
  order: number;
  title: string;
  description: string;
  section: string;
};

export function DocsExplorer({ documents }: { documents: DocumentSummary[] }) {
  const [query, setQuery] = useState("");
  const normalizedQuery = query.trim().toLowerCase();
  const results = useMemo(
    () =>
      normalizedQuery
        ? documents.filter((document) =>
            `${document.title} ${document.description} ${document.section}`
              .toLowerCase()
              .includes(normalizedQuery),
          )
        : documents,
    [documents, normalizedQuery],
  );
  const groups = results.reduce<Record<string, DocumentSummary[]>>((acc, document) => {
    (acc[document.section] ??= []).push(document);
    return acc;
  }, {});

  return (
    <div className="docs-explorer">
      <div className="search-box">
        <Search size={18} aria-hidden="true" />
        <input
          aria-label="搜索 UniLog 文档"
          onChange={(event) => setQuery(event.target.value)}
          placeholder="搜索接入、审计、留存、配置……"
          type="search"
          value={query}
        />
        {query ? (
          <button onClick={() => setQuery("")} type="button" aria-label="清除搜索">
            <X size={16} />
          </button>
        ) : (
          <kbd>/</kbd>
        )}
      </div>
      <div className="docs-result-meta">
        <span>{normalizedQuery ? `找到 ${results.length} 篇文档` : `${documents.length} 篇完整文档`}</span>
        <span>内容随源码同步</span>
      </div>

      {results.length ? (
        <div className="docs-groups">
          {Object.entries(groups).map(([section, sectionDocuments]) => (
            <section className="docs-group" key={section}>
              <div className="docs-group-title">
                <span>{section}</span>
                <i />
                <em>{sectionDocuments.length}</em>
              </div>
              <div className="docs-index-grid">
                {sectionDocuments.map((document) => (
                  <Link href={`/docs/${document.slug}`} className="docs-index-card" key={document.slug}>
                    <span className="docs-index-icon">
                      <DocIcon index={document.order} size={18} />
                    </span>
                    <span className="docs-index-copy">
                      <strong>{document.title.replace(/^UniLog[：:]\s*/, "")}</strong>
                      <small>{document.description}</small>
                    </span>
                    <ArrowRight size={16} aria-hidden="true" />
                  </Link>
                ))}
              </div>
            </section>
          ))}
        </div>
      ) : (
        <div className="empty-state">
          <Search size={30} />
          <strong>没有找到匹配文档</strong>
          <span>换一个关键词，或清除搜索查看全部内容。</span>
        </div>
      )}
    </div>
  );
}
