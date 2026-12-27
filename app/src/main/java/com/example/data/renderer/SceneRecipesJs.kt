package com.example.data.renderer

/**
 * Pure, zero-CDN scene recipes (SVG + Canvas 2D interactive engines) for all 50
 * FormStudio ThemeManifest v3 themes. Shared identically by local HTML exports,
 * sandboxed WebView previews, and published Google Apps Script Index.html pages.
 */
internal object SceneRecipesJs {

    val javascript: String = """
function buildSceneStage(th, title, isRtl){
  const p = th.p, s = th.s, a = th.a, bg = th.bg, bg2 = th.bg2, bd = th.bd, tx = th.tx;
  const rc = th.rc || 'silent-gallery';
  const h = Number(th.hh || 150);
  const wrap = (inner, extraCls, ctrlHtml) =>
    '<div class="fs-scene fs-scene-' + esc(rc) + (extraCls ? ' ' + extraCls : '') + '" style="min-height:' + Math.min(h, 210) + 'px">' +
      inner + (ctrlHtml || '') +
    '</div>';

  // Interactive Canvas 2D stages (with safe controls & static fallback)
  if (rc === 'physics-sandbox') {
    return wrap('<canvas class="fs-canvas" data-recipe="physics-sandbox" role="img" aria-label="Physics sandbox"></canvas>', 'has-interactive',
      '<div class="fs-scene-ctrls"><button type="button" class="fs-mini-btn" data-act="toggle">' + (isRtl?'إيقاف':'Pause') + '</button><button type="button" class="fs-mini-btn" data-act="reset">' + (isRtl?'إعادة':'Reset') + '</button></div>');
  }
  if (rc === 'fluid-velocity-dye') {
    return wrap('<canvas class="fs-canvas" data-recipe="fluid-velocity-dye" role="img" aria-label="Fluid simulation"></canvas>', 'has-interactive',
      '<div class="fs-scene-ctrls"><button type="button" class="fs-mini-btn" data-act="toggle">' + (isRtl?'تجميد':'Freeze') + '</button><button type="button" class="fs-mini-btn" data-act="reset">' + (isRtl?'مسح':'Reset') + '</button></div>');
  }
  if (rc === 'product-turntable') {
    return wrap('<canvas class="fs-canvas" data-recipe="product-turntable" role="img" aria-label="Interactive 3D product stage"></canvas>', 'has-interactive',
      '<div class="fs-scene-ctrls"><button type="button" class="fs-mini-btn" data-act="reset">' + (isRtl?'إعادة الضبط':'Reset view') + '</button></div>');
  }
  if (rc === 'immersive-orbit') {
    return wrap('<canvas class="fs-canvas" data-recipe="immersive-orbit" aria-hidden="true"></canvas>', 'has-interactive',
      '<div class="fs-scene-ctrls"><button type="button" class="fs-mini-btn" data-act="toggle">' + (isRtl?'إيقاف الحركة':'Pause') + '</button><a href="#fsForm" class="fs-mini-btn">' + (isRtl?'تخطي للنموذج':'Skip to form') + '</a></div>');
  }
  if (rc === 'particle-constellation' || rc === 'deep-space-galaxy' || rc === 'smooth-metaballs') {
    return wrap('<canvas class="fs-canvas" data-recipe="' + esc(rc) + '" aria-hidden="true"></canvas>', '', '');
  }

  // Dedicated distinct CSS & SVG hero scenes for every remaining theme
  switch (rc) {
    case 'terminal-console':
      return '<div class="fs-chrome-bar"><span class="dot" style="background:#ef4444"></span><span class="dot" style="background:#f59e0b"></span><span class="dot" style="background:#22c55e"></span><span class="fs-chrome-title">~/formstudio --execute</span></div>';
    case 'pixel-window':
      return '<div class="fs-pixel-bar"><span>FORM.EXE [8-BIT]</span><span>▲ ✕</span></div>';
    case 'cyber-hud':
      return wrap('<svg viewBox="0 0 640 130" class="fs-svg" aria-hidden="true"><defs><pattern id="cyG" width="32" height="32" patternUnits="userSpaceOnUse"><path d="M32 0H0V32" fill="none" stroke="'+p+'" stroke-opacity="0.18" stroke-width="1"/></pattern></defs><rect width="640" height="130" fill="url(#cyG)"/><path d="M18 32L36 14H180M622 98L604 116H460" stroke="'+p+'" stroke-width="2" fill="none"/><path d="M520 22H618V42" stroke="'+s+'" stroke-width="2" fill="none"/><text x="28" y="82" fill="'+p+'" font-family="monospace" font-size="13" opacity="0.85">SYS.NODE // READY</text><rect x="28" y="94" width="120" height="4" fill="'+s+'" opacity="0.8"/></svg>', 'compact', '');
    case 'aurora-ribbons':
      return wrap('<svg viewBox="0 0 640 150" class="fs-svg" aria-hidden="true"><defs><filter id="auB"><feGaussianBlur stdDeviation="24"/></filter></defs><ellipse cx="170" cy="60" rx="180" ry="60" fill="'+p+'" opacity="0.45" filter="url(#auB)"/><ellipse cx="440" cy="80" rx="190" ry="65" fill="'+s+'" opacity="0.45" filter="url(#auB)"/><ellipse cx="340" cy="30" rx="140" ry="45" fill="'+a+'" opacity="0.35" filter="url(#auB)"/></svg>', '', '');
    case 'vaporwave-horizon':
      return wrap('<svg viewBox="0 0 640 150" class="fs-svg" aria-hidden="true"><defs><linearGradient id="vpSun" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="'+a+'"/><stop offset="100%" stop-color="'+p+'"/></linearGradient></defs><circle cx="320" cy="96" r="56" fill="url(#vpSun)"/><rect x="250" y="96" width="140" height="5" fill="'+bg+'"/><rect x="250" y="108" width="140" height="7" fill="'+bg+'"/><path d="M0 112H640" stroke="'+s+'" stroke-width="2"/><path d="M320 112L40 150M320 112L180 150M320 112L460 150M320 112L600 150M0 128H640M0 142H640" stroke="'+s+'" stroke-opacity="0.55" stroke-width="1"/></svg>', '', '');
    case 'synthwave-sun-grid':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><defs><linearGradient id="swSun" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="'+a+'"/><stop offset="100%" stop-color="'+p+'"/></linearGradient></defs><circle cx="320" cy="86" r="58" fill="url(#swSun)"/><g fill="'+bg+'"><rect x="250" y="76" width="140" height="3"/><rect x="250" y="86" width="140" height="4"/><rect x="250" y="97" width="140" height="6"/><rect x="250" y="110" width="140" height="8"/></g><path d="M0 95L90 60L170 95L250 72L330 95L420 68L510 95L580 58L640 95Z" fill="'+bg2+'"/><path d="M0 95H640" stroke="'+s+'" stroke-width="2"/><path d="M320 95L-40 155M320 95L120 155M320 95L260 155M320 95L380 155M320 95L520 155M320 95L680 155M0 110H640M0 126H640M0 144H640" stroke="'+p+'" stroke-width="1.2" opacity="0.7"/></svg>', '', '');
    case 'memphis-shapes':
      return wrap('<svg viewBox="0 0 640 110" class="fs-svg" aria-hidden="true"><circle cx="56" cy="36" r="18" fill="'+a+'" stroke="'+bd+'" stroke-width="2"/><polygon points="560,18 590,70 530,70" fill="'+s+'" stroke="'+bd+'" stroke-width="2"/><path d="M160 66L176 48L192 66L208 48L224 66" fill="none" stroke="'+p+'" stroke-width="4" stroke-linecap="round"/><rect x="405" y="24" width="26" height="26" transform="rotate(24 418 37)" fill="'+p+'" stroke="'+bd+'" stroke-width="2"/><circle cx="300" cy="30" r="6" fill="'+bd+'"/><circle cx="318" cy="48" r="4" fill="'+p+'"/></svg>', 'compact', '');
    case 'architect-blueprint':
      return wrap('<svg viewBox="0 0 640 130" class="fs-svg" aria-hidden="true"><defs><pattern id="bpG" width="20" height="20" patternUnits="userSpaceOnUse"><path d="M20 0H0V20" fill="none" stroke="'+bd+'" stroke-opacity="0.22" stroke-width="0.7"/></pattern></defs><rect width="640" height="130" fill="url(#bpG)"/><rect x="20" y="18" width="600" height="94" fill="none" stroke="'+a+'" stroke-width="1.2" stroke-dasharray="6 3"/><path d="M40 94H240M40 88V100M240 88V100" stroke="'+bd+'" stroke-width="1.2"/><text x="115" y="84" fill="'+a+'" font-family="monospace" font-size="11">200.0 mm</text><circle cx="530" cy="65" r="28" fill="none" stroke="'+a+'" stroke-width="1.2"/><path d="M490 65H570M530 25V105" stroke="'+bd+'" stroke-width="0.8"/></svg>', 'compact', '');
    case 'slate-chalkboard':
      return wrap('<svg viewBox="0 0 640 96" class="fs-svg" aria-hidden="true"><path d="M40 66 Q180 54 320 68 T600 60" fill="none" stroke="'+p+'" stroke-width="2.5" stroke-dasharray="10 6" opacity="0.85"/><circle cx="80" cy="32" r="14" fill="none" stroke="'+tx+'" stroke-width="1.6" stroke-dasharray="4 3" opacity="0.65"/><path d="M530 24L570 46M570 24L530 46" stroke="'+p+'" stroke-width="2" opacity="0.6"/></svg>', 'compact', '');
    case 'sketch-notebook':
      return wrap('<svg viewBox="0 0 640 96" class="fs-svg" aria-hidden="true"><path d="M24 72 Q150 64 290 74 T616 66" fill="none" stroke="'+s+'" stroke-width="3" stroke-linecap="round"/><path d="M540 24 C560 12 585 38 565 50 C548 58 532 34 552 28" fill="none" stroke="'+p+'" stroke-width="2"/><circle cx="54" cy="36" r="10" fill="none" stroke="'+bd+'" stroke-width="1.6" stroke-dasharray="5 3"/></svg>', 'compact', '');
    case 'art-deco-sunburst':
      return wrap('<svg viewBox="0 0 640 125" class="fs-svg" aria-hidden="true"><g stroke="'+p+'" stroke-width="1" opacity="0.7"><path d="M320 120L320 10M320 120L240 14M320 120L400 14M320 120L160 30M320 120L480 30M320 120L80 58M320 120L560 58"/></g><path d="M220 120A100 100 0 0 1 420 120" fill="none" stroke="'+p+'" stroke-width="2"/><path d="M255 120A65 65 0 0 1 385 120" fill="none" stroke="'+p+'" stroke-width="1.5"/><rect x="18" y="16" width="604" height="94" fill="none" stroke="'+p+'" stroke-width="1"/></svg>', 'compact', '');
    case 'isometric-platform':
      return wrap('<svg viewBox="0 0 640 160" class="fs-svg" aria-hidden="true"><g transform="translate(320,88)"><polygon points="0,-54 96,0 0,54 -96,0" fill="'+s+'" opacity="0.9"/><polygon points="-96,0 0,54 0,72 -96,18" fill="'+p+'"/><polygon points="96,0 0,54 0,72 96,18" fill="'+tx+'" opacity="0.75"/><g transform="translate(-26,-24)"><polygon points="0,-24 34,-4 0,16 -34,-4" fill="#FFFFFF" opacity="0.92"/><polygon points="-34,-4 0,16 0,44 -34,24" fill="'+p+'"/><polygon points="34,-4 0,16 0,44 34,24" fill="'+a+'" opacity="0.8"/></g><g transform="translate(34,-10)"><polygon points="0,-16 24,-2 0,12 -24,-2" fill="#FFFFFF" opacity="0.85"/><polygon points="-24,-2 0,12 0,32 -24,18" fill="'+s+'"/><polygon points="24,-2 0,12 0,32 24,18" fill="'+tx+'" opacity="0.6"/></g></g></svg>', '', '');
    case 'low-poly-facets':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><polygon points="0,155 110,48 220,155" fill="'+p+'" opacity="0.45"/><polygon points="110,48 240,22 220,155" fill="'+bg2+'"/><polygon points="240,22 360,118 220,155" fill="'+p+'" opacity="0.7"/><polygon points="240,22 410,18 360,118" fill="'+s+'" opacity="0.55"/><polygon points="410,18 520,76 360,118" fill="'+p+'" opacity="0.35"/><polygon points="520,76 640,34 640,155" fill="'+s+'" opacity="0.4"/><polygon points="360,118 520,76 640,155 220,155" fill="'+bg2+'" opacity="0.85"/></svg>', '', '');
    case 'clay-studio-spheres':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><defs><radialGradient id="cl1" cx="35%" cy="30%"><stop offset="0%" stop-color="#fff" stop-opacity="0.75"/><stop offset="65%" stop-color="'+p+'"/><stop offset="100%" stop-color="#8C372A"/></radialGradient><radialGradient id="cl2" cx="35%" cy="30%"><stop offset="0%" stop-color="#fff" stop-opacity="0.75"/><stop offset="65%" stop-color="'+s+'"/><stop offset="100%" stop-color="#6070A6"/></radialGradient></defs><ellipse cx="220" cy="132" rx="52" ry="10" fill="#000" opacity="0.12"/><ellipse cx="420" cy="134" rx="44" ry="9" fill="#000" opacity="0.12"/><circle cx="220" cy="84" r="48" fill="url(#cl1)"/><circle cx="420" cy="96" r="36" fill="url(#cl2)"/><rect x="295" y="64" width="60" height="60" rx="20" fill="'+a+'" transform="rotate(-12 325 94)"/></svg>', '', '');
    case 'glass-prism-3d':
      return wrap('<svg viewBox="0 0 640 160" class="fs-svg" aria-hidden="true"><defs><linearGradient id="gp1" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="'+a+'" stop-opacity="0.75"/><stop offset="50%" stop-color="'+p+'" stop-opacity="0.28"/><stop offset="100%" stop-color="'+s+'" stop-opacity="0.6"/></linearGradient></defs><polygon points="320,18 418,128 222,128" fill="url(#gp1)" stroke="'+a+'" stroke-width="2"/><polygon points="320,18 320,128 418,128" fill="#ffffff" opacity="0.14"/><path d="M100 100L256 76M382 88L560 112" stroke="'+a+'" stroke-width="2" opacity="0.45"/></svg>', '', '');
    case 'liquid-chrome-ribbon':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><defs><linearGradient id="lm1" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#F4F7FA"/><stop offset="28%" stop-color="#374151"/><stop offset="52%" stop-color="#E5E7EB"/><stop offset="78%" stop-color="#1F2937"/><stop offset="100%" stop-color="#D8DCE3"/></linearGradient></defs><path d="M60 105 C140 20, 260 140, 340 65 C420 -5, 500 130, 580 55" fill="none" stroke="url(#lm1)" stroke-width="34" stroke-linecap="round"/><path d="M60 105 C140 20, 260 140, 340 65 C420 -5, 500 130, 580 55" fill="none" stroke="#FFFFFF" stroke-width="2" opacity="0.55"/></svg>', '', '');
    case 'voxel-island':
      return wrap('<svg viewBox="0 0 640 160" class="fs-svg" aria-hidden="true"><g transform="translate(320,96)">'+[-2,-1,0,1,2].map(i=>{const x=i*28,y=Math.abs(i)*12;return '<polygon points="'+x+','+(y-20)+' '+(x+24)+','+(y-6)+' '+x+','+(y+8)+' '+(x-24)+','+(y-6)+'" fill="#76B86A" stroke="'+bd+'" stroke-width="1"/><polygon points="'+(x-24)+','+(y-6)+' '+x+','+(y+8)+' '+x+','+(y+32)+' '+(x-24)+','+(y+18)+'" fill="#8A6447" stroke="'+bd+'" stroke-width="1"/><polygon points="'+(x+24)+','+(y-6)+' '+x+','+(y+8)+' '+x+','+(y+32)+' '+(x+24)+','+(y+18)+'" fill="#5B422F" stroke="'+bd+'" stroke-width="1"/>';}).join('')+'<polygon points="0,-54 24,-40 0,-26 -24,-40" fill="#A3D977" stroke="'+bd+'" stroke-width="1"/><polygon points="-24,-40 0,-26 0,-6 -24,-20" fill="'+p+'" stroke="'+bd+'" stroke-width="1"/><polygon points="24,-40 0,-26 0,-6 24,-20" fill="#2A5837" stroke="'+bd+'" stroke-width="1"/></g></svg>', '', '');
    case 'inflated-vinyl':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><defs><radialGradient id="inf1" cx="32%" cy="28%"><stop offset="0%" stop-color="#FFFFFF" stop-opacity="0.9"/><stop offset="40%" stop-color="'+p+'"/><stop offset="100%" stop-color="#7A1351"/></radialGradient><radialGradient id="inf2" cx="32%" cy="28%"><stop offset="0%" stop-color="#FFFFFF" stop-opacity="0.88"/><stop offset="45%" stop-color="'+a+'"/><stop offset="100%" stop-color="#1E7B94"/></radialGradient></defs><circle cx="240" cy="78" r="52" fill="url(#inf1)"/><ellipse cx="222" cy="54" rx="16" ry="9" fill="#FFF" opacity="0.65" transform="rotate(-24 222 54)"/><rect x="330" y="34" width="110" height="84" rx="42" fill="url(#inf2)"/><ellipse cx="366" cy="56" rx="22" ry="8" fill="#FFF" opacity="0.6"/></svg>', '', '');
    case 'geodesic-wireframe':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><g transform="translate(320,78)" fill="none" stroke="'+p+'" stroke-width="1.2"><polygon points="0,-58 54,-24 44,44 -44,44 -54,-24"/><polygon points="0,-58 24,-8 0,58 -24,-8"/><path d="M-54,-24L24,-8L44,44M54,-24L-24,-8L-44,44M-54,-24L54,-24M-24,-8L24,-8"/><circle cx="0" cy="-58" r="3.5" fill="'+p+'"/><circle cx="54" cy="-24" r="3.5" fill="'+p+'"/><circle cx="-54" cy="-24" r="3.5" fill="'+p+'"/><circle cx="0" cy="58" r="3.5" fill="'+p+'"/><circle cx="24" cy="-8" r="2.5" fill="'+a+'"/><circle cx="-24" cy="-8" r="2.5" fill="'+a+'"/></g></svg>', '', '');
    case 'paper-cut-layers':
      return wrap('<svg viewBox="0 0 640 150" class="fs-svg" aria-hidden="true"><defs><filter id="pcSh"><feDropShadow dx="0" dy="4" stdDeviation="4" flood-opacity="0.18"/></filter></defs><path d="M0 150V85Q160 35 320 75T640 55V150Z" fill="'+s+'" filter="url(#pcSh)"/><path d="M0 150V108Q190 60 380 100T640 82V150Z" fill="'+a+'" filter="url(#pcSh)"/><path d="M0 150V128Q160 98 320 124T640 110V150Z" fill="'+bg+'" filter="url(#pcSh)"/></svg>', '', '');
    case 'origami-fold':
      return wrap('<svg viewBox="0 0 640 150" class="fs-svg" aria-hidden="true"><g transform="translate(320,80)"><polygon points="0,-58 -96,26 -10,10" fill="'+p+'"/><polygon points="0,-58 96,26 10,10" fill="'+s+'"/><polygon points="-10,10 10,10 0,-58" fill="'+a+'"/><polygon points="-96,26 0,56 -10,10" fill="#B82929"/><polygon points="96,26 0,56 10,10" fill="#234563"/></g></svg>', '', '');
    case 'toon-cel-hero':
      return wrap('<svg viewBox="0 0 640 150" class="fs-svg" aria-hidden="true"><circle cx="230" cy="78" r="46" fill="'+a+'" stroke="'+bd+'" stroke-width="3.5"/><path d="M196 96A42 42 0 0 0 264 60" fill="'+p+'" opacity="0.35"/><circle cx="215" cy="64" r="9" fill="#FFFFFF" opacity="0.9"/><rect x="330" y="38" width="110" height="80" rx="18" fill="'+s+'" stroke="'+bd+'" stroke-width="3.5"/><path d="M352 62H418M352 82H398" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round"/></svg>', '', '');
    case 'cinematic-bokeh':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><defs><radialGradient id="bk1" cx="50%" cy="50%"><stop offset="0%" stop-color="'+a+'" stop-opacity="0.55"/><stop offset="100%" stop-color="'+a+'" stop-opacity="0"/></radialGradient></defs><circle cx="130" cy="52" r="68" fill="url(#bk1)"/><circle cx="500" cy="70" r="85" fill="url(#bk1)"/><circle cx="310" cy="40" r="46" fill="'+p+'" opacity="0.45"/><path d="M0 155V115Q220 92 420 120T640 96V155Z" fill="#0B1117"/></svg>', '', '');
    case 'floating-solids':
      return wrap('<svg viewBox="0 0 640 150" class="fs-svg" aria-hidden="true"><circle cx="120" cy="56" r="24" fill="'+p+'" opacity="0.88"/><ellipse cx="120" cy="112" rx="18" ry="4" fill="#000" opacity="0.1"/><rect x="215" y="42" width="38" height="38" rx="10" transform="rotate(18 234 61)" fill="'+s+'" opacity="0.9"/><circle cx="360" cy="64" r="30" fill="none" stroke="'+a+'" stroke-width="10"/><polygon points="480,30 518,90 442,90" fill="'+p+'" opacity="0.72"/><rect x="545" y="54" width="44" height="24" rx="12" fill="'+s+'" opacity="0.85"/></svg>', '', '');
    case 'exploded-assembly':
      return wrap('<svg viewBox="0 0 640 155" class="fs-svg" aria-hidden="true"><g stroke="'+s+'" stroke-dasharray="4 3" stroke-width="1.2"><line x1="210" y1="78" x2="430" y2="78"/><line x1="320" y1="24" x2="320" y2="132"/></g><rect x="170" y="52" width="36" height="52" rx="4" fill="'+p+'"/><rect x="280" y="42" width="80" height="72" rx="6" fill="'+tx+'" opacity="0.85"/><rect x="434" y="58" width="30" height="40" rx="4" fill="'+s+'"/><text x="150" y="38" fill="'+tx+'" font-family="monospace" font-size="11">CAP-01</text><text x="292" y="24" fill="'+tx+'" font-family="monospace" font-size="11">CORE-02</text><text x="424" y="42" fill="'+tx+'" font-family="monospace" font-size="11">SEAL-03</text></svg>', '', '');
    case 'scroll-chapters':
      return wrap('<div class="fs-chapters"><span>01 • ' + (isRtl?'مقدمة':'Intro') + '</span><span>02 • ' + (isRtl?'التفاصيل':'Details') + '</span><span>03 • ' + (isRtl?'الإرسال':'Submit') + '</span></div>', 'compact', '');
    case 'isometric-room':
      return wrap('<svg viewBox="0 0 640 165" class="fs-svg" aria-hidden="true"><g transform="translate(320,98)"><polygon points="0,-62 110,-6 0,50 -110,-6" fill="#D5C8B3"/><polygon points="-110,-6 0,-62 0,-112 -110,-56" fill="#E8E0D2" stroke="#C4B69F"/><polygon points="110,-6 0,-62 0,-112 110,-56" fill="#DCD2C0" stroke="#C4B69F"/><rect x="-66" y="-44" width="34" height="24" fill="'+s+'" opacity="0.75"/><polygon points="-30,-8 10,12 -12,24 -52,4" fill="'+p+'"/><circle cx="48" cy="-16" r="14" fill="#52827A"/><rect x="44" y="-2" width="8" height="16" fill="#9E5C45"/></g></svg>', '', '');
    case 'faceted-crystal':
      return wrap('<svg viewBox="0 0 640 160" class="fs-svg" aria-hidden="true"><polygon points="320,14 368,62 346,144 294,144 272,62" fill="'+p+'" opacity="0.75" stroke="'+a+'" stroke-width="1.5"/><polygon points="320,14 368,62 320,86 272,62" fill="'+a+'" opacity="0.45"/><polygon points="240,68 278,94 268,144 226,136" fill="'+s+'" opacity="0.7" stroke="'+a+'" stroke-width="1"/><polygon points="402,60 426,132 372,144 368,90" fill="'+s+'" opacity="0.55" stroke="'+a+'" stroke-width="1"/></svg>', '', '');
    case 'retro-ps1-dither':
      return wrap('<svg viewBox="0 0 640 130" class="fs-svg" aria-hidden="true"><defs><pattern id="psD" width="6" height="6" patternUnits="userSpaceOnUse"><rect width="2" height="2" fill="'+p+'" opacity="0.22"/><rect x="3" y="3" width="2" height="2" fill="'+s+'" opacity="0.18"/></pattern></defs><rect width="640" height="130" fill="url(#psD)"/><rect x="24" y="22" width="592" height="86" fill="none" stroke="'+bd+'" stroke-width="2"/><text x="42" y="54" fill="'+tx+'" font-family="monospace" font-size="14">MEMORY CARD // SLOT 1</text><rect x="42" y="70" width="180" height="18" fill="'+p+'" opacity="0.85"/><text x="50" y="83" fill="'+bg+'" font-family="monospace" font-size="11">▶ START FORM</text></svg>', 'compact', '');
    case 'y2k-chrome-capsule':
      return wrap('<div class="fs-y2k-strip"><span class="fs-pill">✦ 2000 EDITION</span><span class="fs-pill">CHROME UI</span><span class="fs-pill">V3.0</span></div>', 'compact', '');
    case 'holo-foil-sweep':
      return wrap('<div class="fs-holo-band"></div>', 'compact', '');
    case 'frosted-polymer':
      return wrap('<div class="fs-polymer-band"></div>', 'compact', '');
    case 'bento-modules':
      return wrap('<div class="fs-bento-mini"><div class="b1"></div><div class="b2"></div><div class="b3"></div></div>', 'compact', '');
    case 'swiss-rule-grid':
      return wrap('<div class="fs-swiss-head"><span>01</span><div class="rule"></div><span>FORMSTUDIO</span></div>', 'compact', '');
    case 'magazine-spread':
      return wrap('<div class="fs-mag-head"><span>ISSUE 03 • EDITION</span><div class="rule"></div></div>', 'compact', '');
    case 'parallax-layers':
      return wrap('<div class="fs-parallax-stage"><div class="pl l1"></div><div class="pl l2"></div><div class="pl l3"></div></div>', 'compact', '');
    case 'extruded-title-3d':
      return '';
    case 'frosted-panels':
      return wrap('<div class="fs-glass-orbs"><span class="orb o1"></span><span class="orb o2"></span></div>', 'compact', '');
    case 'pastel-clay-blobs':
      return wrap('<div class="fs-clay-blobs"><span class="cb c1"></span><span class="cb c2"></span></div>', 'compact', '');
    case 'poster-brutal':
      return wrap('<div class="fs-brutal-ribbon">★ FORM / 2026 ★</div>', 'compact', '');
    default:
      return '';
  }
}

function mountInteractiveScenes(app, th, reduceMotion, qualityTier){
  const canvases = Array.from(app.querySelectorAll('canvas.fs-canvas'));
  if (!canvases.length) return;
  const maxDpr = qualityTier==='HIGH' ? 2 : (qualityTier==='LOW' ? 1 : (qualityTier==='MEDIUM' ? 1.25 : 1.5));
  const liveAllowed = !reduceMotion && qualityTier !== 'LOW';
  const cleanups = [];
  if (window.__fsCleanup) { try { window.__fsCleanup(); } catch(_){} }

  canvases.forEach(canvas => {
    const recipe = canvas.dataset.recipe;
    const host = canvas.closest('.fs-scene');
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let dpr = Math.min(window.devicePixelRatio || 1, maxDpr);
    let w = 0, h = 0, paused = !liveAllowed, raf = 0;

    function resize(){
      const r = canvas.getBoundingClientRect();
      w = Math.max(240, Math.round(r.width || 320));
      h = Math.max(150, Math.round(r.height || 180));
      canvas.width = w * dpr; canvas.height = h * dpr;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }
    resize();

    let state = null;
    function init(){
      if (recipe === 'physics-sandbox') {
        const colors = [th.p, th.s, th.a, '#F59E0B', '#10B981'];
        state = { drag: null, balls: Array.from({length:6},(_,i)=>({ x:60+i*(w-120)/5, y:30+(i%2)*24, vx:(i%2?1.2:-1.2), vy:0, r:13+(i%3)*3, c:colors[i%colors.length] })) };
      } else if (recipe === 'fluid-velocity-dye') {
        state = { blobs: Array.from({length:14},(_,i)=>({ x:(w/14)*i+15, y:h*0.5+Math.sin(i)*35, vx:0.6, vy:Math.cos(i)*0.4, r:36+(i%3)*18, c:i%2?th.p:th.s })) };
      } else if (recipe === 'product-turntable') {
        state = { ax: 0.45, ay: 0.65, drag: null, zoom: 1 };
      } else if (recipe === 'immersive-orbit') {
        state = { t: 0 };
      } else if (recipe === 'particle-constellation' || recipe === 'deep-space-galaxy') {
        const cnt = recipe==='deep-space-galaxy' ? 65 : 36;
        state = { pts: Array.from({length:cnt},(_,i)=>({ x:((i*73)%100)/100*w, y:((i*41)%100)/100*h, vx:(((i*17)%10)-5)*0.08, vy:(((i*23)%10)-5)*0.08, r:1.2+(i%3)*0.9 })), t:0 };
      } else if (recipe === 'smooth-metaballs') {
        state = { t: 0 };
      }
    }
    init();

    function drawFrame(){
      ctx.clearRect(0, 0, w, h);
      if (recipe === 'physics-sandbox') {
        ctx.fillStyle = th.bg2; ctx.fillRect(0,0,w,h);
        ctx.fillStyle = th.bd; ctx.fillRect(0,h-6,w,6);
        state.balls.forEach(b=>{
          if (!paused && state.drag !== b) {
            b.vy += 0.32; b.x += b.vx; b.y += b.vy;
            if (b.x - b.r < 0){ b.x = b.r; b.vx *= -0.78; }
            if (b.x + b.r > w){ b.x = w - b.r; b.vx *= -0.78; }
            if (b.y + b.r > h-6){ b.y = h-6-b.r; b.vy *= -0.72; b.vx *= 0.985; }
            if (b.y - b.r < 0){ b.y = b.r; b.vy *= -0.7; }
          }
          ctx.beginPath(); ctx.arc(b.x, b.y, b.r, 0, Math.PI*2); ctx.fillStyle = b.c; ctx.fill();
          ctx.beginPath(); ctx.arc(b.x - b.r*0.3, b.y - b.r*0.3, b.r*0.25, 0, Math.PI*2); ctx.fillStyle = 'rgba(255,255,255,0.45)'; ctx.fill();
        });
      } else if (recipe === 'fluid-velocity-dye') {
        ctx.fillStyle = th.bg; ctx.fillRect(0,0,w,h);
        ctx.globalCompositeOperation = 'screen';
        state.blobs.forEach(b=>{
          if (!paused) { b.x = (b.x + b.vx + w) % w; b.y = (b.y + b.vy + h) % h; b.vx *= 0.99; b.vy *= 0.99; if (Math.abs(b.vx)<0.35) b.vx += (Math.random()-0.5)*0.25; if (Math.abs(b.vy)<0.3) b.vy += (Math.random()-0.5)*0.2; }
          const g = ctx.createRadialGradient(b.x,b.y,2,b.x,b.y,b.r);
          g.addColorStop(0, b.c); g.addColorStop(1, 'transparent');
          ctx.fillStyle = g; ctx.beginPath(); ctx.arc(b.x,b.y,b.r,0,Math.PI*2); ctx.fill();
        });
        ctx.globalCompositeOperation = 'source-over';
      } else if (recipe === 'product-turntable') {
        ctx.fillStyle = th.bg2; ctx.fillRect(0,0,w,h);
        if (!paused && !state.drag) state.ay += 0.012;
        const pts = [[-1,-1,-1],[1,-1,-1],[1,1,-1],[-1,1,-1],[-1,-1,1],[1,-1,1],[1,1,1],[-1,1,1]];
        const edges = [[0,1],[1,2],[2,3],[3,0],[4,5],[5,6],[6,7],[7,4],[0,4],[1,5],[2,6],[3,7]];
        const proj = pts.map(([x,y,z])=>{
          const cy=Math.cos(state.ay), sy=Math.sin(state.ay), cx=Math.cos(state.ax), sx=Math.sin(state.ax);
          const x1 = x*cy - z*sy, z1 = x*sy + z*cy;
          const y2 = y*cx - z1*sx, z2 = y*sx + z1*cx + 4;
          const f = 140 * state.zoom / z2;
          return [w/2 + x1*f, h/2 + y2*f];
        });
        ctx.strokeStyle = th.s; ctx.lineWidth = 2.2;
        edges.forEach(([i,j])=>{ ctx.beginPath(); ctx.moveTo(proj[i][0],proj[i][1]); ctx.lineTo(proj[j][0],proj[j][1]); ctx.stroke(); });
        proj.forEach(([px,py])=>{ ctx.beginPath(); ctx.arc(px,py,3.5,0,Math.PI*2); ctx.fillStyle=th.p; ctx.fill(); });
      } else if (recipe === 'immersive-orbit') {
        if (!paused) state.t += 0.018;
        ctx.fillStyle = th.bg; ctx.fillRect(0,0,w,h);
        for (let r=0; r<3; r++) {
          ctx.save(); ctx.translate(w/2, h/2); ctx.rotate(state.t*(r%2?0.7:-0.5)+r);
          ctx.strokeStyle = r===0 ? th.a : th.p; ctx.globalAlpha = 0.65 - r*0.14; ctx.lineWidth = 1.6;
          ctx.beginPath(); ctx.ellipse(0,0,46+r*26,20+r*10,0,0,Math.PI*2); ctx.stroke(); ctx.restore();
        }
        ctx.beginPath(); ctx.arc(w/2,h/2,16,0,Math.PI*2); ctx.fillStyle = th.a; ctx.fill();
      } else if (recipe === 'particle-constellation') {
        ctx.fillStyle = th.bg; ctx.fillRect(0,0,w,h);
        state.pts.forEach(pt=>{
          if (!paused){ pt.x = (pt.x+pt.vx+w)%w; pt.y = (pt.y+pt.vy+h)%h; }
          ctx.beginPath(); ctx.arc(pt.x,pt.y,pt.r,0,Math.PI*2); ctx.fillStyle=th.p; ctx.fill();
        });
        ctx.strokeStyle = th.s; ctx.lineWidth = 0.7;
        for (let i=0;i<state.pts.length;i++) for (let j=i+1;j<state.pts.length;j++){
          const dx=state.pts[i].x-state.pts[j].x, dy=state.pts[i].y-state.pts[j].y, d=dx*dx+dy*dy;
          if (d<3600){ ctx.globalAlpha = 0.35*(1-d/3600); ctx.beginPath(); ctx.moveTo(state.pts[i].x,state.pts[i].y); ctx.lineTo(state.pts[j].x,state.pts[j].y); ctx.stroke(); }
        }
        ctx.globalAlpha = 1;
      } else if (recipe === 'deep-space-galaxy') {
        ctx.fillStyle = th.bg; ctx.fillRect(0,0,w,h);
        state.t += paused ? 0 : 0.01;
        state.pts.forEach((pt,i)=>{ ctx.globalAlpha = 0.45 + 0.45*Math.sin(state.t+i); ctx.fillStyle = '#E6D8FF'; ctx.fillRect(pt.x,pt.y,pt.r,pt.r); });
        ctx.globalAlpha = 1;
        ctx.save(); ctx.translate(w*0.5, h*0.52);
        const pg = ctx.createRadialGradient(-12,-12,4,0,0,34); pg.addColorStop(0,th.p); pg.addColorStop(1,'#1D1440');
        ctx.beginPath(); ctx.arc(0,0,32,0,Math.PI*2); ctx.fillStyle=pg; ctx.fill();
        ctx.rotate(-0.28); ctx.strokeStyle=th.s; ctx.lineWidth=4; ctx.globalAlpha=0.72;
        ctx.beginPath(); ctx.ellipse(0,0,58,12,0,0,Math.PI*2); ctx.stroke(); ctx.restore();
      } else if (recipe === 'smooth-metaballs') {
        if (!paused) state.t += 0.02;
        ctx.fillStyle = th.bg; ctx.fillRect(0,0,w,h);
        ctx.globalCompositeOperation = 'screen';
        for (let i=0;i<4;i++){
          const bx = w/2 + Math.cos(state.t*(0.8+i*0.2)+i*1.6)*(w*0.18);
          const by = h/2 + Math.sin(state.t*(0.6+i*0.25)+i)*(h*0.18);
          const g = ctx.createRadialGradient(bx,by,8,bx,by,56);
          g.addColorStop(0, i%2?th.p:th.s); g.addColorStop(1,'transparent');
          ctx.fillStyle = g; ctx.beginPath(); ctx.arc(bx,by,56,0,Math.PI*2); ctx.fill();
        }
        ctx.globalCompositeOperation = 'source-over';
      }
    }

    function loop(){
      drawFrame();
      if (!paused && !document.hidden) raf = requestAnimationFrame(loop);
    }
    drawFrame();
    if (!paused) raf = requestAnimationFrame(loop);

    // Interactive pointer handlers for physics, fluid, and turntable
    if (recipe === 'physics-sandbox') {
      const getPos = e => { const r = canvas.getBoundingClientRect(); return { x: (e.clientX - r.left), y: (e.clientY - r.top) }; };
      canvas.addEventListener('pointerdown', e=>{
        const pt = getPos(e);
        state.drag = state.balls.find(b => Math.hypot(b.x-pt.x, b.y-pt.y) <= b.r+10) || null;
      });
      canvas.addEventListener('pointermove', e=>{
        if (!state.drag) return;
        const pt = getPos(e);
        state.drag.vx = (pt.x - state.drag.x)*0.4; state.drag.vy = (pt.y - state.drag.y)*0.4;
        state.drag.x = pt.x; state.drag.y = pt.y;
      });
      window.addEventListener('pointerup', ()=>{ state.drag = null; });
    } else if (recipe === 'fluid-velocity-dye') {
      canvas.addEventListener('pointermove', e=>{
        const r = canvas.getBoundingClientRect();
        const px = e.clientX - r.left, py = e.clientY - r.top;
        const target = state.blobs[Math.floor(Math.random()*state.blobs.length)];
        target.x = px; target.y = py; target.vx = (Math.random()-0.5)*3; target.vy = (Math.random()-0.5)*3;
      });
    } else if (recipe === 'product-turntable') {
      canvas.addEventListener('pointerdown', e=>{ state.drag = { x: e.clientX, y: e.clientY }; });
      window.addEventListener('pointermove', e=>{
        if (!state.drag) return;
        state.ay += (e.clientX - state.drag.x)*0.01;
        state.ax += (e.clientY - state.drag.y)*0.01;
        state.drag = { x: e.clientX, y: e.clientY };
        if (paused) drawFrame();
      });
      window.addEventListener('pointerup', ()=>{ state.drag = null; });
    }

    host?.querySelectorAll('.fs-mini-btn[data-act]').forEach(btn=>{
      btn.addEventListener('click', ()=>{
        const act = btn.dataset.act;
        if (act === 'toggle') { paused = !paused; btn.textContent = paused ? 'تشغيل' : 'إيقاف'; if (!paused) raf = requestAnimationFrame(loop); }
        if (act === 'reset') { init(); drawFrame(); }
      });
    });

    const onVis = ()=>{ if (document.hidden) cancelAnimationFrame(raf); else if (!paused) raf = requestAnimationFrame(loop); };
    document.addEventListener('visibilitychange', onVis);
    cleanups.push(()=>{ cancelAnimationFrame(raf); document.removeEventListener('visibilitychange', onVis); });
  });
  window.__fsCleanup = ()=>cleanups.forEach(fn=>fn());
}
    """.trimIndent()
}
