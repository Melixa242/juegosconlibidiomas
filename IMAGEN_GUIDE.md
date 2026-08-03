# 🖼️ Guía de Adición de Imágenes de Vocabulario

## Instrucciones para agregar imágenes a los nuevos vocabularios

---

## 1️⃣ LISTA DE IMÁGENES REQUERIDAS

### REINO ANDEAN (Quechua/Aymara) - 10 imágenes
```
images/vocab/andean_apacheta.png
images/vocab/andean_kunka.png
images/vocab/andean_ama_suwa.png
images/vocab/andean_ama_llulla.png
images/vocab/andean_ama_qhilla.png
images/vocab/andean_q_ero.png
images/vocab/andean_tika.png
images/vocab/andean_kunturniki.png
images/vocab/andean_tawantinsuyu.png
images/vocab/andean_quipu.png
```

### REINO BRITISH (Inglés Británico) - 10 imágenes
```
images/vocab/british_sozzled.png
images/vocab/british_mate.png
images/vocab/british_posh.png
images/vocab/british_telly.png
images/vocab/british_quid.png
images/vocab/british_spot_on.png
images/vocab/british_bobs_your_uncle.png
images/vocab/british_naff.png
images/vocab/british_loo.png
images/vocab/british_barney.png
```

### REINO AMAZON (Portugués Brasileño) - 10 imágenes
```
images/vocab/amazon_mae_da_floresta.png
images/vocab/amazon_abelha.png
images/vocab/amazon_arvore.png
images/vocab/amazon_xama.png
images/vocab/amazon_cachoeira.png
images/vocab/amazon_onca.png
images/vocab/amazon_canoa.png
images/vocab/amazon_iguana.png
images/vocab/amazon_amor.png
images/vocab/amazon_lenda.png
```

### REINO PARIS (Francés) - 10 imágenes
```
images/vocab/paris_vin.png
images/vocab/paris_fromage.png
images/vocab/paris_tour_eiffel.png
images/vocab/paris_musee.png
images/vocab/paris_artiste.png
images/vocab/paris_fleur.png
images/vocab/paris_coeur.png
images/vocab/paris_ruelle.png
images/vocab/paris_noir.png
images/vocab/paris_reve.png
```

### REINO NINJA (Japonés Básico) - 10 imágenes
```
images/vocab/ninja_shuriken.png
images/vocab/ninja_kunai.png
images/vocab/ninja_karate.png
images/vocab/ninja_tsunami.png
images/vocab/ninja_kawaii.png
images/vocab/ninja_sushi.png
images/vocab/ninja_templo.png
images/vocab/ninja_samurai.png
images/vocab/ninja_geisha.png
images/vocab/ninja_fuego.png
```

---

## 2️⃣ PASOS PARA AGREGAR LAS IMÁGENES

### Opción A: Descargar imágenes stock

1. **Buscar en sitios de stock:**
   - Unsplash (unsplash.com)
   - Pixabay (pixabay.com)
   - Pexels (pexels.com)
   - Pixelated (pixel art específicamente)

2. **Guardar con nombre correcto:**
   - Copiar imagen descargada
   - Renombrar según patrón: `<kingdom>_<word>.png`
   - Guardar en carpeta correcta

### Opción B: Generar con IA

1. **Usar generadores de imágenes:**
   - DALL-E 3
   - Midjourney
   - Stable Diffusion
   - Leonardo.ai

2. **Prompts recomendados:**

#### ANDEAN
- `apacheta`: "Ancient Andean stone pile offering monument, mountain backdrop"
- `quipu`: "Inca quipu knoted rope information system, close-up"
- `kunturniki`: "Andean condor flying over mountain peaks, majestic"

#### BRITISH
- `sozzled`: "Funny drunk person wobbling, British pub setting"
- `posh`: "Elegant fancy British mansion, luxury interior"
- `loo`: "Traditional British bathroom, white porcelain toilet"

#### AMAZON
- `onca`: "Jaguar spotted big cat in rainforest, fierce"
- `cachoeira`: "Beautiful waterfall in Amazon rainforest, nature"
- `xamã`: "Brazilian indigenous shaman with headdress, tribal"

#### PARIS
- `vin`: "Red wine glass, elegant, romantic Parisian setting"
- `fromage`: "French cheese board, gourmet, Parisian cafe"
- `tour_eiffel`: "Iconic Eiffel Tower, Paris cityscape at sunset"

#### NINJA
- `shuriken`: "Ninja throwing star metal weapon, sharp, action"
- `samurai`: "Japanese samurai warrior with katana, traditional"
- `sushi`: "Beautiful sushi platter, Japanese cuisine"

### Opción C: Usar Adobe Stock o Getty Images
- Búscar con términos descriptivos
- Descargar en resolución apropiada (mínimo 256x256)
- Renombrar y guardar

---

## 3️⃣ ESPECIFICACIONES TÉCNICAS

### Formato de imagen:
- **Extensión:** .png (recomendado) o .jpg
- **Tamaño máximo:** 512x512 px (para mejor rendimiento)
- **Resolución mínima:** 256x256 px
- **Aspecto:** Cuadrado (1:1) preferentemente

### Ubicación de carpetas:
```
proyec/
├── android/
│   └── src/main/
│       └── assets/
│           └── images/
│               └── vocab/
│                   └── [AQUÍ VAN LAS IMÁGENES]
│
├── lwjgl3/
│   └── src/main/
│       └── resources/
│           └── [Copiar aquí también]
│
└── html/
    └── webapp/
        └── assets/
            └── images/
                └── vocab/
                    └── [Copiar aquí también]
```

---

## 4️⃣ ACTUALIZAR ARCHIVO assets.txt

Después de agregar las imágenes, agregar las referencias al archivo `assets.txt`:

**Ubicación:** `C:\Users\MelixaTapia\Documents\juego lib\assets\assets.txt`

**Agregar al final:**
```
images/vocab/andean_apacheta.png
images/vocab/andean_kunka.png
images/vocab/andean_ama_suwa.png
images/vocab/andean_ama_llulla.png
images/vocab/andean_ama_qhilla.png
images/vocab/andean_q_ero.png
images/vocab/andean_tika.png
images/vocab/andean_kunturniki.png
images/vocab/andean_tawantinsuyu.png
images/vocab/andean_quipu.png
images/vocab/british_sozzled.png
images/vocab/british_mate.png
images/vocab/british_posh.png
images/vocab/british_telly.png
images/vocab/british_quid.png
images/vocab/british_spot_on.png
images/vocab/british_bobs_your_uncle.png
images/vocab/british_naff.png
images/vocab/british_loo.png
images/vocab/british_barney.png
images/vocab/amazon_mae_da_floresta.png
images/vocab/amazon_abelha.png
images/vocab/amazon_arvore.png
images/vocab/amazon_xama.png
images/vocab/amazon_cachoeira.png
images/vocab/amazon_onca.png
images/vocab/amazon_canoa.png
images/vocab/amazon_iguana.png
images/vocab/amazon_amor.png
images/vocab/amazon_lenda.png
images/vocab/paris_vin.png
images/vocab/paris_fromage.png
images/vocab/paris_tour_eiffel.png
images/vocab/paris_musee.png
images/vocab/paris_artiste.png
images/vocab/paris_fleur.png
images/vocab/paris_coeur.png
images/vocab/paris_ruelle.png
images/vocab/paris_noir.png
images/vocab/paris_reve.png
images/vocab/ninja_shuriken.png
images/vocab/ninja_kunai.png
images/vocab/ninja_karate.png
images/vocab/ninja_tsunami.png
images/vocab/ninja_kawaii.png
images/vocab/ninja_sushi.png
images/vocab/ninja_templo.png
images/vocab/ninja_samurai.png
images/vocab/ninja_geisha.png
images/vocab/ninja_fuego.png
```

---

## 5️⃣ CÓMO VERIFICAR QUE TODO FUNCIONA

### En Android:
1. Compilar proyecto: `gradlew android:assembleDebug`
2. Instalar APK en emulador/dispositivo
3. Navegar a cada reino
4. Verificar que las palabras nuevas aparezcan
5. Verificar que las imágenes carguen correctamente

### En Desktop (LWJGL3):
1. Compilar: `gradlew lwjgl3:run`
2. Ejecutar juego
3. Navegar a cada reino
4. Verificar vocabulario e imágenes

### En Web:
1. Compilar: `gradlew html:dist` o `gradlew html:superDev`
2. Verificar en navegador
3. Confirmar carga de recursos

---

## 6️⃣ TROUBLESHOOTING

### Si las imágenes no cargan:

**Problema:** "File not found" error
- ✅ Verificar que el nombre del archivo coincida exactamente (case-sensitive)
- ✅ Confirmar que esté en la carpeta `assets/images/vocab/`
- ✅ Confirmar que sea `.png` o `.jpg`

**Problema:** Imagen pixelada
- ✅ Usar imagen de mayor resolución (mínimo 512x512)
- ✅ Verificar que sea imagen de buena calidad

**Problema:** Juego no compila
- ✅ Ejecutar: `gradlew clean`
- ✅ Ejecutar: `gradlew build`
- ✅ Verificar que no haya caracteres especiales en nombres

### Si aparecen errores de memoria:
- Reducir tamaño de imágenes (máximo 512x512)
- Convertir a formato comprimido
- Ejecutar en dispositivo con más RAM

---

## 7️⃣ RECOMENDACIONES FINALES

✅ **Para mejor consistencia visual:**
- Usar estilos similares en todas las imágenes
- Mantener proporciones y escala
- Usar colores temáticos por reino
- Considerar agregar filtros o efectos sutiles

✅ **Para mejor rendimiento:**
- Optimizar tamaño de archivo (200-300 KB máximo por imagen)
- Usar herramientas como TinyPNG
- Convertir JPEG grandes a PNG comprimido

✅ **Para mejor UX:**
- Asegurar que la imagen represente bien la palabra
- Evitar ambigüedades visuales
- Considerar agregar pequeñas etiquetas en corner

---

## 📞 CONTACTO Y SOPORTE

Si tienes problemas al agregar las imágenes:
1. Revisar este documento primero
2. Verificar la consola de errores
3. Revisar logs en dispositivo Android

---

**¡Listo para agregar tus imágenes!** 🎉

Recuerda: Las imágenes son fundamentales para la experiencia del jugador, así que elige cuidadosamente imágenes que sean claras, atractivas y representativas de cada palabra.

