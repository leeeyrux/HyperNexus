#!/data/data/com.termux/files/usr/bin/bash
set -e
cd /storage/emulated/0/PruebasHN/HyperNexusBeta
echo "📦 Add..." && git add .
echo "📝 Commit R2..." && git commit -m "fix: Ronda 2 - 19 errores compilación

ExperimentalScreen: @OptIn(ExperimentalFoundationApi) para combinedClickable
RendimientoScreen: val strings duplicado eliminado (línea 113)
AppStrings: añadidos hz60/hz90/hz120/hz144 + recursos hz_60/hz_90/hz_120/hz_144 + res_720p/res_1080p/res_native
RendimientoScreen: usa strings.hz60/hz90/hz120/hz144
Fallbacks: %% escapado correcto"
echo "🚀 Push..." && git push origin main
echo "✅ GitHub Actions: https://github.com/leeeyrux/HyperNexus/actions"
