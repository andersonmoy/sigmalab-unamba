# Publicar y continuar por separado

Este repositorio contiene solo el código y la documentación técnica. `.env`, datos del volumen Docker, logs, `respaldos/`, `backups/` y compilaciones quedan fuera de Git.

## Publicación inicial desde PowerShell 5.1

1. En tu cuenta de GitHub, crea un repositorio **privado** y vacío, por ejemplo `sigmalab-unamba`. No marques README, `.gitignore` ni licencia: ya hay archivos de proyecto.
2. Extrae el ZIP de código preparado en una carpeta nueva, distinta de tu instalación funcional.
3. En esa carpeta:

```powershell
Set-Location -LiteralPath "$env:USERPROFILE\Desktop\SIGMALAB_GitHub"
git --version
git init -b main
git add .
git status --short
```

Comprueba que no haya `.env`, `respaldos/`, `backups/`, `logs/`, archivos `.dump` o `.vhdx` en el listado. Después:

```powershell
git commit -m "SIGMALAB: base Angular Spring PostgreSQL V5"
git remote add origin https://github.com/TU_USUARIO/sigmalab-unamba.git
git push -u origin main
```

Sustituye `TU_USUARIO` por tu usuario real y usa la URL HTTPS exacta que muestra GitHub. Si Git pide nombre y correo, configura la identidad de tu cuenta de Git antes de repetir `git commit`. Para autenticación, utiliza el inicio de sesión que ofrezca Git/Git Credential Manager; no pegues claves o tokens en el chat.

## Compañero

En el repositorio privado, invítalo en **Settings → Collaborators** con su usuario de GitHub. Tras aceptar, podrá clonar en su propia PC:

```powershell
git clone https://github.com/TU_USUARIO/sigmalab-unamba.git
Set-Location -LiteralPath .\sigmalab-unamba
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Iniciar-SIGMALAB.ps1
```

Esto crea una base y un `.env` nuevos en su PC. No debe copiar tu `.env`, tus volúmenes ni tus cuentas. Si desea publicar cambios sin tocar tu rama, puede crear su propio repositorio privado y cambiar el remoto de su clon:

```powershell
git remote rename origin upstream
git remote add origin https://github.com/USUARIO_COMPANERO/sigmalab-unamba-propio.git
git push -u origin main
```

La segunda URL corresponde a un repositorio nuevo y vacío en su cuenta. Puede también trabajar únicamente en una rama local sin publicar. Si ambos deciden integrar cambios más adelante, revisen las diferencias antes de fusionar.
