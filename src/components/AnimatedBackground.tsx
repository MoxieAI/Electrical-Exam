"use client";

import { useEffect, useRef } from "react";

export default function AnimatedBackground() {
  const canvasRef = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    let w = (canvas.width = window.innerWidth);
    let h = (canvas.height = window.innerHeight);
    
    let mouse = { x: w / 2, y: h / 2, active: false };

    const handleMouseMove = (e: MouseEvent) => {
      mouse.x = e.clientX;
      mouse.y = e.clientY;
      mouse.active = true;
    };
    
    const handleMouseLeave = () => {
      mouse.active = false;
    };

    const handleResize = () => {
      w = canvas.width = window.innerWidth;
      h = canvas.height = window.innerHeight;
    };

    window.addEventListener("mousemove", handleMouseMove);
    window.addEventListener("mouseout", handleMouseLeave);
    window.addEventListener("resize", handleResize);

    // Node class for the "drifting energy nodes"
    class EnergyNode {
      x: number;
      y: number;
      radius: number;
      vx: number;
      vy: number;
      baseRadius: number;
      angle: number;

      constructor() {
        this.x = Math.random() * w;
        this.y = Math.random() * h;
        this.baseRadius = Math.random() * 2 + 1;
        this.radius = this.baseRadius;
        this.vx = (Math.random() - 0.5) * 1.5;
        this.vy = (Math.random() - 0.5) * 1.5;
        this.angle = Math.random() * Math.PI * 2;
      }

      update() {
        this.x += this.vx;
        this.y += this.vy;

        // Bounce off walls
        if (this.x < 0 || this.x > w) this.vx *= -1;
        if (this.y < 0 || this.y > h) this.vy *= -1;

        // Pulse effect
        this.angle += 0.05;
        this.radius = this.baseRadius + Math.sin(this.angle) * 1.5;
        if (this.radius < 0.1) this.radius = 0.1; // Prevent negative radius
      }

      draw() {
        if (!ctx) return;
        ctx.beginPath();
        ctx.arc(this.x, this.y, this.radius, 0, Math.PI * 2);
        ctx.fillStyle = "rgba(229, 228, 226, 0.9)"; // Platinum core
        ctx.shadowBlur = 20;
        ctx.shadowColor = "rgba(255, 215, 0, 0.8)"; // Gold halo
        ctx.fill();
        ctx.shadowBlur = 0; // Reset
      }
    }

    // Particle class for streaming charge particles
    class ChargeParticle {
      x: number;
      y: number;
      speedX: number;
      speedY: number;
      opacity: number;

      constructor() {
        this.x = Math.random() * w;
        this.y = Math.random() * h;
        this.speedX = Math.random() * 2 - 1;     // Drift horizontally
        this.speedY = -(Math.random() * 3 + 1);  // Stream upwards
        this.opacity = Math.random() * 0.5 + 0.1;
      }

      update() {
        this.x += this.speedX;
        this.y += this.speedY;
        
        // Wrap around
        if (this.y < -50 || this.x > w + 50 || this.x < -50) {
          this.x = Math.random() * w;
          this.y = h + 50;
        }
      }

      draw() {
        if (!ctx) return;
        ctx.beginPath();
        ctx.moveTo(this.x, this.y);
        ctx.lineTo(this.x - this.speedX * 3, this.y - this.speedY * 3);
        ctx.strokeStyle = `rgba(255, 215, 0, ${this.opacity})`; // Gold stream
        ctx.lineWidth = 1.5;
        ctx.stroke();
      }
    }

    // Lightning fractal drawer
    function drawLightning(x1: number, y1: number, x2: number, y2: number, segments: number) {
      if (!ctx) return;
      ctx.beginPath();
      ctx.moveTo(x1, y1);
      
      let currentX = x1;
      let currentY = y1;
      
      for (let i = 1; i <= segments; i++) {
        const targetX = x1 + (x2 - x1) * (i / segments);
        const targetY = y1 + (y2 - y1) * (i / segments);
        
        // Add jagged offset (higher offset = more chaotic lightning)
        const offset = (Math.random() - 0.5) * 30;
        
        // Constrain the final point exactly to target
        const nx = i === segments ? targetX : targetX + offset;
        const ny = i === segments ? targetY : targetY + offset;
        
        ctx.lineTo(nx, ny);
        currentX = nx;
        currentY = ny;
      }
      
      ctx.strokeStyle = "rgba(255, 215, 0, 0.8)"; // Vivid Gold Arc
      ctx.lineWidth = 2;
      ctx.lineCap = "round";
      ctx.shadowBlur = 15;
      ctx.shadowColor = "rgba(255, 215, 0, 1)";
      ctx.stroke();
      ctx.shadowBlur = 0; // Reset
    }

    const nodes: EnergyNode[] = Array.from({ length: 45 }, () => new EnergyNode());
    const particles: ChargeParticle[] = Array.from({ length: 120 }, () => new ChargeParticle());

    function animate() {
      if (!ctx) return;

      // Dark void with trail effect (smooth animated void)
      // The alpha value dictates the trail length. Lower = longer trails.
      ctx.fillStyle = "rgba(5, 5, 5, 0.25)"; 
      ctx.fillRect(0, 0, w, h);

      // Draw charge particles streaming through the void
      particles.forEach(p => {
        p.update();
        p.draw();
      });

      // Update and draw orbiting nodes
      nodes.forEach(node => {
        node.update();
        node.draw();
      });

      // Living electrical arc system
      for (let i = 0; i < nodes.length; i++) {
        // Inter-node connections
        for (let j = i + 1; j < nodes.length; j++) {
          const dx = nodes[i].x - nodes[j].x;
          const dy = nodes[i].y - nodes[j].y;
          const dist = Math.sqrt(dx * dx + dy * dy);
          
          if (dist < 120) {
            ctx.beginPath();
            ctx.moveTo(nodes[i].x, nodes[i].y);
            ctx.lineTo(nodes[j].x, nodes[j].y);
            ctx.strokeStyle = `rgba(229, 228, 226, ${1 - dist / 120})`; // Platinum web
            ctx.lineWidth = 0.5;
            ctx.stroke();
          }
        }

        // Lightning that chases your cursor
        if (mouse.active) {
          const mdx = nodes[i].x - mouse.x;
          const mdy = nodes[i].y - mouse.y;
          const mdist = Math.sqrt(mdx * mdx + mdy * mdy);
          
          if (mdist < 250) {
            // Draw a jagged lightning arc intermittently (creates the "living/flicker" effect)
            if (Math.random() > 0.4) {
              const segments = Math.floor(mdist / 20) + 2; // Dynamic detail based on distance
              drawLightning(nodes[i].x, nodes[i].y, mouse.x, mouse.y, segments);
            }
          }
        }
      }

      requestAnimationFrame(animate);
    }

    animate();

    return () => {
      window.removeEventListener("mousemove", handleMouseMove);
      window.removeEventListener("mouseout", handleMouseLeave);
      window.removeEventListener("resize", handleResize);
    };
  }, []);

  return (
    <div className="fixed inset-0 z-[-1] bg-[#020202]">
      <canvas
        ref={canvasRef}
        className="block absolute top-0 left-0 w-full h-full"
      />
    </div>
  );
}
