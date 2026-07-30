"use client";

import {
  BookOpenCheck,
  Boxes,
  ClipboardCheck,
  FileCog,
  Fingerprint,
  Gauge,
  GitBranch,
  KeyRound,
  LifeBuoy,
  ListTree,
  Network,
  Rocket,
  ScrollText,
  ShieldCheck,
  SlidersHorizontal,
  Waypoints,
} from "lucide-react";

const icons = [
  Rocket,
  Boxes,
  ScrollText,
  Gauge,
  BookOpenCheck,
  SlidersHorizontal,
  ShieldCheck,
  Waypoints,
  GitBranch,
  LifeBuoy,
  ListTree,
  Network,
  ClipboardCheck,
  FileCog,
  GitBranch,
  ScrollText,
  KeyRound,
  Fingerprint,
];

export function DocIcon({ index, size = 19 }: { index: number; size?: number }) {
  const Icon = icons[index % icons.length];
  return <Icon size={size} aria-hidden="true" />;
}
