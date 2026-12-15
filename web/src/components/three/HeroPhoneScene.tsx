"use client";

import * as React from "react";
import * as THREE from "three";
import { Canvas, useFrame } from "@react-three/fiber";
import { Float, RoundedBox, useTexture } from "@react-three/drei";
import { withBasePath } from "@/lib/assets";

class WebGLErrorBoundary extends React.Component<
  { fallback: React.ReactNode; children: React.ReactNode },
  { hasError: boolean }
> {
  constructor(props: { fallback: React.ReactNode; children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  render() {
    if (this.state.hasError) {
      return this.props.fallback;
    }
    return this.props.children;
  }
}

function PhoneModel({
  scrollProgressRef,
}: {
  scrollProgressRef: React.MutableRefObject<number>;
}) {
  const groupRef = React.useRef<THREE.Group>(null);
  const texture = useTexture(withBasePath("/assets/newshots/Screenshot_20261215_000256.png"));

  React.useEffect(() => {
    texture.colorSpace = THREE.SRGBColorSpace;
    texture.anisotropy = 4;
  }, [texture]);

  useFrame((state) => {
    if (!groupRef.current) return;
    const progress = scrollProgressRef.current;
    const targetX = -state.pointer.y * 0.14 + progress * 0.12;
    const targetY = state.pointer.x * 0.24 - 0.12 + progress * 0.18;
    groupRef.current.rotation.x = THREE.MathUtils.lerp(
      groupRef.current.rotation.x,
      targetX,
      0.06
    );
    groupRef.current.rotation.y = THREE.MathUtils.lerp(
      groupRef.current.rotation.y,
      targetY,
      0.06
    );
  });

  return (
    <Float speed={1.6} rotationIntensity={0.08} floatIntensity={0.28}>
      <group ref={groupRef} rotation={[0.04, -0.14, 0]}>
        {/* Obsidian Titanium Chassis */}
        <RoundedBox args={[2.18, 4.48, 0.16]} radius={0.24} smoothness={6}>
          <meshStandardMaterial
            color="#111117"
            metalness={0.85}
            roughness={0.24}
          />
        </RoundedBox>

        {/* Subtle Crimson/Glass Bezel Rim */}
        <RoundedBox
          args={[2.1, 4.4, 0.04]}
          radius={0.21}
          smoothness={6}
          position={[0, 0, 0.068]}
        >
          <meshStandardMaterial
            color="#07070a"
            metalness={0.5}
            roughness={0.3}
          />
        </RoundedBox>

        {/* Real App OLED Display */}
        <mesh position={[0, 0, 0.092]}>
          <planeGeometry args={[1.94, 4.2]} />
          <meshBasicMaterial map={texture} toneMapped={false} />
        </mesh>

        {/* Top Camera Island Pill */}
        <RoundedBox
          args={[0.42, 0.08, 0.015]}
          radius={0.03}
          smoothness={4}
          position={[0, 1.98, 0.096]}
        >
          <meshStandardMaterial color="#050507" roughness={0.4} />
        </RoundedBox>
      </group>
    </Float>
  );
}

function FallbackPhone() {
  return (
    <div className="relative mx-auto w-full max-w-[290px] rounded-[36px] border border-white/20 bg-surface p-2.5">
      <div className="overflow-hidden rounded-[28px] border border-white/10 bg-black">
        <img
          src={withBasePath("/assets/newshots/Screenshot_20261215_000256.png")}
          alt="Veerya Charya Home screen showing daily timeline and checklist"
          loading="lazy"
          decoding="async"
          className="block h-auto w-full"
        />
      </div>
    </div>
  );
}

export function HeroPhoneScene() {
  const [reducedMotion, setReducedMotion] = React.useState(false);
  const [mounted, setMounted] = React.useState(false);
  const [inView, setInView] = React.useState(true);
  const containerRef = React.useRef<HTMLDivElement | null>(null);
  const scrollProgressRef = React.useRef(0);

  React.useEffect(() => {
    setMounted(true);
    const mq = window.matchMedia("(prefers-reduced-motion: reduce)");
    setReducedMotion(mq.matches);
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener("change", onChange);

    let rafId = 0;
    const onScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        scrollProgressRef.current = Math.min(window.scrollY / 600, 1);
        rafId = 0;
      });
    };
    window.addEventListener("scroll", onScroll, { passive: true });

    let observer: IntersectionObserver | undefined;
    if (containerRef.current && typeof IntersectionObserver !== "undefined") {
      observer = new IntersectionObserver(
        (entries) => setInView(entries[0]?.isIntersecting ?? true),
        { threshold: 0.05 }
      );
      observer.observe(containerRef.current);
    }

    return () => {
      mq.removeEventListener("change", onChange);
      window.removeEventListener("scroll", onScroll);
      if (rafId) window.cancelAnimationFrame(rafId);
      observer?.disconnect();
    };
  }, []);

  if (!mounted || reducedMotion) {
    return <FallbackPhone />;
  }

  return (
    <div
      ref={containerRef}
      className="relative mx-auto h-[400px] w-full max-w-[330px] sm:h-[450px] md:h-[470px] lg:h-[530px] lg:max-w-[360px]"
    >
      {/* Subtle studio rim light behind phone */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-10 rounded-full bg-[radial-gradient(circle,rgba(239,35,60,0.20)_0%,rgba(255,255,255,0.04)_52%,transparent_72%)] blur-2xl"
      />
      <WebGLErrorBoundary fallback={<FallbackPhone />}>
        <Canvas
          dpr={[1, 1.5]}
          frameloop={inView ? "always" : "demand"}
          camera={{ position: [0, 0, 5.4], fov: 42 }}
          gl={{ antialias: true, alpha: true, powerPreference: "high-performance" }}
          aria-label="Interactive 3D preview of Veerya Charya Android app"
        >
          <ambientLight intensity={0.85} />
          <directionalLight position={[4, 5, 6]} intensity={1.8} color="#ffffff" />
          <pointLight position={[-3.5, 2, 3]} intensity={2.2} color="#EF233C" />
          <pointLight position={[3.5, -2, 3]} intensity={1.1} color="#38BDF8" />
          <React.Suspense fallback={null}>
            <PhoneModel scrollProgressRef={scrollProgressRef} />
          </React.Suspense>
        </Canvas>
      </WebGLErrorBoundary>
    </div>
  );
}
