import type { Metadata } from "next";
import { notFound } from "next/navigation";
import {
  adjacentDocuments,
  documentBySlug,
  documentGroups,
  documents,
  documentToc,
} from "@/lib/content";
import { renderDocument } from "@/lib/markdown";
import { DocumentContent } from "./DocumentContent";

type PageProps = { params: Promise<{ slug: string }> };

export function generateStaticParams() {
  return documents.map((document) => ({ slug: document.slug }));
}

export async function generateMetadata({ params }: PageProps): Promise<Metadata> {
  const { slug } = await params;
  const document = documentBySlug(slug);
  if (!document) return {};
  return {
    title: document.title.replace(/^UniLog[：:]\s*/, ""),
    description: document.description,
    alternates: { canonical: `/docs/${document.slug}` },
  };
}

export default async function DocumentPage({ params }: PageProps) {
  const { slug } = await params;
  const document = documentBySlug(slug);
  if (!document) notFound();

  const adjacent = adjacentDocuments(slug);
  const groups = Object.entries(documentGroups()).map(([section, entries]) => ({
    section,
    documents: entries.map(({ slug: entrySlug, title }) => ({ slug: entrySlug, title })),
  }));

  return (
    <DocumentContent
      document={{
        slug: document.slug,
        title: document.title,
        section: document.section,
        sourceUrl: document.sourceUrl,
      }}
      groups={groups}
      html={renderDocument(document.markdown)}
      next={
        adjacent.next
          ? { slug: adjacent.next.slug, title: adjacent.next.title }
          : undefined
      }
      previous={
        adjacent.previous
          ? { slug: adjacent.previous.slug, title: adjacent.previous.title }
          : undefined
      }
      toc={documentToc(document.markdown)}
    />
  );
}
