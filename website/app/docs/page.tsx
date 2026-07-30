import type { Metadata } from "next";
import { documents } from "@/lib/content";
import DocsPageContent from "./DocsPageContent";

export const metadata: Metadata = {
  title: "文档中心",
  description: "UniLog 完整文档：接入、配置、日志规范、审计追溯、运维留存、安全治理与迁移排障。",
  alternates: { canonical: "/docs" },
};

export default function DocsPage() {
  const summaries = documents.map((document) => ({
    slug: document.slug,
    order: document.order,
    title: document.title,
    description: document.description,
    section: document.section,
  }));
  return <DocsPageContent summaries={summaries} />;
}
