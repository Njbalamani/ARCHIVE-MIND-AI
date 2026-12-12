import { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { api } from '../api/client';

export default function Artifact3D({ assetId, contentType }: { assetId: number; contentType?: string }) {
  const mount = useRef<HTMLDivElement | null>(null);
  const [state, setState] = useState<'idle' | 'loading' | 'ready' | 'error'>('idle');
  const [message, setMessage] = useState('');

  useEffect(() => {
    if (!mount.current || !contentType?.startsWith('image/')) return;
    let disposed = false;
    let objectUrl = '';
    let renderer: THREE.WebGLRenderer | null = null;
    let frame = 0;

    setState('loading');
    api.downloadAsset(assetId).then((blob) => {
      if (disposed) return;
      objectUrl = URL.createObjectURL(blob);
      const texture = new THREE.TextureLoader().load(objectUrl);
      const scene = new THREE.Scene();
      const camera = new THREE.PerspectiveCamera(42, 1, 0.1, 100);
      camera.position.set(0, 0, 3.2);
      renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
      renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
      const width = mount.current!.clientWidth;
      const height = mount.current!.clientHeight;
      renderer.setSize(width, height);
      mount.current!.appendChild(renderer.domElement);

      const geometry = new THREE.BoxGeometry(1.7, 2.2, 0.08);
      const side = new THREE.MeshStandardMaterial({ color: new THREE.Color('#0b1226'), roughness: 0.7, metalness: 0.3 });
      const face = new THREE.MeshStandardMaterial({ map: texture, roughness: 0.55, metalness: 0.05 });
      const mesh = new THREE.Mesh(geometry, [side, side, side, side, face, side]);
      scene.add(mesh);
      scene.add(new THREE.AmbientLight(0x88aaff, 1.2));
      const cyan = new THREE.PointLight(0x22d3ee, 18, 20); cyan.position.set(3, 3, 4); scene.add(cyan);
      const violet = new THREE.PointLight(0xa855f7, 14, 20); violet.position.set(-3, -2, 3); scene.add(violet);

      const resize = () => {
        if (!renderer || !mount.current) return;
        const w = mount.current.clientWidth; const h = mount.current.clientHeight;
        renderer.setSize(w, h); camera.aspect = w / Math.max(h, 1); camera.updateProjectionMatrix();
      };
      window.addEventListener('resize', resize);

      const animate = () => {
        frame = requestAnimationFrame(animate);
        mesh.rotation.y = Math.sin(Date.now() * 0.0006) * 0.35;
        mesh.rotation.x = Math.sin(Date.now() * 0.0004) * 0.08;
        renderer?.render(scene, camera);
      };
      animate();
      setState('ready');
      return () => {
        window.removeEventListener('resize', resize);
      };
    }).catch((e: Error) => { setState('error'); setMessage(e.message); });

    return () => {
      disposed = true;
      cancelAnimationFrame(frame);
      if (objectUrl) URL.revokeObjectURL(objectUrl);
      if (renderer) {
        renderer.dispose();
        renderer.domElement.remove();
      }
    };
  }, [assetId, contentType]);

  if (!contentType?.startsWith('image/')) {
    return <div className="viewer-fallback">{contentType ?? 'unknown'} preview is not a raster image.</div>;
  }

  return (
    <div className="viewer3d">
      <div ref={mount} className="viewer-canvas" />
      {state === 'loading' && <div className="viewer-overlay">Preparing 3D preview…</div>}
      {state === 'error' && <div className="viewer-overlay error">{message}</div>}
      {state === 'ready' && <div className="viewer-badge">REALTIME 3D · drag-free orbit</div>}
    </div>
  );
}
