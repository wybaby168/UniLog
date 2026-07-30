import type { Metadata } from "next";
import { apiEntries } from "@/lib/content";
import ApiPageContent from "./ApiPageContent";

export const metadata: Metadata = {
  title: "Java API 参考",
  description: "UniLog 全部公开 Java API、类型、方法签名、扩展接口与源码入口。",
  alternates: { canonical: "/api" },
};

export default function ApiPage() {
  return <ApiPageContent entries={apiEntries} />;
}
