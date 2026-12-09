import { access, stat } from "node:fs/promises";

const path = "dist/server.js";
await access(path);
const info = await stat(path);
if (!info.isFile() || info.size < 1000) {
  throw new Error("Runtime bundle was not generated correctly.");
}
console.log(JSON.stringify({ runtimeBuild: "ok", file: path, bytes: info.size }));
