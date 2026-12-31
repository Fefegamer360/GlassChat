# GlassChat

Skin local de estilo iOS 26 / Liquid Glass para la lista de chats de WhatsApp en Android 13+.

## Compilar
GitHub Actions compila automáticamente el APK debug en cada push a `main`. El artefacto aparece en **Actions → Android CI → Artifacts**.

## Permisos
1. Instalar el APK.
2. Habilitar el servicio de accesibilidad GlassChat.
3. Abrir WhatsApp.

El servicio lee los nodos visibles de WhatsApp y dibuja una capa local. No usa Internet ni envía ni almacena mensajes. La extracción de chats es heurística y puede variar según la versión de WhatsApp.

## Interacción
- Tocar un chat intenta activar el nodo real de WhatsApp.
- Deslizar la lista envía una acción de scroll a WhatsApp.
- Mantener pulsado **Chats** desactiva la skin hasta salir y volver a abrir WhatsApp.

## Stack
Kotlin, Jetpack Compose, minSdk 33, compileSdk 35, AGP 8.7.3, Backdrop 2.0.1.
