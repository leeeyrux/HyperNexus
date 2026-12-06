#!/data/data/com.termux/files/usr/bin/bash
set -e
cd /storage/emulated/0/PruebasHN/HyperNexusBeta
echo "📦 Agregando cambios..." && git add .
echo "📝 Commit..." && git commit -m "fix: HyperNexus v2.0.0 - 44 errores compilación

Grupo A - HyperNexusApplication (4): BuildConfig + firmas log
Grupo B - GameProfileDialog (2): TextAlign import + .format()
Grupo C - ExperimentalScreen (7): imports + .format() + typo + iconos
Grupo D - RendimientoScreen (15): strings local + tipos + .format()
Grupo E - AppStrings (14): $$ escape + expHibernateCount + res_* resources
Resources: res_720p/res_1080p/res_native en strings.xml"
echo "🚀 Push..." && git push origin main
echo "✅ GitHub Actions: https://github.com/leeeyrux/HyperNexus/actions"
