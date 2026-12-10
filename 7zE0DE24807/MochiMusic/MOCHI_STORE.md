# Mochi Store (fase inicial)

Mochi Store permite consultar un manifiesto JSON alojado en GitHub y descargar paquetes de datos dentro del almacenamiento privado de MochiMusic. No instala APKs ni carga código Kotlin/DEX descargado.

## Formato del manifiesto

Publica un archivo JSON y pega su URL `https://raw.githubusercontent.com/...` en Ajustes > Mochi Store:

```json
{
  "schemaVersion": 1,
  "packs": [
    {
      "id": "amoled_theme_pack",
      "name": "Temas AMOLED",
      "description": "Colección de paletas AMOLED",
      "version": "1.0.0",
      "type": "theme",
      "downloadUrl": "https://raw.githubusercontent.com/USUARIO/REPO/main/packs/amoled.json",
      "sha256": "HASH_SHA256_HEXADECIMAL_OPCIONAL"
    }
  ]
}
```

Tipos de paquete aceptados actualmente: `theme`, `preset`, `metadata` y `data`. Cada descarga se limita a 2 MB; el manifiesto a 1 MB. Si se incluye `sha256`, se valida antes de guardar. Los archivos se guardan en `files/mochi-store/` dentro del espacio privado de la app.

## Importante

Esta primera fase implementa catálogo, descarga, validación básica y almacenamiento de paquetes. Aún no aplica automáticamente paletas, presets u otras funciones desde esos archivos; para eso hay que conectar cada tipo de paquete con su correspondiente lector en la app. Las funciones nativas nuevas requieren una actualización firmada de MochiMusic. No se ejecuta código arbitrario remoto.
