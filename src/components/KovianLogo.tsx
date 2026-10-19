import React, { useState } from "react";

type KovianLogoProps = {
  size?: number | string;
  variant?: "full" | "symbol";
  className?: string;
  style?: React.CSSProperties;
};

export function KovianLogo({
  size = 36,
  variant = "full",
  className = "",
  style = {},
}: KovianLogoProps) {
  const dimension = typeof size === "number" ? `${size}px` : size;
  const [imageError, setImageError] = useState(false);

  if (variant === "full" && !imageError) {
    return (
      <img
        src="/kovian-logo.jpg"
        alt="KOVIAN"
        width={dimension}
        height={dimension}
        className={className}
        onError={() => setImageError(true)}
        style={{
          display: "inline-block",
          verticalAlign: "middle",
          width: dimension,
          height: dimension,
          borderRadius: "22%",
          objectFit: "contain",
          boxShadow: "0 2px 8px rgba(0, 0, 0, 0.15)",
          flexShrink: 0,
          ...style,
        }}
      />
    );
  }

  if (variant === "symbol") {
    return (
      <svg
        viewBox="120 115 272 282"
        width={dimension}
        height={dimension}
        className={className}
        style={{ display: "inline-block", verticalAlign: "middle", ...style }}
      >
        <defs>
          <linearGradient id="symKStemGrad" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#00f5ab" />
            <stop offset="50%" stopColor="#00d7a0" />
            <stop offset="100%" stopColor="#00a2bb" />
          </linearGradient>

          <linearGradient id="symKUpperArmGrad" x1="0%" y1="100%" x2="100%" y2="0%">
            <stop offset="0%" stopColor="#00d890" />
            <stop offset="45%" stopColor="#00ffb4" />
            <stop offset="100%" stopColor="#3df67e" />
          </linearGradient>

          <linearGradient id="symKLowerArmGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#00e5ff" />
            <stop offset="50%" stopColor="#009be5" />
            <stop offset="100%" stopColor="#0066ee" />
          </linearGradient>

          <filter id="symKArmOverlapShadow" x="-30%" y="-30%" width="160%" height="160%">
            <feDropShadow dx="-6" dy="12" stdDeviation="9" floodColor="#000000" floodOpacity="0.7" />
          </filter>

          <filter id="symKNeonGlow" x="-15%" y="-15%" width="130%" height="130%">
            <feDropShadow dx="0" dy="0" stdDeviation="6" floodColor="#00ffb4" floodOpacity="0.3" />
          </filter>
        </defs>

        <g filter="url(#symKNeonGlow)">
          {/* Lower Arm (Cyan to Deep Azure) */}
          <path
            d="M 232 254 L 328 366 C 334 373 344 376 354 376 L 368 376 C 375 376 378 368 373 361 L 282 242 Z"
            fill="url(#symKLowerArmGrad)"
            opacity="0.98"
          />

          {/* Left Vertical Stem */}
          <rect x="144" y="136" width="64" height="240" rx="18" fill="url(#symKStemGrad)" />

          {/* Precision Glass Specular Highlight on Left Edge of Stem */}
          <rect x="148" y="142" width="5" height="228" rx="2.5" fill="#ffffff" opacity="0.35" />

          {/* Upper Arm (Neon Emerald with 3D Overlap Shadow) */}
          <g filter="url(#symKArmOverlapShadow)">
            <path
              d="M 200 274 L 334 142 C 342 136 352 136 364 136 L 368 136 C 375 136 378 144 373 151 L 244 286 C 236 294 224 296 212 292 L 202 288 C 197 286 196 279 200 274 Z"
              fill="url(#symKUpperArmGrad)"
            />
            {/* Gloss Edge Line */}
            <path
              d="M 218 260 L 358 141"
              stroke="#ffffff"
              strokeWidth="2.5"
              strokeLinecap="round"
              opacity="0.5"
            />
          </g>
        </g>
      </svg>
    );
  }

  return (
    <svg
      viewBox="0 0 512 512"
      width={dimension}
      height={dimension}
      className={className}
      style={{ display: "inline-block", verticalAlign: "middle", ...style }}
    >
      <defs>
        {/* Outer White Luminous Frame Glow */}
        <filter id="kvOuterBloom" x="-20%" y="-20%" width="140%" height="140%">
          <feDropShadow dx="0" dy="0" stdDeviation="14" floodColor="#ffffff" floodOpacity="0.45" />
        </filter>

        {/* Inner Dark Charcoal Tile Gradient */}
        <linearGradient id="kvTileGrad" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stopColor="#15181f" />
          <stop offset="100%" stopColor="#090a0d" />
        </linearGradient>

        {/* Stem Neon Emerald-Cyan Gradient */}
        <linearGradient id="kvStemGrad" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stopColor="#00f5ab" />
          <stop offset="50%" stopColor="#00d7a0" />
          <stop offset="100%" stopColor="#00a2bb" />
        </linearGradient>

        {/* Upper Diagonal Arm Gradient */}
        <linearGradient id="kvUpperArmGrad" x1="0%" y1="100%" x2="100%" y2="0%">
          <stop offset="0%" stopColor="#00d890" />
          <stop offset="45%" stopColor="#00ffb4" />
          <stop offset="100%" stopColor="#3df67e" />
        </linearGradient>

        {/* Lower Diagonal Arm Gradient */}
        <linearGradient id="kvLowerArmGrad" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#00e5ff" />
          <stop offset="50%" stopColor="#009be5" />
          <stop offset="100%" stopColor="#0066ee" />
        </linearGradient>

        {/* 3D Drop Shadow of Upper Arm onto Lower Arm */}
        <filter id="kvArmOverlapShadow" x="-30%" y="-30%" width="160%" height="160%">
          <feDropShadow dx="-7" dy="14" stdDeviation="11" floodColor="#000000" floodOpacity="0.75" />
        </filter>

        {/* Ambient Neon Bloom on the K Glyph */}
        <filter id="kvNeonGlow" x="-15%" y="-15%" width="130%" height="130%">
          <feDropShadow dx="0" dy="0" stdDeviation="7" floodColor="#00ffb4" floodOpacity="0.32" />
        </filter>
      </defs>

      {/* Outer White Luminous Frame (Squircle) */}
      <rect x="38" y="38" width="436" height="436" rx="120" fill="#ffffff" filter="url(#kvOuterBloom)" />

      {/* Inner Dark Charcoal Tile */}
      <rect x="74" y="74" width="364" height="364" rx="88" fill="url(#kvTileGrad)" />

      {/* Top Rim Specular Reflection */}
      <path
        d="M 164 75 L 348 75 C 400 75 435 110 435 162 L 435 178 C 430 118 395 83 340 83 L 172 83 C 117 83 82 118 77 178 L 77 162 C 77 110 112 75 164 75 Z"
        fill="#ffffff"
        opacity="0.09"
      />

      {/* === The Refined Geometric K Symbol === */}
      <g filter="url(#kvNeonGlow)">
        {/* 1. Lower Arm (Underneath Upper Arm, Deep Cyan to Electric Blue) */}
        <path
          d="M 232 254 L 328 366 C 334 373 344 376 354 376 L 368 376 C 375 376 378 368 373 361 L 282 242 Z"
          fill="url(#kvLowerArmGrad)"
          opacity="0.98"
        />

        {/* 2. Vertical Stem on Left (Centered baseline y=136..376) */}
        <rect x="144" y="136" width="64" height="240" rx="18" fill="url(#kvStemGrad)" />

        {/* Precision Bevel Specular Reflection on Stem */}
        <rect x="148" y="142" width="5" height="228" rx="2.5" fill="#ffffff" opacity="0.35" />

        {/* 3. Upper Arm (Vibrant Neon Emerald with 3D Overlap Shadow and Glass Edge) */}
        <g filter="url(#kvArmOverlapShadow)">
          <path
            d="M 200 274 L 334 142 C 342 136 352 136 364 136 L 368 136 C 375 136 378 144 373 151 L 244 286 C 236 294 224 296 212 292 L 202 288 C 197 286 196 279 200 274 Z"
            fill="url(#kvUpperArmGrad)"
          />
          {/* Subtle Specular Stroke on Top Leading Edge */}
          <path
            d="M 218 260 L 358 141"
            stroke="#ffffff"
            strokeWidth="2.5"
            strokeLinecap="round"
            opacity="0.5"
          />
        </g>
      </g>
    </svg>
  );
}
