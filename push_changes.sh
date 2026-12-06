#!/data/data/com.termux/files/usr/bin/bash
# Script para commit + push de todos los cambios de HyperNexus v2.0.0
# Ejecutar desde Termux: bash push_changes.sh

set -e

cd /storage/emulated/0/PruebasHN/HyperNexusBeta

echo "📦 Agregando todos los cambios..."
git add .

echo "📝 Creando commit..."
git commit -m "feat: HyperNexus v2.0.0 - CI/CD, ProGuard, Timber, Accessibility, Docs

🚀 CI/CD (GitHub Actions)
- Workflow completo: lint + test + build debug/release
- Artefactos APK debug (30 días) + release APK/AAB (90 días)
- Auto-upload a GitHub Releases al crear tag

🛡️ ProGuard / R8 rules completas
- Shizuku, Compose, Coroutines, Lifecycle, DataStore, Kotlinx
- Código propio: data, domain, ui, services, components, theme
- Optimizaciones R8: -repackageclasses, -keepattributes, SourceFile/LineNumberTable

📚 Documentación técnica
- docs/SHELL_COMMAND_MATRIX.md: 46 comandos shell ↔ toggle UI ↔ efecto real ↔ archivo origen
- Auditoría de seguridad y onboarding de contributors

🌲 Timber logging (7 archivos migrados)
- HyperNexusApplication: init debug/release trees
- PrivilegedActions, ShizukuBridge, HyperNexusViewModel
- MainActivity, HardwareMonitor
- HyperNexusVpnService, RedMagicOverlayService
- Debug: tag 'HyperNexus/Clase.método:línea' | Release: zero-overhead

♿ Accessibility (contentDescription)
- RendimientoScreen: icons Hz, Resolution, Bolt, Warning
- ExperimentalScreen: Refresh icon, ChevronRight, app icons en pickers
- MainNavigationCapsule: ya tenía contentDescription
- MainActivity: FAB Asistente Inteligente

🐛 Bug fixes
- DPI: verificación post-aplicación + parsing robusto wm density
- GameProfileDialog: 'Auto' option, textos cortados, 'Gráficos', GlassCard style
- ExperimentalScreen: logos reales, long-press delete, 'Auto' defaults"

echo "🚀 Pusheando a origin/main..."
git push origin main

echo "✅ ¡Listo! Revisa GitHub Actions en: https://github.com/leeeyrux/HyperNexus/actions"