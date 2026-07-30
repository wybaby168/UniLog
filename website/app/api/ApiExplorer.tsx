"use client";

import { Braces, ExternalLink, Filter, Search, X } from "lucide-react";
import { useMemo, useState } from "react";
import type { ApiEntry } from "@/lib/content";

export function ApiExplorer({ entries }: { entries: ApiEntry[] }) {
  const modules = useMemo(
    () => ["全部模块", ...Array.from(new Set(entries.map((entry) => entry.moduleName)))],
    [entries],
  );
  const [moduleName, setModuleName] = useState("全部模块");
  const [query, setQuery] = useState("");
  const normalizedQuery = query.trim().toLowerCase();
  const results = useMemo(
    () =>
      entries.filter((entry) => {
        const inModule = moduleName === "全部模块" || entry.moduleName === moduleName;
        const matches =
          !normalizedQuery ||
          `${entry.name} ${entry.packageName} ${entry.description} ${entry.signatures.join(" ")}`
            .toLowerCase()
            .includes(normalizedQuery);
        return inModule && matches;
      }),
    [entries, moduleName, normalizedQuery],
  );

  return (
    <div className="api-explorer">
      <div className="api-toolbar">
        <div className="search-box">
          <Search size={18} />
          <input
            aria-label="搜索 API"
            onChange={(event) => setQuery(event.target.value)}
            placeholder="搜索类型、方法或包名……"
            type="search"
            value={query}
          />
          {query ? (
            <button onClick={() => setQuery("")} type="button" aria-label="清除搜索">
              <X size={16} />
            </button>
          ) : null}
        </div>
        <span className="api-result-count">{results.length} 个公开类型</span>
      </div>

      <div className="module-filter" aria-label="按模块筛选">
        <span>
          <Filter size={14} /> 模块
        </span>
        <div>
          {modules.map((module) => (
            <button
              className={moduleName === module ? "active" : undefined}
              key={module}
              onClick={() => setModuleName(module)}
              type="button"
            >
              {module === "全部模块" ? module : module.replace(/^unilog-/, "")}
            </button>
          ))}
        </div>
      </div>

      {results.length ? (
        <div className="api-list">
          {results.map((entry) => (
            <article className="api-card" id={`${entry.packageName}.${entry.name}`} key={`${entry.packageName}.${entry.name}`}>
              <div className="api-card-heading">
                <span className={`api-kind kind-${entry.kind}`}>{entry.kind}</span>
                <div>
                  <h2>{entry.name}</h2>
                  <code>{entry.packageName}</code>
                </div>
                <a href={entry.sourceUrl} aria-label={`查看 ${entry.name} 源码`}>
                  <ExternalLink size={16} />
                </a>
              </div>
              <p>{entry.description}</p>
              {entry.signatures.length ? (
                <details>
                  <summary>
                    <Braces size={15} />
                    {entry.signatures.length} 个公开成员
                  </summary>
                  <div className="signature-list">
                    {entry.signatures.map((signature) => (
                      <code key={signature}>{signature}</code>
                    ))}
                  </div>
                </details>
              ) : (
                <span className="marker-api">标记类型，无额外公开成员</span>
              )}
              <div className="api-card-footer">
                <span>{entry.moduleName}</span>
                <span>{entry.sourcePath}</span>
              </div>
            </article>
          ))}
        </div>
      ) : (
        <div className="empty-state">
          <Search size={30} />
          <strong>没有找到匹配 API</strong>
          <span>调整关键词或模块筛选条件。</span>
        </div>
      )}
    </div>
  );
}
