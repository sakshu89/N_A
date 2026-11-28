/*
 * N_A holographic companion — real-time WebGL avatar.
 * Self-contained, no external assets beyond three.min.js.
 * Provides window.A_N_Avatar with setState/setVoiceLevel/setQuality/dispose.
 *
 * Character identity (face, hair, proportions, coat) is built once and never
 * changes between states. Only shaders, particles and rigs animate.
 */
(function () {
  'use strict';
  try {

  var THREE_NS = window.THREE;
  if (!THREE_NS) { console.error('[A_N avatar] three.js missing'); return; }

  var stage = document.getElementById('stage');
  if (!stage) return;

  // ---------------------------------------------------------------------
  // Quality tiers — graceful scaling for weaker devices
  // ---------------------------------------------------------------------
  var TIERS = {
    low:    { particles: 1400, dust: 90,  rings: 2, pixel: 1.0,  aa: false, seg: 8 },
    medium: { particles: 3800, dust: 220, rings: 3, pixel: 1.25, aa: false, seg: 12 },
    high:   { particles: 8000, dust: 450, rings: 4, pixel: 1.5,  aa: true,  seg: 16 }
  };

  function guessTier() {
    var cores = navigator.hardwareConcurrency || 4;
    var mem = navigator.deviceMemory || 4;
    if (cores <= 3 || mem <= 2) return 'low';
    if (cores <= 6 || mem <= 4) return 'medium';
    return 'high';
  }

  var qualityName = guessTier();
  var quality = TIERS[qualityName];
  var qualityLocked = false;

  // ---------------------------------------------------------------------
  // Renderer / scene / camera
  // ---------------------------------------------------------------------
  var renderer;
  try {
    renderer = new THREE_NS.WebGLRenderer({ antialias: quality.aa, alpha: true, powerPreference: 'high-performance' });
  } catch (e) {
    // Fall back to a minimal renderer rather than leaving a blank screen.
    renderer = new THREE_NS.WebGLRenderer({ antialias: false, alpha: true });
  }
  renderer.setClearColor(0x000000, 0);
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, quality.pixel));
  renderer.setSize(stage.clientWidth || 400, stage.clientHeight || 700);
  renderer.outputColorSpace = THREE_NS.SRGBColorSpace;
  renderer.toneMapping = THREE_NS.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.25;
  stage.appendChild(renderer.domElement);

  var scene = new THREE_NS.Scene();
  var camera = new THREE_NS.PerspectiveCamera(38, (stage.clientWidth || 400) / (stage.clientHeight || 700), 0.1, 100);
  camera.position.set(0, 1.62, 6.0);
  camera.lookAt(0, 1.55, 0);

  scene.add(new THREE_NS.AmbientLight(0x2a6cff, 0.7));
  var key = new THREE_NS.PointLight(0x49d8ff, 2.2, 18); key.position.set(-2.4, 3.2, 3.5); scene.add(key);
  var rim = new THREE_NS.PointLight(0x1b64ff, 3.0, 18); rim.position.set(2.6, 2.4, -2.4); scene.add(rim);
  var under = new THREE_NS.PointLight(0x00b7ff, 1.6, 10); under.position.set(0, 0.1, 1.6); scene.add(under);

  var root = new THREE_NS.Group();
  scene.add(root);

  // ---------------------------------------------------------------------
  // Shared holographic shader (fresnel + scan lines + circuit shimmer)
  // ---------------------------------------------------------------------
  function holoMaterial(color, opacity, intensity) {
    return new THREE_NS.ShaderMaterial({
      uniforms: {
        uTime:      { value: 0 },
        uColor:     { value: new THREE_NS.Color(color) },
        uOpacity:   { value: opacity },
        uIntensity: { value: intensity || 1.0 }
      },
      vertexShader: [
        'varying vec3 vN;',
        'varying vec3 vW;',
        'varying vec2 vU;',
        'void main(){',
        '  vec4 wp = modelMatrix * vec4(position,1.0);',
        '  vW = wp.xyz;',
        '  vN = normalize(mat3(modelMatrix) * normal);',
        '  vU = uv;',
        '  gl_Position = projectionMatrix * viewMatrix * wp;',
        '}'
      ].join('\n'),
      fragmentShader: [
        'uniform float uTime;',
        'uniform vec3 uColor;',
        'uniform float uOpacity;',
        'uniform float uIntensity;',
        'varying vec3 vN;',
        'varying vec3 vW;',
        'varying vec2 vU;',
        'void main(){',
        '  vec3 V = normalize(cameraPosition - vW);',
        '  float fres = pow(1.0 - abs(dot(normalize(vN), V)), 2.1);',
        '  float scan = 0.5 + 0.5 * sin(vW.y * 155.0 - uTime * 4.5);',
        '  float grid = smoothstep(0.92, 0.99, fract(vU.x * 22.0 + vU.y * 9.0));',
        '  float glow = 0.28 + fres * 1.55 + scan * 0.14 + grid * 0.20;',
        '  vec3 col = uColor * glow * uIntensity + vec3(0.05,0.22,0.45) * fres;',
        '  float a = (0.20 + fres * 0.72 + grid * 0.08) * uOpacity;',
        '  gl_FragColor = vec4(col, a);',
        '}'
      ].join('\n'),
      transparent: true,
      blending: THREE_NS.AdditiveBlending,
      depthWrite: false,
      side: THREE_NS.DoubleSide
    });
  }

  var holoMats = [];
  function addHolo(mesh, color, opacity) {
    var m = holoMaterial(color, opacity == null ? 0.72 : opacity, 1.0);
    mesh.material = m;
    holoMats.push(m);
    return mesh;
  }

  // ---------------------------------------------------------------------
  // The character — built once, identical in every state
  // ---------------------------------------------------------------------
  var body = new THREE_NS.Group();
  root.add(body);

  var bodyMeshes = [];
  function part(geo, x, y, z, sx, sy, sz, color, opacity) {
    var mesh = new THREE_NS.Mesh(geo);
    mesh.position.set(x, y, z);
    mesh.scale.set(sx == null ? 1 : sx, sy == null ? 1 : sy, sz == null ? 1 : sz);
    addHolo(mesh, color || 0x35c8ff, opacity);
    body.add(mesh);
    bodyMeshes.push(mesh);
    return mesh;
  }

  var seg = quality.seg;

  // Head, jaw, neck
  var head = part(new THREE_NS.SphereGeometry(0.33, seg * 2, seg * 2), 0, 2.86, 0, 1, 1.12, 0.92, 0x6fe4ff, 0.78);
  part(new THREE_NS.CylinderGeometry(0.16, 0.20, 0.26, seg), 0, 2.54, 0, 1, 1, 0.9, 0x49c8ff, 0.62);
  part(new THREE_NS.ConeGeometry(0.12, 0.20, seg), 0, 2.79, 0.32, 1, 1, 0.7, 0x7ceaff, 0.55); // nose

  // Hair — asymmetric swept tufts; fixed silhouette
  var hairMat = holoMaterial(0x1f9bff, 0.90, 0.9);
  holoMats.push(hairMat);
  var hairGeo = new THREE_NS.ConeGeometry(0.09, 0.44, 7);
  for (var h = 0; h < 17; h++) {
    var a = (h / 17) * Math.PI * 2;
    var tuft = new THREE_NS.Mesh(hairGeo);
    tuft.position.set(Math.cos(a) * 0.24, 3.06 + Math.sin(h * 2.3) * 0.06, Math.sin(a) * 0.21);
    tuft.rotation.set(Math.sin(a) * 0.55, a, Math.cos(a) * 0.65);
    tuft.scale.set(0.7 + (h % 3) * 0.18, 0.8 + (h % 4) * 0.16, 0.7);
    tuft.material = hairMat;
    body.add(tuft);
    bodyMeshes.push(tuft);
  }
  // long side lock (character identity)
  var lock = new THREE_NS.Mesh(new THREE_NS.ConeGeometry(0.11, 1.05, 8));
  lock.position.set(-0.32, 2.58, 0.05); lock.rotation.z = 0.22;
  lock.material = hairMat; body.add(lock); bodyMeshes.push(lock);

  // Eyes — bright electric blue, brighter while listening / extreme
  function eye(x) {
    var m = new THREE_NS.Mesh(new THREE_NS.SphereGeometry(0.055, 12, 10));
    m.position.set(x, 2.90, 0.30); m.scale.set(1.25, 0.62, 0.5);
    m.material = new THREE_NS.MeshBasicMaterial({ color: 0x9af4ff, transparent: true, opacity: 1, blending: THREE_NS.AdditiveBlending });
    body.add(m); return m;
  }
  var eyeL = eye(-0.135), eyeR = eye(0.135);
  var eyeMat = eyeL.material; eyeR.material = eyeMat;

  // Eyebrows / cheek lines
  var browMat = new THREE_NS.MeshBasicMaterial({ color: 0x2ecbff, transparent: true, opacity: 0.55, blending: THREE_NS.AdditiveBlending });
  [-1, 1].forEach(function (s) {
    var b = new THREE_NS.Mesh(new THREE_NS.BoxGeometry(0.13, 0.012, 0.012));
    b.position.set(s * 0.14, 2.99, 0.31); b.rotation.z = -s * 0.12; b.material = browMat; body.add(b);
  });

  // Mouth — animated by voice level
  var mouthMat = new THREE_NS.ShaderMaterial({
    uniforms: { uOpen: { value: 0.05 }, uColor: { value: new THREE_NS.Color(0x8ae8ff) } },
    vertexShader: 'varying vec2 vU; void main(){vU=uv; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.0);}',
    fragmentShader: 'uniform float uOpen; uniform vec3 uColor; varying vec2 vU; void main(){ float d = abs(vU.y-0.5); if(d>uOpen*0.5) discard; gl_FragColor=vec4(uColor,0.95); }',
    transparent: true, blending: THREE_NS.AdditiveBlending, depthWrite: false, side: THREE_NS.DoubleSide
  });
  var mouth = new THREE_NS.Mesh(new THREE_NS.PlaneGeometry(0.15, 0.16), mouthMat);
  mouth.position.set(0, 2.72, 0.318); body.add(mouth);

  // Torso / shoulders / waist
  var torso = part(new THREE_NS.CapsuleGeometry(0.38, 0.72, 6, seg), 0, 2.02, 0, 1, 1, 0.66, 0x2fb6ff, 0.55);
  part(new THREE_NS.CylinderGeometry(0.50, 0.36, 0.20, seg), 0, 2.40, 0, 1, 1, 0.70, 0x4bd2ff, 0.60);
  part(new THREE_NS.CylinderGeometry(0.30, 0.34, 0.30, seg), 0, 1.44, 0, 1, 1, 0.75, 0x269fff, 0.52);
  // chest armor plates
  [-1, 1].forEach(function (s) {
    var p = new THREE_NS.Mesh(new THREE_NS.BoxGeometry(0.30, 0.52, 0.10));
    p.position.set(s * 0.20, 2.12, 0.27); p.rotation.z = -s * 0.18;
    addHolo(p, 0x55d6ff, 0.42); body.add(p); bodyMeshes.push(p);
  });

  // Long cyber-coat: two front flaps + back panel, translucent energy fabric
  function coatPanel(w, h, x, z, rot) {
    var g = new THREE_NS.PlaneGeometry(w, h, 6, 12);
    var pos = g.attributes.position;
    for (var i = 0; i < pos.count; i++) {
      var yy = pos.getY(i);
      pos.setZ(i, Math.sin((yy / h + 0.5) * Math.PI) * 0.16);
    }
    g.computeVertexNormals();
    var m = new THREE_NS.Mesh(g);
    m.position.set(x, 1.18, z); m.rotation.y = rot; m.rotation.z = x * 0.10;
    addHolo(m, 0x1e9cff, 0.28); body.add(m); bodyMeshes.push(m);
    return m;
  }
  var coatL = coatPanel(0.62, 1.85, -0.34, 0.20, 0.22);
  var coatR = coatPanel(0.62, 1.85, 0.34, 0.20, -0.22);
  var coatBack = coatPanel(1.05, 2.05, 0, -0.26, Math.PI);

  // Arms (upper + forearm), hands with fingers
  var armL = new THREE_NS.Group(), armR = new THREE_NS.Group();
  armL.position.set(-0.52, 2.32, 0); armR.position.set(0.52, 2.32, 0);
  body.add(armL); body.add(armR);
  function limb(group, side) {
    var upper = new THREE_NS.Mesh(new THREE_NS.CapsuleGeometry(0.115, 0.42, 4, 12));
    upper.position.y = -0.30; addHolo(upper, 0x3cc4ff, 0.52); group.add(upper); bodyMeshes.push(upper);
    var fore = new THREE_NS.Mesh(new THREE_NS.CapsuleGeometry(0.095, 0.42, 4, 12));
    fore.position.y = -0.82; addHolo(fore, 0x37b9ff, 0.50); group.add(fore); bodyMeshes.push(fore);
    var hand = new THREE_NS.Mesh(new THREE_NS.BoxGeometry(0.17, 0.20, 0.09));
    hand.position.y = -1.12; addHolo(hand, 0x6fddff, 0.62); group.add(hand); bodyMeshes.push(hand);
    for (var f = 0; f < 4; f++) {
      var finger = new THREE_NS.Mesh(new THREE_NS.BoxGeometry(0.028, 0.16, 0.028));
      finger.position.set(side * (-0.06 + f * 0.04), -1.27, 0.01);
      addHolo(finger, 0x8ceaff, 0.55); group.add(finger); bodyMeshes.push(finger);
    }
  }
  limb(armL, -1); limb(armR, 1);
  armL.rotation.z = 0.10; armR.rotation.z = -0.10;

  // Legs + boots
  [-1, 1].forEach(function (s) {
    var thigh = new THREE_NS.Mesh(new THREE_NS.CapsuleGeometry(0.155, 0.55, 4, 12));
    thigh.position.set(s * 0.19, 0.95, 0); addHolo(thigh, 0x2eaeff, 0.50); body.add(thigh); bodyMeshes.push(thigh);
    var shin = new THREE_NS.Mesh(new THREE_NS.CapsuleGeometry(0.125, 0.55, 4, 12));
    shin.position.set(s * 0.19, 0.34, 0.02); addHolo(shin, 0x35bcff, 0.50); body.add(shin); bodyMeshes.push(shin);
    var boot = new THREE_NS.Mesh(new THREE_NS.BoxGeometry(0.26, 0.18, 0.42));
    boot.position.set(s * 0.19, 0.09, 0.10); addHolo(boot, 0x55d4ff, 0.55); body.add(boot); bodyMeshes.push(boot);
  });

  // Chest energy core
  var coreMat = new THREE_NS.ShaderMaterial({
    uniforms: { uTime: { value: 0 }, uIntensity: { value: 1 } },
    vertexShader: 'varying vec3 vN; varying vec3 vW; void main(){vec4 wp=modelMatrix*vec4(position,1.0);vW=wp.xyz;vN=normalize(mat3(modelMatrix)*normal);gl_Position=projectionMatrix*viewMatrix*wp;}',
    fragmentShader: [
      'uniform float uTime; uniform float uIntensity; varying vec3 vN; varying vec3 vW;',
      'void main(){ float f=pow(1.0-abs(dot(normalize(vN),normalize(cameraPosition-vW))),1.6);',
      'float p=0.7+0.3*sin(uTime*5.0); vec3 c=mix(vec3(0.0,0.55,1.0),vec3(0.75,0.98,1.0),f);',
      'gl_FragColor=vec4(c*(1.4+f*1.8)*p*uIntensity,0.85); }'
    ].join('\n'),
    transparent: true, blending: THREE_NS.AdditiveBlending, depthWrite: false
  });
  var coreRing = new THREE_NS.Mesh(new THREE_NS.TorusGeometry(0.15, 0.035, 10, 32), coreMat);
  coreRing.position.set(0, 2.12, 0.34); body.add(coreRing);
  var coreBall = new THREE_NS.Mesh(new THREE_NS.SphereGeometry(0.085, 20, 16), coreMat);
  coreBall.position.copy(coreRing.position); body.add(coreBall);

  // Energy rings (orbiting holograms)
  var ringMat = holoMaterial(0x3ad9ff, 0.42, 1.0);
  holoMats.push(ringMat);
  var rings = [];
  for (var r = 0; r < quality.rings; r++) {
    var ring = new THREE_NS.Mesh(new THREE_NS.TorusGeometry(0.72 + r * 0.18, 0.010 + r * 0.002, 6, 72), ringMat);
    ring.position.set(0, 1.62 + (r % 2) * 0.42, 0);
    ring.rotation.set(1.15 + r * 0.22, r * 0.7, 0.2 * r);
    scene.add(ring); rings.push(ring);
  }

  // Flowing circuit lines over the body
  var circuitGeo = new THREE_NS.BufferGeometry();
  var circuitPts = [];
  for (var c = 0; c < 90; c++) {
    var t = Math.random();
    var side = c % 2 ? 1 : -1;
    circuitPts.push(side * (0.10 + Math.random() * 0.32), 1.45 + t * 1.0, 0.28 + Math.random() * 0.08);
    circuitPts.push(side * (0.10 + Math.random() * 0.32), 1.45 + Math.random() * 1.0, 0.28 + Math.random() * 0.08);
  }
  circuitGeo.setAttribute('position', new THREE_NS.Float32BufferAttribute(circuitPts, 3));
  var circuitMat = new THREE_NS.ShaderMaterial({
    uniforms: { uTime: { value: 0 }, uIntensity: { value: 1 } },
    vertexShader: 'varying float vT; void main(){vT=position.y;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.0);}',
    fragmentShader: 'uniform float uTime; uniform float uIntensity; varying float vT; void main(){float s=fract(vT*3.0-uTime*0.7); float k=smoothstep(0.75,1.0,s); gl_FragColor=vec4(vec3(0.25,0.85,1.0)*(0.4+k*2.0)*uIntensity,0.35+k*0.5);}',
    transparent: true, blending: THREE_NS.AdditiveBlending, depthWrite: false
  });
  var circuits = new THREE_NS.LineSegments(circuitGeo, circuitMat);
  body.add(circuits);

  // Ground energy disc
  var discMat = holoMaterial(0x1aa8ff, 0.34, 1.0); holoMats.push(discMat);
  var disc = new THREE_NS.Mesh(new THREE_NS.RingGeometry(0.55, 1.55, 64), discMat);
  disc.rotation.x = -Math.PI / 2; disc.position.y = 0.01; scene.add(disc);
  var disc2 = new THREE_NS.Mesh(new THREE_NS.RingGeometry(0.92, 0.98, 64), discMat);
  disc2.rotation.x = -Math.PI / 2; disc2.position.y = 0.02; scene.add(disc2);

  // Ambient floating dust
  function makeDust(count) {
    var g = new THREE_NS.BufferGeometry();
    var p = new Float32Array(count * 3);
    for (var i = 0; i < count; i++) {
      p[i*3] = (Math.random()-0.5)*4.6;
      p[i*3+1] = Math.random()*3.6;
      p[i*3+2] = (Math.random()-0.5)*3.0;
    }
    g.setAttribute('position', new THREE_NS.BufferAttribute(p, 3));
    var m = new THREE_NS.PointsMaterial({ color: 0x6fd8ff, size: 0.022, transparent: true, opacity: 0.55, blending: THREE_NS.AdditiveBlending, depthWrite: false });
    var pts = new THREE_NS.Points(g, m); scene.add(pts); return pts;
  }
  var dust = makeDust(quality.dust);

  // ---------------------------------------------------------------------
  // GPU particle cloud — the THINKING dissolve / reconstruct system
  // ---------------------------------------------------------------------
  var particleCount = quality.particles;
  var pGeo = new THREE_NS.BufferGeometry();
  var bases = new Float32Array(particleCount * 3);
  var seeds = new Float32Array(particleCount);
  var sizes = new Float32Array(particleCount);
  var sampleMeshes = bodyMeshes.slice();
  body.updateMatrixWorld(true);
  for (var i = 0; i < particleCount; i++) {
    var src = sampleMeshes[(Math.random() * sampleMeshes.length) | 0];
    var pos = src.geometry.attributes.position;
    var idx = (Math.random() * pos.count) | 0;
    var v = new THREE_NS.Vector3().fromBufferAttribute(pos, idx);
    src.localToWorld(v);
    root.worldToLocal(v);
    bases[i*3] = v.x; bases[i*3+1] = v.y; bases[i*3+2] = v.z;
    seeds[i] = Math.random();
    sizes[i] = 1.2 + Math.random() * 2.8;
  }
  pGeo.setAttribute('position', new THREE_NS.BufferAttribute(bases.slice(), 3));
  pGeo.setAttribute('aBase', new THREE_NS.BufferAttribute(bases, 3));
  pGeo.setAttribute('aSeed', new THREE_NS.BufferAttribute(seeds, 1));
  pGeo.setAttribute('aSize', new THREE_NS.BufferAttribute(sizes, 1));

  var particleMat = new THREE_NS.ShaderMaterial({
    uniforms: {
      uTime:      { value: 0 },
      uDissolve:  { value: 0 },
      uIntensity: { value: 1 },
      uColorA:    { value: new THREE_NS.Color(0x00b4ff) },
      uColorB:    { value: new THREE_NS.Color(0xc8f6ff) }
    },
    vertexShader: [
      'attribute vec3 aBase; attribute float aSeed; attribute float aSize;',
      'uniform float uTime; uniform float uDissolve; uniform float uIntensity;',
      'varying float vSeed; varying float vAlpha;',
      'void main(){',
      '  float d = smoothstep(0.0,1.0,uDissolve);',
      '  float ang = uTime*(0.30+aSeed*0.55) + aSeed*6.2831853;',
      '  float radius = (0.42 + aSeed*1.75);',
      '  vec3 orbit = vec3(cos(ang)*radius,',
      '    aBase.y + sin(uTime*0.9 + aSeed*13.0)*0.30,',
      '    sin(ang)*radius);',
      '  vec3 pos = mix(aBase, orbit, d);',
      '  pos += vec3(sin(uTime+aSeed*17.0), cos(uTime*1.21+aSeed*11.0), sin(uTime*0.73+aSeed*23.0))*0.075*d;',
      '  vec4 mv = modelViewMatrix * vec4(pos,1.0);',
      '  gl_Position = projectionMatrix * mv;',
      '  gl_PointSize = aSize * (240.0 / max(0.5,-mv.z)) * (0.75 + uIntensity*0.45) * (0.55 + d*0.65);',
      '  vSeed = aSeed;',
      '  vAlpha = (0.22 + d*0.78) * (0.65 + uIntensity*0.35);',
      '}'
    ].join('\n'),
    fragmentShader: [
      'uniform vec3 uColorA; uniform vec3 uColorB;',
      'varying float vSeed; varying float vAlpha;',
      'void main(){',
      '  vec2 d = gl_PointCoord - vec2(0.5);',
      '  float r = length(d);',
      '  if(r>0.5) discard;',
      '  float glow = pow(1.0-r*2.0,1.7);',
      '  vec3 col = mix(uColorA,uColorB,smoothstep(0.55,1.0,vSeed));',
      '  gl_FragColor = vec4(col*(0.9+glow*2.2), glow*vAlpha);',
      '}'
    ].join('\n'),
    transparent: true, blending: THREE_NS.AdditiveBlending, depthWrite: false
  });
  var particles = new THREE_NS.Points(pGeo, particleMat);
  particles.frustumCulled = false;
  root.add(particles);

  // Audio waveform ring (LISTENING / SPEAKING)
  var waveCount = 56;
  var waveGeo = new THREE_NS.BoxGeometry(0.026, 0.20, 0.026);
  var waveMat = new THREE_NS.MeshBasicMaterial({ color: 0x5fe6ff, transparent: true, opacity: 0.0, blending: THREE_NS.AdditiveBlending, depthWrite: false });
  var wave = new THREE_NS.InstancedMesh(waveGeo, waveMat, waveCount);
  wave.instanceMatrix.setUsage(THREE_NS.DynamicDrawUsage);
  wave.visible = false;
  root.add(wave);
  var dummy = new THREE_NS.Object3D();

  // ---------------------------------------------------------------------
  // State machine
  // ---------------------------------------------------------------------
  var STATES = { IDLE:0, LISTENING:1, THINKING:2, PROCESSING:3, SPEAKING:4, EXTREME:5 };
  var TARGETS = {
    IDLE:      { intensity:0.72, dissolve:0, ring:0.35, wave:0,    eye:1.0, core:0.9 },
    LISTENING: { intensity:0.92, dissolve:0, ring:0.5,  wave:1,    eye:2.0, core:1.0 },
    THINKING:  { intensity:1.18, dissolve:1, ring:1.5,  wave:0,    eye:1.4, core:1.2 },
    PROCESSING:{ intensity:1.05, dissolve:0, ring:1.0,  wave:0,    eye:1.3, core:1.7 },
    SPEAKING:  { intensity:1.02, dissolve:0, ring:0.65, wave:0.7,  eye:1.5, core:1.1 },
    EXTREME:   { intensity:1.95, dissolve:0, ring:2.4,  wave:0.4,  eye:2.8, core:2.4 }
  };

  var stateName = 'IDLE';
  var target = TARGETS.IDLE;
  var dissolve = 0, intensity = 0.72, ringSpeed = 0.35, waveMix = 0, eyeGlow = 1.0, corePower = 0.9;
  var voiceLevel = 0, voiceTarget = 0;
  var elapsed = 0;
  var lastFrame = performance.now();
  var fpsSamples = [], degraded = false;
  var disposed = false;

  function setState(name) {
    var upper = String(name || 'IDLE').toUpperCase();
    if (!TARGETS[upper]) upper = 'IDLE';
    if (upper === stateName) return;
    stateName = upper;
    target = TARGETS[upper];
    wave.visible = target.wave > 0;
    if (window.A_N_Avatar && typeof window.A_N_Avatar.onStateChanged === 'function') {
      window.A_N_Avatar.onStateChanged(stateName);
    }
  }

  function setVoiceLevel(v) {
    voiceTarget = Math.max(0, Math.min(1, Number(v) || 0));
  }

  function setQuality(name) {
    var q = TIERS[String(name || '').toLowerCase()];
    if (!q || q === quality) return;
    qualityLocked = true;
    qualityName = String(name).toLowerCase();
    quality = q;
    // pixel ratio / dust changes; particle count change requires rebuild, so
    // we keep the allocated buffer and just cap draw range for weak devices.
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, quality.pixel));
    pGeo.setDrawRange(0, Math.min(particleCount, quality.particles));
    applyTier();
  }

  function applyTier() {
    // Ring count adapts without rebuilding the character.
    for (var i = 0; i < rings.length; i++) rings[i].visible = i < quality.rings;
    dust.visible = quality.dust > 0;
  }
  applyTier();

  function dispose() {
    disposed = true;
    try {
      scene.traverse(function (o) {
        if (o.geometry) o.geometry.dispose();
        if (o.material) {
          if (Array.isArray(o.material)) o.material.forEach(function (m) { m.dispose(); });
          else o.material.dispose();
        }
      });
      renderer.dispose();
      if (renderer.domElement && renderer.domElement.parentNode) renderer.domElement.parentNode.removeChild(renderer.domElement);
    } catch (e) {}
  }

  // ---------------------------------------------------------------------
  // Frame loop
  // ---------------------------------------------------------------------
  function approach(current, goal, speed, dt) {
    var d = goal - current;
    if (Math.abs(d) < 0.0005) return goal;
    return current + d * Math.min(1, speed * dt);
  }

  function frame(now) {
    if (disposed) return;
    requestAnimationFrame(frame);
    var dt = Math.min(0.06, (now - lastFrame) / 1000);
    lastFrame = now;
    elapsed += dt;

    // FPS-aware graceful degradation (only when not user-locked)
    if (!qualityLocked && dt > 0) {
      fpsSamples.push(1 / dt);
      if (fpsSamples.length > 90) fpsSamples.shift();
      if (fpsSamples.length === 90 && !degraded) {
        var avg = fpsSamples.reduce(function (a, b) { return a + b; }, 0) / fpsSamples.length;
        if (avg < 42 && qualityName !== 'low') {
          setQuality(qualityName === 'high' ? 'medium' : 'low');
          degraded = true;
        }
      }
    }

    // Smooth state blending — the dissolve is deliberately slower on the way
    // in and a little faster on reconstruct, so it reads as organic.
    dissolve = approach(dissolve, target.dissolve, target.dissolve > dissolve ? 0.85 : 1.45, dt);
    intensity = approach(intensity, target.intensity, 2.4, dt);
    ringSpeed = approach(ringSpeed, target.ring, 1.9, dt);
    waveMix = approach(waveMix, target.wave, 3.0, dt);
    eyeGlow = approach(eyeGlow, target.eye, 3.2, dt);
    corePower = approach(corePower, target.core, 2.5, dt);
    voiceLevel = approach(voiceLevel, voiceTarget, voiceTarget > voiceLevel ? 12.0 : 5.0, dt);

    // Shared uniforms
    for (var i = 0; i < holoMats.length; i++) {
      holoMats[i].uniforms.uTime.value = elapsed;
      holoMats[i].uniforms.uIntensity.value = intensity * (0.85 + eyeGlow * 0.12);
      holoMats[i].uniforms.uOpacity.value = Math.max(0.10, 0.72 * (1.0 - dissolve * 0.78));
    }
    particleMat.uniforms.uTime.value = elapsed;
    particleMat.uniforms.uDissolve.value = dissolve;
    particleMat.uniforms.uIntensity.value = intensity;
    coreMat.uniforms.uTime.value = elapsed;
    coreMat.uniforms.uIntensity.value = corePower * intensity;
    circuitMat.uniforms.uTime.value = elapsed;
    circuitMat.uniforms.uIntensity.value = 0.6 + intensity * 0.6;

    // Body / silhouette — breathing + gentle float, never disappears fully.
    var breath = Math.sin(elapsed * 1.5) * 0.012;
    body.position.y = Math.sin(elapsed * 0.9) * 0.035 + breath;
    body.scale.y = 1 + breath * 0.35;
    torso.scale.z = 0.66 * (1 + breath * 0.8);
    head.rotation.y = Math.sin(elapsed * 0.7) * (stateName === 'LISTENING' ? 0.12 : 0.035);
    head.rotation.x = Math.sin(elapsed * 1.1) * 0.02;

    // Eyes / mouth
    eyeMat.opacity = Math.min(1, 0.72 + eyeGlow * 0.28);
    var speaking = stateName === 'SPEAKING';
    var open = speaking ? (0.10 + voiceLevel * 0.85) : 0.045;
    mouthMat.uniforms.uOpen.value += (open - mouthMat.uniforms.uOpen.value) * Math.min(1, dt * 14);

    // Hand gestures while speaking, subtle sway otherwise
    var gesture = speaking ? 0.30 : 0.06;
    armL.rotation.z = 0.10 + Math.sin(elapsed * 2.2) * gesture * 0.5;
    armR.rotation.z = -0.10 - Math.sin(elapsed * 2.2 + 1.2) * gesture * 0.5;
    armL.rotation.x = speaking ? -Math.sin(elapsed * 3.1) * 0.22 : 0;
    armR.rotation.x = speaking ? Math.sin(elapsed * 2.7) * 0.22 : 0;
    coatL.rotation.z = -0.03 + Math.sin(elapsed * 1.3) * 0.035;
    coatR.rotation.z = 0.03 - Math.sin(elapsed * 1.3 + 0.6) * 0.035;
    coatBack.rotation.z = Math.sin(elapsed * 0.8) * 0.02;

    // Core + rings
    coreRing.rotation.z = elapsed * (0.7 + ringSpeed * 0.6);
    coreBall.scale.setScalar(0.9 + Math.sin(elapsed * 4.0) * 0.12 * corePower);
    for (var k = 0; k < rings.length; k++) {
      if (!rings[k].visible) continue;
      rings[k].rotation.x += dt * ringSpeed * (0.35 + k * 0.12);
      rings[k].rotation.y += dt * ringSpeed * (0.55 + k * 0.10);
      rings[k].rotation.z += dt * ringSpeed * 0.18;
      rings[k].scale.setScalar(1 + Math.sin(elapsed * 1.1 + k) * 0.035);
      ringMat.uniforms.uIntensity.value = 0.75 + intensity * 0.5 + dissolve * 0.5;
    }

    // Waveform ring (listening / speaking)
    if (wave.visible) {
      waveMat.opacity = waveMix * 0.85;
      for (var w = 0; w < waveCount; w++) {
        var a = (w / waveCount) * Math.PI * 2;
        var amp = 0.05 + Math.abs(Math.sin(elapsed * 6.0 + w * 0.55)) * (0.16 + voiceLevel * 0.5) * waveMix;
        dummy.position.set(Math.cos(a) * 1.20, 1.55 + Math.sin(a) * 1.20, 0.25);
        dummy.rotation.z = a - Math.PI / 2;
        dummy.scale.set(1, 0.25 + amp * 5.0, 1);
        dummy.updateMatrix();
        wave.setMatrixAt(w, dummy.matrix);
      }
      wave.instanceMatrix.needsUpdate = true;
    }

    // Ambient dust drift
    if (dust.visible) {
      dust.rotation.y += dt * 0.02;
      dust.position.y = Math.sin(elapsed * 0.4) * 0.05;
    }

    // Resize
    var w = stage.clientWidth, h = stage.clientHeight;
    if (w > 0 && h > 0 && (renderer.domElement.width !== Math.floor(w * renderer.getPixelRatio()) ||
        renderer.domElement.height !== Math.floor(h * renderer.getPixelRatio()))) {
      renderer.setSize(w, h);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
    }

    renderer.render(scene, camera);
  }
  requestAnimationFrame(frame);

  // Public API used by Android / desktop integrations
  window.A_N_Avatar = {
    state: function () { return stateName; },
    setState: setState,
    setVoiceLevel: setVoiceLevel,
    setQuality: setQuality,
    quality: function () { return qualityName; },
    onStateChanged: null,
    dispose: dispose,
    STATES: STATES
  };
  if (window.AvatarBridge && typeof window.AvatarBridge.onReady === 'function') {
    window.AvatarBridge.onReady(stateName, qualityName);
  }
  document.dispatchEvent(new CustomEvent('an-avatar-ready', { detail: { state: stateName, quality: qualityName } }));
  } catch (err) {
    var d = document.createElement('div');
    d.style.cssText = 'position:fixed;top:8px;left:8px;right:8px;color:#ff9a9a;font:11px monospace;background:#220000;padding:6px;z-index:99';
    d.textContent = 'Avatar error: ' + (err && err.message ? err.message : err);
    document.body.appendChild(d);
    console.error('[A_N avatar]', err);
  }
})();
