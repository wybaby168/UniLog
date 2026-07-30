import type { Metadata } from "next";
import HomePage from "./HomePage";

export const metadata: Metadata = {
  title: "UniLog — Spring Boot 企业统一日志框架",
  description:
    "统一应用日志、访问日志与审计日志，兼容 Java 8–21、Spring Boot 2.7–4.1、Logback 与 Log4j2。",
};

export default function Home() {
  return <HomePage />;
}
