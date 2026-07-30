import { marked } from "marked";
import apiData from "@/content/api.generated.json";
import docsData from "@/content/docs.generated.json";

export type DocumentEntry = {
  slug: string;
  order: number;
  title: string;
  description: string;
  section: string;
  sourcePath: string;
  sourceUrl: string;
  markdown: string;
};

export type ApiEntry = {
  name: string;
  kind: "class" | "interface" | "enum" | "record";
  packageName: string;
  moduleName: string;
  description: string;
  signatures: string[];
  sourcePath: string;
  sourceUrl: string;
};

export const documents = docsData as DocumentEntry[];
export const apiEntries = apiData as ApiEntry[];

export function documentBySlug(slug: string) {
  return documents.find((document) => document.slug === slug);
}

export function adjacentDocuments(slug: string) {
  const index = documents.findIndex((document) => document.slug === slug);
  return {
    previous: index > 0 ? documents[index - 1] : undefined,
    next: index >= 0 && index < documents.length - 1 ? documents[index + 1] : undefined,
  };
}

export function documentGroups() {
  return documents.reduce<Record<string, DocumentEntry[]>>((groups, document) => {
    (groups[document.section] ??= []).push(document);
    return groups;
  }, {});
}

export type TocEntry = {
  depth: number;
  title: string;
  id: string;
};

function slugify(value: string, index: number) {
  const slug = value
    .toLowerCase()
    .replace(/<[^>]+>/g, "")
    .replace(/[`*_~[\](){}:：，。！？、/\\]/g, "")
    .replace(/\s+/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "");
  return slug || `section-${index + 1}`;
}

export function documentToc(markdown: string): TocEntry[] {
  return [...markdown.matchAll(/^(#{2,3})\s+(.+)$/gm)].map((match, index) => ({
    depth: match[1].length,
    title: match[2].replace(/[`*_~]/g, "").trim(),
    id: slugify(match[2], index),
  }));
}

function rewriteRepositoryLinks(markdown: string) {
  const slugByPath = new Map(
    documents.map((document) => [document.sourcePath.toLowerCase(), document.slug]),
  );

  return markdown.replace(/\]\(([^)#]+\.md)(#[^)]+)?\)/gi, (full, link, hash = "") => {
    const normalized = String(link)
      .replace(/^\.\//, "")
      .replace(/^\.\.\//, "")
      .toLowerCase();
    const direct = slugByPath.get(normalized);
    const fromDocs = slugByPath.get(`docs/${normalized}`);
    const slug = direct ?? fromDocs;
    return slug ? `](/docs/${slug}${hash})` : full;
  });
}

export function renderDocument(markdown: string) {
  const toc = documentToc(markdown);
  let headingIndex = 0;
  const rendered = marked.parse(rewriteRepositoryLinks(markdown), {
    gfm: true,
    breaks: false,
  }) as string;

  return rendered.replace(/<h([23])>([\s\S]*?)<\/h\1>/g, (full, depth, title) => {
    const item = toc[headingIndex++];
    return item
      ? `<h${depth} id="${item.id}"><a class="heading-anchor" href="#${item.id}" aria-label="链接到本节">#</a>${title}</h${depth}>`
      : full;
  });
}
