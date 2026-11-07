# KOVIAN Desktop (Windows)

Este diretório documenta e hospeda o shell desktop Tauri 2 do KOVIAN privado. A aplicação web existente continua em React + Vite; o desktop carrega o build local em WebView2 e não exige acesso operacional pelo navegador externo.

## Estado

Scaffold inicial. O instalador, o serviço local Spring Boot, o banco local gerenciado, o cofre de segredos, o backup criptografado e o updater assinado ainda não estão homologados.

## Pré-requisitos de desenvolvimento

- Windows 10/11 x64
- Node.js 22+
- Rust stable com target MSVC
- Microsoft C++ Build Tools
- WebView2 Runtime

## Build

A partir da raiz do repositório, após instalar a CLI Tauri 2:

```powershell
npm install
npm run build
npx tauri build
```

O bundle MSI/NSIS é configurado em `src-tauri/tauri.conf.json`.

## Segurança

Não adicione chaves privadas, tokens MFIT, credenciais de IA ou segredos de atualização ao repositório. O updater não será habilitado até gerar e guardar a chave privada em cofre seguro e configurar a chave pública correspondente. O backend local deverá escutar apenas em loopback e validar a origem/autorização da bridge.
