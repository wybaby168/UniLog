"use client";

import { useEffect, useRef } from "react";

const glowCardSelector = [
  ".terminal-card",
  ".capability-card",
  ".pipeline",
  ".matrix-card",
  ".code-card",
  ".doc-card",
  ".cta-panel",
  ".docs-index-card",
  ".docs-contribute-card",
  ".api-card",
  ".code-block",
  ".mermaid-block",
].join(",");

export function PointerGlow() {
  const glowRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (
      window.matchMedia("(pointer: coarse)").matches ||
      window.matchMedia("(prefers-reduced-motion: reduce)").matches
    ) {
      return;
    }

    let frame = 0;
    let pointerX = 0;
    let pointerY = 0;
    let pointerTarget: EventTarget | null = null;
    let activeCard: HTMLElement | null = null;

    function clearActiveCard() {
      if (!activeCard) return;
      delete activeCard.dataset.pointerLit;
      activeCard = null;
    }

    function updateGlow() {
      frame = 0;
      const glow = glowRef.current;
      if (!glow) return;

      glow.style.transform = `translate3d(${pointerX - 280}px, ${pointerY - 280}px, 0)`;
      glow.dataset.visible = "true";

      const card =
        pointerTarget instanceof Element
          ? pointerTarget.closest<HTMLElement>(glowCardSelector)
          : null;

      if (card !== activeCard) {
        clearActiveCard();
        activeCard = card;
      }

      if (!card) return;
      const bounds = card.getBoundingClientRect();
      card.style.setProperty("--card-x", `${pointerX - bounds.left}px`);
      card.style.setProperty("--card-y", `${pointerY - bounds.top}px`);
      card.dataset.pointerLit = "true";
    }

    function handlePointerMove(event: PointerEvent) {
      pointerX = event.clientX;
      pointerY = event.clientY;
      pointerTarget = event.target;
      if (!frame) frame = window.requestAnimationFrame(updateGlow);
    }

    function hideGlow() {
      if (glowRef.current) delete glowRef.current.dataset.visible;
      clearActiveCard();
    }

    function handlePointerOut(event: PointerEvent) {
      if (!event.relatedTarget) hideGlow();
    }

    window.addEventListener("pointermove", handlePointerMove, { passive: true });
    window.addEventListener("pointerout", handlePointerOut, { passive: true });
    window.addEventListener("blur", hideGlow);

    return () => {
      if (frame) window.cancelAnimationFrame(frame);
      clearActiveCard();
      window.removeEventListener("pointermove", handlePointerMove);
      window.removeEventListener("pointerout", handlePointerOut);
      window.removeEventListener("blur", hideGlow);
    };
  }, []);

  return <div aria-hidden="true" className="pointer-aurora" ref={glowRef} />;
}
