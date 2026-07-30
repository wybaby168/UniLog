import type { Metadata } from "next";
import { PointerGlow } from "./components/PointerGlow";
import "./globals.css";

export const metadata: Metadata = {
  metadataBase: new URL("https://uni-log.flyfish.group"),
  title: {
    default: "UniLog — Spring Boot 企业统一日志框架",
    template: "%s · UniLog",
  },
  description:
    "一次接入，统一应用日志、访问日志与审计日志。支持 Java 8–21、Spring Boot 2.7–4.1、Logback 与 Log4j2。",
  keywords: [
    "UniLog",
    "Spring Boot",
    "Java",
    "统一日志",
    "审计日志",
    "Logback",
    "Log4j2",
    "ECS",
  ],
  authors: [{ name: "Flyfish Open Source Studio" }],
  alternates: { canonical: "/" },
  icons: { icon: "/favicon.svg?v=2" },
  openGraph: {
    type: "website",
    locale: "zh_CN",
    url: "https://uni-log.flyfish.group",
    siteName: "UniLog",
    title: "UniLog — 让每一条日志都有标准",
    description: "企业级 Spring Boot 统一日志框架：结构化、可关联、安全、可审计。",
    images: [
      {
        url: "/og.png",
        width: 1731,
        height: 909,
        alt: "UniLog — 让每一条日志都有标准",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "UniLog — 让每一条日志都有标准",
    description: "企业级 Spring Boot 统一日志框架：结构化、可关联、安全、可审计。",
    images: ["/og.png"],
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="zh-CN">
      <body>
        <PointerGlow />
        {children}
      </body>
    </html>
  );
}
