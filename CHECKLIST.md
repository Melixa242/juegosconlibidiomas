# ✅ CHECKLIST RÁPIDO - EXPANSIÓN DE VOCABULARIO

## ESTADO ACTUAL: ✅ COMPLETADO

---

## 📋 LO QUE SE HA HECHO

### ✅ Código Actualizado
- [x] LanguageData.java modificado
- [x] 50 nuevas palabras agregadas (10 por reino)
- [x] 11 nuevos diálogos NPC agregados (2-3 por reino)
- [x] Sistema de rareza actualizado
- [x] Código sin errores (solo warnings inofensivos)

### ✅ Documentación Creada
- [x] VOCABULARY_UPDATE_SUMMARY.md - Resumen completo
- [x] IMAGEN_GUIDE.md - Guía de imágenes
- [x] CHECKLIST.md - Este archivo

---

## 🎯 PRÓXIMO: AGREGAR IMÁGENES

### Paso 1: Descargar/Crear 50 Imágenes
- [ ] Descargar o generar con IA
- [ ] Verificar formato PNG/JPG
- [ ] Verificar resolución (256x512 px)

### Paso 2: Renombrar Correctamente
**Patrón:** `<kingdom>_<word>.png`

**Ejemplos:**
- `andean_quipu.png` ✅
- `british_posh.png` ✅
- `amazon_onca.png` ✅
- `paris_vin.png` ✅
- `ninja_samurai.png` ✅

### Paso 3: Guardar en Carpeta Correcta
- [ ] Android: `android/src/main/assets/images/vocab/`
- [ ] LWJGL3: `lwjgl3/src/main/resources/` (opcional)
- [ ] HTML: `html/webapp/assets/images/vocab/` (opcional)

### Paso 4: Actualizar assets.txt
- [ ] Abrir `assets/assets.txt`
- [ ] Agregar 50 líneas nuevas
- [ ] Formato: `images/vocab/<kingdom>_<word>.png`

### Paso 5: Compilar y Probar
- [ ] `gradlew clean`
- [ ] `gradlew build`
- [ ] `gradlew android:run` (o lwjgl3/html según plataforma)
- [ ] Verificar que aparezcan palabras e imágenes

---

## 📊 ESTADO POR REINO

### 🏔️ ANDEAN
- Palabras originales: 16
- Palabras nuevas: 10
- **Total: 26** ✅
- Diálogos: 4 → 6 ✅
- Imágenes pendientes: 10 ⏳

### 🏰 BRITISH
- Palabras originales: 16
- Palabras nuevas: 10
- **Total: 26** ✅
- Diálogos: 4 → 7 ✅
- Imágenes pendientes: 10 ⏳

### 🌿 AMAZON
- Palabras originales: 16
- Palabras nuevas: 10
- **Total: 26** ✅
- Diálogos: 4 → 6 ✅
- Imágenes pendientes: 10 ⏳

### 🗼 PARIS
- Palabras originales: 16
- Palabras nuevas: 10
- **Total: 26** ✅
- Diálogos: 4 → 6 ✅
- Imágenes pendientes: 10 ⏳

### ⛩️ NINJA
- Palabras originales: 16
- Palabras nuevas: 10
- **Total: 26** ✅
- Diálogos: 4 → 7 ✅
- Imágenes pendientes: 10 ⏳

---

## 🖼️ LISTA RÁPIDA DE IMÁGENES A CREAR

### ANDEAN (10)
- [ ] andean_apacheta.png
- [ ] andean_kunka.png
- [ ] andean_ama_suwa.png
- [ ] andean_ama_llulla.png
- [ ] andean_ama_qhilla.png
- [ ] andean_q_ero.png
- [ ] andean_tika.png
- [ ] andean_kunturniki.png
- [ ] andean_tawantinsuyu.png
- [ ] andean_quipu.png

### BRITISH (10)
- [ ] british_sozzled.png
- [ ] british_mate.png
- [ ] british_posh.png
- [ ] british_telly.png
- [ ] british_quid.png
- [ ] british_spot_on.png
- [ ] british_bobs_your_uncle.png
- [ ] british_naff.png
- [ ] british_loo.png
- [ ] british_barney.png

### AMAZON (10)
- [ ] amazon_mae_da_floresta.png
- [ ] amazon_abelha.png
- [ ] amazon_arvore.png
- [ ] amazon_xama.png
- [ ] amazon_cachoeira.png
- [ ] amazon_onca.png
- [ ] amazon_canoa.png
- [ ] amazon_iguana.png
- [ ] amazon_amor.png
- [ ] amazon_lenda.png

### PARIS (10)
- [ ] paris_vin.png
- [ ] paris_fromage.png
- [ ] paris_tour_eiffel.png
- [ ] paris_musee.png
- [ ] paris_artiste.png
- [ ] paris_fleur.png
- [ ] paris_coeur.png
- [ ] paris_ruelle.png
- [ ] paris_noir.png
- [ ] paris_reve.png

### NINJA (10)
- [ ] ninja_shuriken.png
- [ ] ninja_kunai.png
- [ ] ninja_karate.png
- [ ] ninja_tsunami.png
- [ ] ninja_kawaii.png
- [ ] ninja_sushi.png
- [ ] ninja_templo.png
- [ ] ninja_samurai.png
- [ ] ninja_geisha.png
- [ ] ninja_fuego.png

---

## 📁 ARCHIVOS MODIFICADOS

1. ✅ `core/src/main/java/io/github/some_juego/LanguageData.java`
   - Líneas agregadas: ~200
   - Cambios: Vocabulario + Diálogos

2. 📄 `VOCABULARY_UPDATE_SUMMARY.md` (nuevo)
   - Resumen completo de cambios

3. 📄 `IMAGEN_GUIDE.md` (nuevo)
   - Instrucciones para agregar imágenes

---

## ⚡ COMANDOS ÚTILES

```powershell
# Compilar todo
gradlew clean build

# Compilar solo para Android
gradlew android:assembleDebug

# Ejecutar en desktop
gradlew lwjgl3:run

# Ejecutar en web (modo desarrollo)
gradlew html:superDev

# Compilar web para producción
gradlew html:dist
```

---

## 🎓 REFERENCIAS RÁPIDAS

### Nuevo Vocabulario
- ANDEAN: 26 palabras (10 nuevas)
- BRITISH: 26 palabras (10 nuevas)
- AMAZON: 26 palabras (10 nuevas)
- PARIS: 26 palabras (10 nuevas)
- NINJA: 26 palabras (10 nuevas)

### Nuevo Contenido Hablado
- 11 nuevos diálogos NPC
- 2-3 por reino
- Mantiene estructura existente

### Compatibilidad
- ✅ Compatible con VocabScreen.java
- ✅ Compatible con WordInventoryScreen.java
- ✅ Compatible con PlayerData.java
- ✅ Compatible con SaveManager.java

---

## 📞 NOTAS IMPORTANTES

### ⚠️ IMPORTANTE
- Las imágenes DEBEN estar en formato `.png` o `.jpg`
- Los nombres DEBEN coincidir exactamente (sensible a mayúsculas en algunos sistemas)
- Resolución recomendada: 512x512 px máximo
- No colocar espacios en nombres de archivo

### 💡 TIPS
- Usar generador AI (DALL-E, Midjourney) para obtener imágenes consistentes
- Usar Unsplash/Pixabay para stock photos gratuitas
- Comprimir imágenes con TinyPNG para mejor rendimiento
- Probar en Android primero (mejor debugging)

---

## ✨ VERIFICACIÓN FINAL

Cuando hayas agregado todas las imágenes:

```
✅ Carpeta assets creada con 50 PNG/JPG
✅ assets.txt actualizado con referencias
✅ Código compila sin errores
✅ Juego carga vocabulario nuevo
✅ Imágenes se muestran correctamente
✅ Diálogos funcionan correctamente
✅ Progreso se guarda correctamente
```

**= PROYECTO COMPLETO =** 🎉

---

**Creado:** 2026-07-06
**Estado:** Listo para agregar imágenes
**Versión:** 1.0 - Expansión de Vocabulario

