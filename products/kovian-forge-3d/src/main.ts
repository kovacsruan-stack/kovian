import "./style.css";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { GLTFLoader } from "three/examples/jsm/loaders/GLTFLoader.js";

const MAX_ASSET_BYTES = 250 * 1024 * 1024;
const ALLOWED_EXTENSIONS = new Set([".glb", ".gltf"]);

const app = document.querySelector<HTMLDivElement>("#app");
if (!app) throw new Error("Forge application root is missing.");

app.innerHTML = `
  <aside class="sidebar">
    <div class="brand"><strong>KOVIAN</strong><span>FORGE 3D</span></div>
    <p class="eyebrow">3D PRODUCTION WORKSPACE</p>
    <label class="import">
      <span>Importar modelo</span>
      <input id="asset-input" type="file" accept=".glb,.gltf,model/gltf-binary,model/gltf+json" />
    </label>
    <section>
      <h2>Cena</h2>
      <ul id="scene-tree" class="scene-tree"><li>Forge Scene</li></ul>
    </section>
    <section>
      <h2>Validação</h2>
      <p id="status" class="status">Pronto para importar um GLB/GLTF.</p>
    </section>
    <footer>Foundation v0.1.0 · local-first</footer>
  </aside>
  <main class="workspace">
    <header class="topbar">
      <div><span class="eyebrow">KOVIAN / FORGE</span><h1>Forge 3D</h1></div>
      <div class="actions"><button id="reset" type="button">Resetar cena</button></div>
    </header>
    <div id="viewport" class="viewport" aria-label="Viewport 3D"></div>
  </main>
`;

const viewport = document.querySelector<HTMLDivElement>("#viewport")!;
const status = document.querySelector<HTMLParagraphElement>("#status")!;
const sceneTree = document.querySelector<HTMLUListElement>("#scene-tree")!;
const input = document.querySelector<HTMLInputElement>("#asset-input")!;
const reset = document.querySelector<HTMLButtonElement>("#reset")!;

const scene = new THREE.Scene();
scene.background = new THREE.Color("#0a0d12");

const camera = new THREE.PerspectiveCamera(50, 1, 0.01, 500);
camera.position.set(3, 2.2, 4);

const renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: "high-performance" });
renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
viewport.appendChild(renderer.domElement);

const controls = new OrbitControls(camera, renderer.domElement);
controls.enableDamping = true;
controls.target.set(0, 0.6, 0);

scene.add(new THREE.HemisphereLight(0xbfd7ff, 0x20242d, 2.2));
const key = new THREE.DirectionalLight(0xffffff, 3);
key.position.set(4, 6, 4);
scene.add(key);

const grid = new THREE.GridHelper(12, 24, 0x344054, 0x1d2430);
scene.add(grid);

const root = new THREE.Group();
root.name = "Forge Scene";
scene.add(root);

const loader = new GLTFLoader();

function resize() {
  const width = viewport.clientWidth;
  const height = Math.max(420, viewport.clientHeight);
  camera.aspect = width / height;
  camera.updateProjectionMatrix();
  renderer.setSize(width, height, false);
}
window.addEventListener("resize", resize, { passive: true });
resize();

function setStatus(message: string, error = false) {
  status.textContent = message;
  status.dataset.state = error ? "error" : "ok";
}

function extension(name: string) {
  const dot = name.lastIndexOf(".");
  return dot >= 0 ? name.slice(dot).toLowerCase() : "";
}

function clearModel() {
  while (root.children.length) {
    const child = root.children.pop();
    if (!child) continue;
    child.traverse(object => {
      const mesh = object as THREE.Mesh;
      if (mesh.geometry) mesh.geometry.dispose();
      const material = mesh.material;
      if (Array.isArray(material)) material.forEach(item => item.dispose());
      else if (material) material.dispose();
    });
  }
  sceneTree.innerHTML = "<li>Forge Scene</li>";
}

function updateTree(model: THREE.Object3D) {
  const names: string[] = [];
  model.traverse(object => {
    if (object !== model && object.name) names.push(object.name);
  });
  sceneTree.innerHTML = "";
  const rootItem = document.createElement("li");
  rootItem.textContent = model.name || "Imported Model";
  sceneTree.appendChild(rootItem);
  for (const name of names.slice(0, 200)) {
    const item = document.createElement("li");
    item.textContent = name;
    sceneTree.appendChild(item);
  }
}

async function importAsset(file: File) {
  if (file.size > MAX_ASSET_BYTES) {
    setStatus("Arquivo excede o limite de 250 MB.", true);
    return;
  }
  if (!ALLOWED_EXTENSIONS.has(extension(file.name))) {
    setStatus("Formato não suportado. Use GLB ou GLTF.", true);
    return;
  }

  setStatus(`Carregando ${file.name}…`);
  const url = URL.createObjectURL(file);
  try {
    const gltf = await loader.loadAsync(url);
    clearModel();
    root.add(gltf.scene);
    updateTree(gltf.scene);
    setStatus(`Modelo carregado: ${file.name}`);
  } catch {
    setStatus("Não foi possível interpretar o ativo 3D.", true);
  } finally {
    URL.revokeObjectURL(url);
  }
}

input.addEventListener("change", () => {
  const file = input.files?.[0];
  if (file) void importAsset(file);
});

reset.addEventListener("click", () => {
  clearModel();
  camera.position.set(3, 2.2, 4);
  controls.target.set(0, 0.6, 0);
  controls.update();
  input.value = "";
  setStatus("Cena resetada.");
});

function animate() {
  controls.update();
  renderer.render(scene, camera);
  requestAnimationFrame(animate);
}
animate();
