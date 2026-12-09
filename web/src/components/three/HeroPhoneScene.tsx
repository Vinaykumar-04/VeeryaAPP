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

function PhoneModel({ scrollProgress }: { scrollProgress: number }) {
  const groupRef = React.useRef<THREE.Group>(null);
  const texture = useTexture(withBasePath("/assets/home.png"));

  React.useEffect(() => {
    texture.colorSpace = THREE.SRGBColorSpace;
    texture.anisotropy = 8;
  }, [texture]);

  useFrame((state) => {
    if (!groupRef.current) return;
    const targetX = -state.pointer.y * 0.14 + scrollProgress * 0.12;
    const targetY = state.pointer.x * 0.24 - 0.12 + scrollProgress * 0.18;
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
          src={withBasePath("/assets/home.png")}
          alt="Veerya Charya Home screen showing daily timeline and checklist"
          className="block h-auto w-full"
        />
      </div>
    </div>
  );
}

export function HeroPhoneScene() {
  const [reducedMotion, setReducedMotion] = React.useState(false);
  const [mounted, setMounted] = React.useState(false);
  const [scrollProgress, setScrollProgress] = React.useState(0);

  React.useEffect(() => {
    setMounted(true);
    const mq = window.matchMedia("(prefers-reduced-motion: reduce)");
    setReducedMotion(mq.matches);
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener("change", onChange);

    const onScroll = () => {
      const progress = Math.min(window.scrollY / 600, 1);
      setScrollProgress(progress);
    };
    window.addEventListener("scroll", onScroll, { passive: true });

    return () => {
      mq.removeEventListener("change", onChange);
      window.removeEventListener("scroll", onScroll);
    };
  }, []);

  if (!mounted || reducedMotion) {
    return <FallbackPhone />;
  }

  return (
    <div className="relative mx-auto h-[460px] w-full max-w-[360px] sm:h-[520px]">
      {/* Soft ambient light behind phone */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-10 rounded-full bg-[radial-gradient(circle,rgba(239,35,60,0.22)_0%,rgba(56,189,248,0.08)_55%,transparent_75%)] blur-3xl"
      />
      <WebGLErrorBoundary fallback={<FallbackPhone />}>
        <Canvas
          dpr={[1, 2]}
          camera={{ position: [0, 0, 5.4], fov: 42 }}
          gl={{ antialias: true, alpha: true, powerPreference: "high-performance" }}
          aria-label="Interactive 3D preview of Veerya Charya Android app"
        >
          <ambientLight intensity={0.85} />
          <directionalLight position={[4, 5, 6]} intensity={1.8} color="#ffffff" />
          <pointLight position={[-3.5, 2, 3]} intensity={2.2} color="#EF233C" />
          <pointLight position={[3.5, -2, 3]} intensity={1.1} color="#38BDF8" />
          <React.Suspense fallback={null}>
            <PhoneModel scrollProgress={scrollProgress} />
          </React.Suspense>
        </Canvas>
      </WebGLErrorBoundary>
    </div>
  );
}
