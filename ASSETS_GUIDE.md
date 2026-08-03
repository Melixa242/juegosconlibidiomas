# Guía de Assets (Imágenes, Sonidos, etc.)

## Estructura de directorios para assets

Las imágenes, sonidos y otros recursos deben colocarse en:

```
android/src/main/assets/
├── images/
│   ├── splash.png          (imagen del splash screen)
│   ├── menu_background.png (fondo del menú principal)
│   ├── battle_background.png (fondo de batalla)
│   ├── guardian.png        (imagen del guardián)
│   └── player.png          (imagen del jugador)
├── sounds/
│   ├── correct.ogg         (sonido respuesta correcta)
│   ├── wrong.ogg           (sonido respuesta incorrecta)
│   └── background.ogg      (música de fondo)
└── fonts/
    └── font.fnt            (fuente personalizada, opcional)
```

## Cómo usar las imágenes en el código

### 1. Cargar imagen en WordBattleScreen:
```java
Texture guardianImage = new Texture(Gdx.files.internal("images/guardian.png"));
```

### 2. Dibujar imagen en render():
```java
game.batch.begin();
game.batch.draw(guardianImage, x, y, width, height);
game.batch.end();
```

### 3. Liberar recursos en dispose():
```java
guardianImage.dispose();
```

## Ejemplo completo para WordBattleScreen

Puedes reemplazar el código de render() actual con algo como:

```java
@Override
public void render(float delta) {
    Gdx.gl.glClearColor(0.12f, 0.04f, 0.28f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

    game.batch.begin();
    
    // Dibujar fondo
    game.batch.draw(battleBg, 0, 0, w, h);
    
    // Dibujar guardián
    game.batch.draw(guardianImage, w/2 - 50, h - 150, 100, 100);
    
    // Texto encima
    font.draw(game.batch, "Guardian HP: " + guardianHP, 20, h - 30);
    
    game.batch.end();
    
    // ... resto del código
}
```

## Notas importantes

- **Formatos recomendados:**
  - Imágenes: PNG (transparencia), JPG (sin transparencia)
  - Audio: OGG (Vorbis), MP3, WAV
  
- **Tamaño:** Mantén las imágenes a una resolución razonable (máx 2048x2048 para rendimiento)

- **Densidad:** Para Android, considera crear versiones mdpi, hdpi, xhdpi si necesitas optimización

- **En Linux/Mac:** Usa `/` en rutas; en Windows usa `\` o `/` (LibGDX acepta ambos)

## Paso a paso para añadir una imagen

1. Copia tu imagen (ej: `guardian.png`) a: `android/src/main/assets/images/`
2. En el código Java:
   ```java
   Texture texture = new Texture(Gdx.files.internal("images/guardian.png"));
   ```
3. Dibuja en render():
   ```java
   game.batch.draw(texture, x, y, width, height);
   ```
4. Limpia en dispose():
   ```java
   texture.dispose();
   ```

¡Listo!

