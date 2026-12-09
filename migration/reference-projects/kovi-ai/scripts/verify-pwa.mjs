import{readFile}from"node:fs/promises";
const files=["public/app/index.html","public/app/manifest.webmanifest","public/app/sw.js","public/app/icon.svg"];
for(const file of files)await readFile(file,"utf8");
const manifest=JSON.parse(await readFile("public/app/manifest.webmanifest","utf8"));
if(manifest.display!=="standalone"||manifest.start_url!=="/app/"||manifest.scope!=="/app/")throw new Error("Invalid PWA manifest");
if(!manifest.icons?.length)throw new Error("PWA icons missing");
console.log("PWA assets verified");
