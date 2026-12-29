import { useEffect, useRef } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';

gsap.registerPlugin(ScrollTrigger);
export { ScrollTrigger };

const prefersReducedMotion = () =>
  typeof window !== 'undefined' &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches;

/**
 * Défilement programmé doux (natif : coût nul, fluide sur tous les navigateurs).
 * `immediate` saute sans animation (changement d'onglet).
 */
export function smoothScrollTo(target, options = {}) {
  const top = typeof target === 'number'
    ? target
    : (target?.getBoundingClientRect?.().top ?? 0) + window.scrollY + (options.offset || 0);
  window.scrollTo({
    top,
    behavior: options.immediate || prefersReducedMotion() ? 'auto' : 'smooth',
  });
}

/** Recalcule les positions ScrollTrigger après un changement de mise en page. */
export function refreshScroll() {
  if (typeof window !== 'undefined') requestAnimationFrame(() => ScrollTrigger.refresh());
}

/* Barre de progression de lecture, pilotée par le scroll. */
export function ScrollProgress() {
  const barRef = useRef(null);

  useEffect(() => {
    const el = barRef.current;
    if (!el) return undefined;
    const onScroll = () => {
      const max = document.documentElement.scrollHeight - window.innerHeight;
      const p = max > 0 ? Math.min(1, window.scrollY / max) : 0;
      el.style.transform = `scaleX(${p})`;
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll);
    return () => {
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onScroll);
    };
  }, []);

  return <div className="scroll-progress" ref={barRef} aria-hidden="true" />;
}

/**
 * Fond de forêt brumeuse, commun à tout le site.
 * Volontairement 100 % statique (aucune animation, aucun filtre, aucun canvas) :
 * la photo et ses voiles sont peints une seule fois, le scroll reste fluide
 * même sur Firefox/Linux ou sans accélération GPU.
 */
export function ForestBackground() {
  return (
    <div className="forest-bg" aria-hidden="true">
      <div className="forest-photo" />
      <div className="forest-veil" />
      <div className="forest-glow" />
      <div className="forest-vignette" />
    </div>
  );
}
