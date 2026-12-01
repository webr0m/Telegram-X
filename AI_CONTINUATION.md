# Telegram X - Estado y continuación

## Estado actual
- Rama: feature/official-flows
- Commit de producto de beta.407: `8a4889c17c21aaeeb184ffedabd1e203b6625b81`; el commit de documentación va después sin mover el tag.
- Último release publicado: beta.407 (prerelease, arm64-v8a y x64); ver sección «Lote publicado beta.407».
- URL release: https://github.com/webr0m/Telegram-X/releases/tag/beta.407
- beta.408 existe **sólo en local**: el commit de producto es `a19ac4f280e5f218b832e88778e93012e27fd372` y la documentación son los commits que van detrás de él en `feature/official-flows` —enuméralos con `git log --oneline a19ac4f2..HEAD` en vez de copiar una lista, porque la lista crece con cada nota—; nada empujado y sin release. Cuánto va por delante de `origin/feature/official-flows` se mide igual (`git rev-list --count origin/feature/official-flows..feature/official-flows`): fijar el número lo deja desmentido. La autorización de publicar se canceló y cada push necesita su OK propio.
- Canal de actualizaciones: GitHub Releases de `webr0m/Telegram-X`, incluyendo prereleases; la configuración queda en `local.properties` y `BuildConfig`.
- Trabajo entregado: inventario cerrado de mensajes no compatibles, 109 rutas explícitas de `MessageContent`, resúmenes semánticos con privacidad, pago nativo sólo cuando TDLib lo permite, Instant View 36/36 PageBlocks y 31/31 RichTexts, `CopyText` inline, regalos firmados de marketplace, encuestas de una opción, cumpleaños cercanos, selector inline tolerante a fallos, calendario de mensajes del chat, fact checks inline, administración de mensajes de bienvenida, repetición de mensajes programados, efectos de mensaje en el compositor y efecto en el reenvío suelto de la hoja de compartir.
- Fecha de entrega: 2026-11-30 (UTC).
- Revisiones publicadas: beta.397 corrige mensajes estructurados/RichText/Instant View; beta.398 añade mensaje y visibilidad a regalos de reventa; beta.399 admite encuestas y quizzes de una opción; beta.400 incorpora cumpleaños cercanos; beta.401 aísla fallos del selector inline; beta.402 añade el calendario de mensajes accesible; beta.403 muestra los fact checks de Telegram bajo el texto del mensaje; beta.404 integra la lista y administración de mensajes de bienvenida; beta.405 permite repetir un mensaje programado cada día, semana, mes, trimestre, semestre o año; beta.406 deja elegir y enviar un efecto de mensaje en los cinco caminos de salida del compositor, con el id viajando en el borrador; beta.407 ofrece esa misma elección al reenviar un solo mensaje desde la hoja de compartir. beta.408 (reproduce la animación del efecto en el chat) está cerrada en local pero **sin publicar**.
- Siguiente trabajo autorizado: seguir el orden recomendado, publicando una beta por mejora cerrada. La animación local del efecto ya está escrita, compilada, verificada en APK y probada en arranque (beta.408, sección más abajo); lo que queda para cerrarla es **publicarla**, y eso pide un OK explícito porque el anterior quedó cancelado. Después: decidir si el reenvío hecho desde el propio chat (`ui/MessagesController.java`, ruta sin hoja de compartir) merece su propia fila —el reenvío de la hoja está cerrado en `ui/ShareController.java:3415-3420`— y seguir con passkeys.
- Cambios pendientes locales no relacionados: submódulos app/jni/tgvoip/... y app/thirdparty/androidx-media/..., más gradle/wrapper/gradle-wrapper.jar. No tocarlos.

## Corrección del actualizador (2026-11-28, publicada en beta.395)

- Causa raíz: `GitHubUpdateClient.Version.isNewerThan` construía `current` con el candidato y `candidate` con la versión instalada. Por eso beta.394 nunca superaba beta.393 y la app respondía que no había actualizaciones.
- Corrección: `app/src/main/java/org/thunderdog/challegram/util/GitHubUpdateClient.java:543-552` compara ahora el candidato contra la versión actual; una estable sigue superando a una beta con la misma base.
- Regresión reproducida antes del cambio y aprobada después: `D:/Descargas/tgx update/check-github-update-version.py`, 9/9 invariantes de orden numérico, beta y base.
- Selección real contra la API de GitHub: `D:/Descargas/tgx update/check-github-update-selection.py`, 8/8 invariantes; beta.393 selecciona beta.394 para ARM64 y x64, rechaza ABI ausente y elige la versión más nueva aunque la API llegue en orden inverso.
- Compilación de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 1m 30s`, 470 tareas (21 ejecutadas, 449 actualizadas); registro `D:/Descargas/tgx update/build-github-updater-comparator-fix.log`.
- APK ARM64 publicado: `D:/Descargas/tgx update/tgx-beta-1834-395-release/TGX-Example-0.29.2.1834-beta.395-arm64-v8a-debug.apk`; 99.790.379 bytes; SHA-256 `d98b334412065af0160b0dd27e43b52455604cab4d9900325b9ad8972aa00d3b`.
- APK x64 publicado: `D:/Descargas/tgx update/tgx-beta-1834-395-release/TGX-Example-0.29.2.1834-beta.395-x64-debug.apk`; 106.943.502 bytes; SHA-256 `3227dc5bd2368201aca3512fb6f0286bdd9fbb28c2f32574b9d652a93ab9b67b`.
- Ambos APK: `org.example.tgx`, `versionName` beta.395, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto y firma V2 válida con el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`.
- Incluida en el commit de producto `3acb701a5d4d3c1575b76df47cc750b8712569a2`, el tag anotado `beta.395` y el prerelease publicado. Quien tenga beta.393 o beta.394 con el comparador roto debe instalar beta.395 manualmente antes de probar el siguiente ciclo automático.
- Validación preliminar en el AVD `wrgram-test` con GPU del host: la x64 beta.395 instalada persistió; `am start -W` devolvió `Status: ok`, `LaunchState: WARM` y `TotalTime: 1882`; PID 1723, `MainActivity` en primer plano, `AuthorizationStateReady` y sin crashes ni errores del actualizador en el búfer filtrado. No se hicieron capturas ni interacciones con la lista de chats.
- El ciclo automático completo sigue pendiente: beta.395 es la release publicada más nueva; hace falta una release posterior para probar detección, descarga e instalación desde beta.395.

## Lote — superficies visuales decorativas (2026-11-28, publicado en beta.395)

- Selección tras reevaluar la shortlist: `PlaybackSpeedLayout` y `CameraButton` quedan diferidos por requerir acciones/estados de gestos; `PageBlockFile` era el siguiente hueco semántico, con un binding acotado en `CustomResultView`.
- `LickView`, `CustomTextureView`, `CameraTextureView` e `ImageReceiverView` son hojas puramente visuales. Sus constructores usan ahora `View.IMPORTANT_FOR_ACCESSIBILITY_NO`: `widget/LickView.java:16`, `texture/CustomTextureView.java:35`, `ui/camera/CameraTextureView.java:31` y `widget/ImageReceiverView.java:35`.
- Seis inserciones y cero eliminaciones en producto; sólo dos imports de `View` y cuatro llamadas. Sin strings, hijos, descripciones, listeners, acciones ni cambios de pintado, medida, ratio, alpha, overlays o ciclo de vida. No se usa `NO_HIDE_DESCENDANTS`.
- Auditoría estática de preservación: 29/29 invariantes; fuentes comparadas con `HEAD`, marker único e inmediato después de `super`, hojas sin `addView`, sin interacción/descripciones y diff exacto.
- Compilación de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs` con JDK 25: `BUILD SUCCESSFUL in 1m 15s`, 459 tareas (16 ejecutadas, 1 desde caché, 442 actualizadas); registro `D:/Descargas/tgx update/build-decorative-surfaces-a11y.log`.
- `git diff --check` limpio; submódulos y wrapper conservan sus cambios previos ajenos. Este lote quedó incluido en beta.395.
- TalkBack pendiente en introducción, preview de cámara, vídeo circular principal/PiP y consumidores de `LickView`: comprobar que no queden nodos vacíos o duplicados sin ocultar controles hijos.

## Lote — PageBlockFile/CustomResultView (2026-11-28, publicado en beta.395)

- `SettingsAdapter.java:1490` conserva ahora el wrapper `PageBlockFile` y llama a `CustomResultView.setPageBlockFile`; el camino directo para `InlineResult` y `null` sigue usando `setInlineResult`, eliminando cualquier metadato de bloque al reciclar la vista.
- `PageBlockFile.java:74` (`getAccessibilityLabel`) construye una etiqueta localizada con título y subtítulo disponibles, tipo `Audio`/`Voice` y acción `Play`/`Pause`. En notas de voz se omite el título genérico `Audio` para evitar «Voice, Audio»; un título significativo se conserva. No se usan strings nuevos. (Re-apuntado en beta.408: decía línea 69, que había quedado en la línea en blanco del método vecino `getFile()`.)
- `InlineResultCommon.java:278` expone el subtítulo mutable de forma segura para voz y `InlineResultCommon.java:282` consulta el estado real de `FileProgressComponent`; no se usa `getTrackSubtitle()` en voz porque su campo `audio` es nulo.
- `FileProgressComponent.java:121` añade un listener opcional de reproducción, nulo por defecto, y `FileProgressComponent.java:371` expone `isPlaying()`. `InlineResultCommon.java:286` sólo activa el listener y los anuncios para resultados procedentes de `PageBlockFile`.
- Los cambios de descripción y de reproducción emiten `TYPE_WINDOW_CONTENT_CHANGED` únicamente cuando cambia el texto/estado y sólo hacia las vistas adjuntas del resultado. `CustomResultView.java:66` añade el índice de selección a la etiqueta sin sustituir los metadatos y mantiene `checkable`/`checked`.
- La activación accesible conserva la ruta nativa `CustomResultView` → `InstantViewController.onClick` → `PageBlockFile.onClick` → `TGPlayerController.playPauseMessage`. No se añadieron acciones, ocultamientos ni overrides de clic.
- Auditoría reproducible: `D:/Descargas/tgx update/audit-page-block-file-a11y.py`, 58/58 invariantes; compara métodos preservados con `HEAD`, comprueba reciclaje, alcance de eventos, listener opcional y rutas de activación. Los métodos reales de etiqueta compilan en un arnés JVM aislado y superan seis casos: audio play/pause, subtítulo vacío, voz con título genérico/real y localización.
- Compilación de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs` con JDK 25: `BUILD SUCCESSFUL in 58s`, 459 tareas (16 ejecutadas, 443 actualizadas); registro `D:/Descargas/tgx update/build-page-block-file-a11y.log`. Auditoría en `D:/Descargas/tgx update/audit-page-block-file-a11y.log`.
- `git diff --check` limpio; cinco ficheros de producto, 97 inserciones y 4 eliminaciones. Submódulos y wrapper conservan sus cambios previos ajenos. Este lote quedó incluido en beta.395.
- TalkBack pendiente en una Instant View con audio y nota de voz: anuncio inicial, transición Play/Pause, subtítulo de descarga, índice de selección y reciclaje a un resultado inline genérico. No se hicieron capturas ni interacciones con la lista de chats.

## Lote — SwirlView (2026-11-28, publicado en beta.395)

- El mapeo confirmó dos instancias reales, ambas en `PasscodeController`: el acceso secundario a biometría y el icono principal del modo biométrico. `OFF` sólo oculta el drawable y `ON` sólo muestra la huella; ninguno significa «desactivado» ni «autenticado», y `ERROR` también puede representar cancelación. Por eso `OFF`/`ON` conservan la etiqueta existente `passcode_biometrics` sin estado adicional ni anuncios de transición.
- `app/src/main/java/org/thunderdog/challegram/widget/SwirlView.java:49` expone el mensaje exacto sólo al enfocar en `ERROR`: `stateDescription` en API 30+ y descripción consolidada con la acción en versiones anteriores. `SwirlView.java:78` recibe y guarda el `CharSequence` del consumidor; `SwirlView.java:132` lo borra al salir de `ERROR`. No se usa `BiometricsError` como error genérico, no se modifica el `contentDescription` de la vista y no se añaden live regions ni eventos automáticos.
- `app/src/main/java/org/thunderdog/challegram/ui/PasscodeController.java:1266` hace un único `announceForAccessibility(error)` en la rama de tooltip, que es sólo visual para accesibilidad. La rama de toast conserva su salida estándar sin duplicar el anuncio. `PasscodeController.java:1276` y `PasscodeController.java:1279` pasan el mensaje y `isFatal` a ambas instancias; el clic nativo, la selección excluyente tooltip/toast y la máquina de estados se preservan.
- Auditoría reproducible: `D:/Descargas/tgx update/audit-swirl-view-a11y.py`, 43/43 invariantes en `D:/Descargas/tgx update/audit-swirl-view-a11y.log`. Compara el diff completo normalizado con `HEAD`, verifica que el nodo delega primero en `ImageView`, que no hay anuncios desde el widget y que sólo cambia la rama accesible del tooltip. Dos arneses JVM con los métodos reales superan ocho casos de nodo accesible y 19 de estado, incluidos restauración no fatal, error fatal, mensaje repetido, limpieza, retardo y drawables.
- Compilación de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs` con JDK 25: `BUILD SUCCESSFUL in 34s`, 459 tareas (16 ejecutadas, 443 actualizadas); registro `D:/Descargas/tgx update/build-swirl-view-a11y.log`.
- `git diff --check` limpio; dos ficheros de producto, 23 inserciones y 3 eliminaciones. Submódulos y wrapper conservan sus cambios previos ajenos. Este lote quedó incluido en beta.395.
- TalkBack pendiente en bloqueo por PIN y modo biométrico: foco en `OFF`/`ON`, error no fatal y restauración, error fatal, anuncio único con tooltip, ruta de toast sin duplicado y mensaje exacto al volver a enfocar. El fallback API anterior a 30 queda cubierto por arnés, no por dispositivo. No se hicieron capturas ni interacciones con la lista de chats.

## Lote — botón de emoji del chat (2026-11-29, publicado en beta.395)

- `MessagesController.java:1168` crea el botón con una descripción accesible desde el primer momento. `MessagesController.java:14903` centraliza icono y nombre en `setEmojiButtonIcon`, reutilizando exactamente el patrón ya publicado de `ShareController`.
- La acción accesible refleja el estado real: cerrado sin selección → «Open emoji keyboard»; cerrado con selección o formato → «Open text formatting»; abierto mostrando el teclado → «Show keyboard»; abierto mostrando emoji → «Close emoji keyboard». Se reutilizan los cuatro recursos localizados existentes y no se añaden strings.
- Las seis escrituras del icono pasan por el helper: creación, las dos ramas de apertura, cierre forzado, cierre normal y cambio de selección. `MessagesController.java:10970` conserva `toggleEmojiKeyboard`, `MessagesController.java:1171` el listener nativo y la rama de clic `R.id.msg_emoji` sigue llamando al mismo método.
- El icono se aplica siempre; `TYPE_WINDOW_CONTENT_CHANGED` se emite sólo si cambia la descripción. No se añaden `announceForAccessibility`, live regions, acciones, ocultamientos ni cambios de visibilidad, teclado, gestos o layout.
- Auditoría reproducible: `D:/Descargas/tgx update/audit-emoji-button-a11y.py`, 38/38 invariantes en `D:/Descargas/tgx update/audit-emoji-button-a11y.log`. El diff completo normalizado vuelve a `HEAD`; los métodos de apertura/cierre/selección se comparan con la base y un arnés JVM con los métodos reales supera 33 casos de estado, icono, descripción y eventos.
- Compilación de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs` con JDK 25: `BUILD SUCCESSFUL in 2m`, 470 tareas (16 ejecutadas, 454 actualizadas); registro `D:/Descargas/tgx update/build-emoji-button-a11y.log`.
- `git diff --check` limpio; un fichero de producto, 24 inserciones y 6 eliminaciones. Submódulos y wrapper conservan sus cambios previos ajenos. Este lote quedó incluido en beta.395.
- TalkBack pendiente en el compositor: nombre inicial, selección de texto que cambia a formato, apertura de emoji/teclado, cierre con y sin selección y ausencia de anuncios repetidos al conservar la misma acción. No se hicieron capturas ni interacciones con la lista de chats.

## Objetivo original
Implementar integraciones faltantes de Telegram X frente a Telegram oficial, subirlas a GitHub y generar releases. Luego se eligió Accesibilidad/TalkBack como integración grande y se avanzó en lotes pequeños, compilando, commiteando, pusheando y publicando release por cada lote.

Regla de continuación: no crear commits, pushes, tags ni releases sin autorización explícita del owner para ese lote. Un OK para un lote anterior no arrastra al siguiente.

## Integraciones grandes completadas
1. Mini Apps:
   - web_app_share_to_story
   - web_app_verify_age
   - Resize_frame
   - Commit: d6235939
   - Release: beta.309
2. App shortcuts estáticos:
   - app/src/main/res/xml/shortcuts.xml
   - manifest meta-data
   - Commit: 7889e1b9
   - Release: beta.310
3. PiP de llamadas:
   - CallActivity, CallController
   - Commits: 9978c468, 15c1d4bb
   - Releases: beta.311, beta.312

## Accesibilidad/TalkBack completada
Se realizaron 81 commits con prefijo feat(a11y). beta.392, beta.393, beta.394 y beta.395 están commiteados, pusheados y publicados con ambos ABI; beta.393 añadió el actualizador automático desde GitHub Releases y beta.395 corrigió su comparador. beta.396 cerró el inventario de mensajes no compatibles y el dispatcher de Instant View. Patrón usado por lote:
1. Editar una o pocas vistas.
2. Compilar:
   ``powershell
   $env:JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.5.102-hotspot"
   $env:PATH="C:\Program Files\Microsoft\jdk-25.0.5.102-hotspot\\bin;C:\Program Files\Microsoft\jdk-25.0.5.102-hotspot\bin;C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot\bin;C:\WINDOWS\system32;C:\WINDOWS;C:\WINDOWS\System32\Wbem;C:\WINDOWS\System32\WindowsPowerShell\v1.0\;C:\WINDOWS\System32\OpenSSH\;C:\Program Files\PuTTY\;C:\Program Files\dotnet\;C:\Program Files (x86)\cloudflared\;C:\Windows\System32\Scripts\;C:\Program Files\Git\cmd;C:\Program Files\GitHub CLI\;C:\Program Files\Calibre2\;C:\Program Files\nodejs\;C:\Program Files\Cloudflare\Cloudflare WARP\;C:\Users\ridro_nr05yut\AppData\Local\Programs\gitleaks;C:\Users\ridro_nr05yut\.cargo\bin;C:\Users\ridro_nr05yut\AppData\Local\Programs\Streamlink\bin;C:\WINDOWS\system32;C:\WINDOWS;C:\WINDOWS\System32\Wbem;C:\WINDOWS\System32\WindowsPowerShell\v1.0\;C:\WINDOWS\System32\OpenSSH\;C:\Program Files\PuTTY\;C:\Program Files\dotnet\;C:\Program Files (x86)\cloudflared\;C:\Windows\System32\Scripts\;C:\Program Files\Git\cmd;C:\Program Files\GitHub CLI\;C:\Users\ridro_nr05yut\AppData\Local\Programs\Python\Python313;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WindowsApps;C:\Users\ridro_nr05yut\instl\teldrive;C:\Users\ridro_nr05yut\.installer\bin;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WindowsApps;C:\Users\ridro_nr05yut\AppData\Local\Programs\Microsoft VS Code\bin;C:\Users\ridro_nr05yut\AppData\Local\GitHubDesktop\bin;C:\Program Files\socialstream;C:\Users\ridro_nr05yut\AppData\Local\Programs\DockerDesktop\resources\bin;C:\Users\ridro_nr05yut\AppData\Local\Programs\Ollama;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\CaddyServer.Caddy_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Users\ridro_nr05yut\.dotnet\tools;C:\Users\ridro_nr05yut\AppData\Local\Programs\Microsoft VS Code\bin\copilot-shim;C:\Users\ridro_nr05yut\AppData\Roaming\npm;C:\Users\ridro_nr05yut\AppData\Local\Programs\glab;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\aria2.aria2_Microsoft.Winget.Source_8wekyb3d8bbwe\aria2-1.37.0-win-64bit-build1;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\nilaoda.N_m3u8DL-RE_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\DenoLand.Deno_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\yt-dlp.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-N-127043-g5a54fcf75e-win64-gpl\bin;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\yt-dlp.yt-dlp_Microsoft.Winget.Source_8wekyb3d8bbwe"
   cd D:\Descargas\tgx
   .\gradlew :app:assembleLatestDebug '-Pabi=arm64' '-PbetaVersionSuffix=-beta.NNN' --offline
   ``
3. Commit y push (sólo con autorización explícita del owner para beta.NNN):
   ``powershell
   git add <archivos>
   git commit -m "feat(a11y): ..."
   git push origin feature/official-flows
   ``
4. Release prerelease:
   ``powershell
   gh release create beta.NNN "app/build/outputs/apk/latest/debug/TGX-Example-0.29.2.1834-beta.NNN-arm64-v8a-debug.apk" --repo webr0m/Telegram-X --title "beta.NNN" --notes "..." --prerelease
   ``

APK esperado:
- app/build/outputs/apk/latest/debug/TGX-Example-0.29.2.1834-beta.NNN-arm64-v8a-debug.apk

Patrones de accesibilidad usados:
- Describir vistas custom con onInitializeAccessibilityNodeInfo y info.setText(...).
- Marcar vistas puramente visuales con setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO).
- Exponer estados con info.setCheckable(true), info.setChecked(...).
- Agregar texto a botones/iconos con setContentDescription(...).
- Usar strings existentes de strings.xml cuando conviene (AccessibilityClose, AccessibilityEdit, etc.).
- Para vistas con texto propio (TextView), normalmente no hace falta tocarlas.

Archivos principales tocados:
- app/src/main/java/org/thunderdog/challegram/component/chat/...
- app/src/main/java/org/thunderdog/challegram/component/attach/...
- app/src/main/java/org/thunderdog/challegram/component/user/...
- app/src/main/java/org/thunderdog/challegram/component/base/...
- app/src/main/java/org/thunderdog/challegram/component/sticker/...
- app/src/main/java/org/thunderdog/challegram/component/inline/...
- app/src/main/java/org/thunderdog/challegram/component/passcode/...
- app/src/main/java/org/thunderdog/challegram/mediaview/...
- app/src/main/java/org/thunderdog/challegram/widget/...
- app/src/main/java/org/thunderdog/challegram/charts/...
- app/src/main/res/values/strings.xml

## Commits de accesibilidad
- 12f90430 feat(a11y): add content descriptions to send and record buttons
- 731bd283 feat(a11y): add content descriptions to attach/camera/schedule/commands/silent buttons
- aa408967 feat(a11y): add content description to call close button
- 80e2f766 feat(a11y): announce message sent via TalkBack
- e0c8c5b9 feat(a11y): expose chat titles to accessibility services
- 6472d62a feat(a11y): describe messages with sender and preview
- 92165638 feat(a11y): describe profile header actions
- 228f47aa feat(a11y): announce recording start
- 2e46f07f feat(a11y): announce call states
- 6129aa81 feat(a11y): mark avatars as decorative
- b779ffd4 feat(a11y): expose setting rows to TalkBack
- 2fec66bd feat(a11y): expose user rows to TalkBack
- 5269a6d2 feat(a11y): expose drawer items to TalkBack
- 5b1639c0 feat(a11y): expose detached chat header to TalkBack
- bd4ed981 feat(a11y): expose toggler state to TalkBack
- c43df115 feat(a11y): expose checkbox state to TalkBack
- 8a729ccd feat(a11y): expose radio state to TalkBack
- bb358ede feat(a11y): describe call control button
- 7adf1ade feat(a11y): describe forum topics to TalkBack
- ada6146c feat(a11y): describe overlay FABs
- d30f72c7 feat(a11y): describe chat floating buttons
- dc8b9c97 feat(a11y): describe emoji keyboard circle button
- bf243b01 feat(a11y): describe map controls
- 6ed71e4e feat(a11y): describe password next button
- b35288b8 feat(a11y): describe create topic button
- 9f1db31e feat(a11y): describe theme button
- 641c335a feat(a11y): describe chat folders close button
- d7af7f6c feat(a11y): describe location map button
- b8d79a06 feat(a11y): expose silent toggle to TalkBack
- 15756bb6 feat(a11y): expose chat bottom bar to TalkBack
- e051a316 feat(a11y): mark message overlay as decorative
- df01ba95 feat(a11y): mark double image as decorative
- 06fbdc3d feat(a11y): describe emoji to TalkBack
- 3eec91d7 feat(a11y): describe join requests bar to TalkBack
- ebb31267 feat(a11y): mark gif view as decorative
- 0a8045ea feat(a11y): mark wallpaper as decorative
- cbba2624 feat(a11y): expose media check circle to TalkBack
- c98e6b79 feat(a11y): describe play pause button to TalkBack
- eec34361 feat(a11y): describe edit button to TalkBack
- 1fd5bec8 feat(a11y): mark buffering progress as decorative
- e70eb61c feat(a11y): mark media other view as decorative
- 8a798c9e feat(a11y): describe pin pad buttons to TalkBack
- 9a7c3fba feat(a11y): mark location point as decorative
- df8df926 feat(a11y): mark gallery image as decorative
- de6926fe feat(a11y): mark sticker thumbnail as decorative
- ede183f4 feat(a11y): mark radial progress as decorative
- 88328483 feat(a11y): mark charts as decorative
- 79caac95 feat(a11y): mark tooltip overlay as decorative
- 333dad73 feat(a11y): mark bubble wrap as decorative
- 6aecb647 feat(a11y): include unread count in chat description
- 43b44ca8 feat(a11y): describe voice video button state to TalkBack
- 89312313 feat(a11y): mark sticker preview as decorative
- 4ea33d49 feat(a11y): describe media cell to TalkBack
- 6f71dd38 feat(a11y): describe media thumbnail to TalkBack
- f376b3c4 feat(a11y): mark media cell image as decorative
- 1aab07ea feat(a11y): mark media subsampling image as decorative
- cc02b224 feat(a11y): describe location place row to TalkBack
- da1c06ea feat(a11y): describe sender button to TalkBack
- 620cb1b1 feat(a11y): describe pinned messages bar controls
- 455ab8ff feat(a11y): describe message preview and color tone
- 20f14883 feat(a11y): cover remaining custom views
- 8aae7db0 feat(a11y): describe counters, commands anchor and progress
- ae4c061c feat(a11y): label top bar, filter values and colors
- d9b8f233 feat(a11y): describe blur options and camera cell
- d85fcf2c feat(a11y): label reply bar actions and chart decorations
- a8dde6c6 feat(a11y): mark progress spinners as decorative
- 6e034975 feat(a11y): describe check view and media bottom bar
- 8b413135 feat(a11y): mark overlay, separator and record background decorative
- b3a08c7c feat(a11y): announce voip rating value
- e6e84cc1 feat(a11y): label wallpaper blur and suggested chats
- 19fb3409 feat(a11y): label setting stupid view
- 9e66b7a2 feat(a11y): describe color palette hue
- fd284506 feat(a11y): label chat folder icons
- 657eb4a2 feat(a11y): mark more decorative views
- 6bdd57a0 feat(a11y): label drawing canvas and emoji section
- 50c078b8 feat(a11y): describe slider and decorative brightness icon
- 8991a792 feat(a11y): mark gear view decorative
- e401129a feat(a11y): mark force touch view decorative
- a4f87f9e feat(a11y): label link preview toggle
- 9733f333 feat(a11y): label search, camera and biometrics controls

## Candidatos restantes del escaneo amplio
El escaneo amplio anterior encontró 113 archivos custom con extends View/ViewGroup/... sin marcadores de accesibilidad. El lote beta.392 cubre cuatro de esos candidatos (ViewPagerPositionView, CameraBlurView, WebsiteEmptyImageView y CircleCounterBadgeView); la lista siguiente conserva los 26 restantes de la shortlist anterior y debe reejecutarse antes de darla por una medición actual:
- app\src\main\java\org\thunderdog\challegram\widget\NoScrollTextView.java (35 lines)
- app\src\main\java\org\thunderdog\challegram\ui\SingleViewAdapter.java (40 lines)
- app\src\main\java\org\thunderdog\challegram\widget\AnimatedView.java (43 lines)
- app\src\main\java\org\thunderdog\challegram\ui\MiniAppViewport.java (44 lines)
- app\src\main\java\org\thunderdog\challegram\widget\LickView.java (47 lines)
- app\src\main\java\org\thunderdog\challegram\widget\SparseDrawableView.java (48 lines)
- app\src\main\java\org\thunderdog\challegram\component\RelativeSessionLayout.java (49 lines)
- app\src\main\java\org\thunderdog\challegram\widget\SparseDrawableViewGroup.java (50 lines)
- app\src\main\java\org\thunderdog\challegram\navigation\MenuMoreWrapAbstract.java (54 lines)
- app\src\main\java\org\thunderdog\challegram\widget\CustomImageView.java (60 lines)
- app\src\main\java\org\thunderdog\challegram\data\BaseComponent.java (63 lines)
- app\src\main\java\org\thunderdog\challegram\v\MaxHeightScrollView.java (66 lines)
- app\src\main\java\org\thunderdog\challegram\data\PageBlockSimple.java (67 lines)
- app\src\main\java\org\thunderdog\challegram\navigation\ContentRelativeLayout.java (75 lines)
- app\src\main\java\org\thunderdog\challegram\texture\CustomTextureView.java (83 lines)
- app\src\main\java\org\thunderdog\challegram\component\chat\AttachLinearLayout.java (84 lines)
- app\src\main\java\org\thunderdog\challegram\widget\ImageReceiverView.java (85 lines)
- app\src\main\java\org\thunderdog\challegram\widget\EmojiEditText.java (85 lines)
- app\src\main\java\org\thunderdog\challegram\navigation\ComplexScrollView.java (86 lines)
- app\src\main\java\org\thunderdog\challegram\component\chat\MessagesLayout.java (87 lines)
- app\src\main\java\org\thunderdog\challegram\data\PageBlockFile.java (92 lines)
- app\src\main\java\org\thunderdog\challegram\ui\camera\CameraTextureView.java (92 lines)
- app\src\main\java\org\thunderdog\challegram\widget\KeyboardFrameLayoutContent.java (100 lines)
- app\src\main\java\org\thunderdog\challegram\widget\EmbeddableStickerView.java (109 lines)
- app\src\main\java\org\thunderdog\challegram\widget\SwirlView.java (135 lines)
- app\src\main\java\org\thunderdog\challegram\widget\GiftHeaderView.java (123 lines)

Notas sobre candidatos:
- Muchos son bases (SparseDrawableView, AnimatedView, NoScrollTextView) o contenedores; no conviene marcarlos globalmente.
- Algunos son puramente visuales y pueden marcarse decorativos.
- RelativeSessionLayout ya no está bloqueado: expone «Terminate session» con una acción AndroidX compatible y el diálogo de confirmación existente.
- Las filas ricas de `MenuMoreWrap` ya exponen una etiqueta consolidada y el estado de sus checkboxes; su clase base sólo gestiona tamaño y animación y no conviene modificarla globalmente.
- `GiftHeaderView` ya expone su cabecera y descripción en un único nodo accesible, reutilizando el `FormattedText` que pinta y sin anunciar el markdown crudo.
- `MiniAppController` ya oculta de accesibilidad sólo el `MiniAppViewport` host duplicado; conserva el handle «Expand», el `WebView`, sus descendientes y las cuatro vías de expansión.
- `ShareController` ya etiqueta el envío y sincroniza el icono de emoji/formato con la acción accesible real: abrir emoji, abrir formato, cerrar emoji o mostrar el teclado. `MessagesController` aplica ahora el mismo contrato al botón del compositor, incluidos los cambios por selección de texto.
- `ToggleHeaderView2` ya consolida título y subtítulo dibujados con `Canvas`; cubre el filtro global de chats y la cabecera de traducción.
- `HeaderView` restaura la importancia de accesibilidad exacta del menú de vista previa al promoverlo, evitando que sus acciones desaparezcan de TalkBack.
- `LickView`, `CustomTextureView`, `CameraTextureView` e `ImageReceiverView` ya están marcadas como decorativas en el lote publicado de beta.395; son hojas sin contenido ni acciones propias.
- `PlaybackSpeedLayout` y `CameraButton` requieren un lote específico de acciones y estados; no se resuelven con una etiqueta genérica. `PageBlockFile`/`CustomResultView` ya cubre título/subtítulo/tipo/play-pause con un binding acotado y anuncios sólo ante cambios reales.
- `SwirlView` conserva la acción y etiqueta de desbloqueo biométrico; en `ERROR` expone al enfocar el mensaje exacto del consumidor y `PasscodeController` anuncia una sola vez la rama de tooltip inaccesible. `OFF`/`ON` no añaden estados ni anuncios para no duplicar el prompt o sugerir autenticación.

## Bloqueos / decisiones
- No tocar submódulos ni gradle-wrapper.jar.
- Después de PiP se avanzó en accesibilidad y luego en el inventario de mensajes no compatibles; beta.396 publica este último cluster.

## Recomendación para continuar

Prioridad inmediata: continuar el orden de integración autorizado, publicando una beta por mejora cerrada. La repetición de mensajes programados quedó cerrada y publicada en beta.405; seguir con efectos de mensaje y passkeys.

1. Fact checks: completado y publicado en beta.403; el update deja de descartarse, la nota se pinta en el pie de la burbuja, el país sólo aparece si es nombrable y el lector de pantalla la recibe por descripción de contenido.
2. Mensajes de bienvenida: completado y publicado en beta.404; el update rellena una caché por chat, la pantalla nueva lista, previsualiza y administra la lista, y la entrada sólo aparece con el derecho de administrador.
3. Repetición de mensajes programados: completado y publicado en beta.405; la hoja de programación ofrece el periodo, la fila del mensaje lo cambia sin perder la fecha, y la cadencia se lee en el pie del programado.
4. Mantener pendientes las pruebas TalkBack y la instalación automática completa; las comprobaciones estáticas y el smoke de arranque no las sustituyen.

## Lote local beta.408 (2026-12-01 UTC, sin publicar)

Reproducción local de la animación del efecto de mensaje: un mensaje que entra en la lista con `effect_id` pide su efecto a TDLib y pinta la animación TGS sobre la pantalla, centrada en la celda. Es el diferencial visible frente al oficial en este flujo —hasta aquí el efecto sólo viajaba en la orden y lo disparaba el servidor.

- **Estado de la entrega:** commit de producto `a19ac4f280e5f218b832e88778e93012e27fd372` (`feat: play the message effect animation when a message arrives`), cinco ficheros, 109 inserciones y 2 eliminaciones. **Sin empujar, sin tag y sin prerelease**: la autorización de publicar se canceló y un OK de push no arrastra al siguiente lote. Ningún submódulo ni `gradle/wrapper/gradle-wrapper.jar` entraron en el commit; `vkryl/td` y el C++ de TDLib se leyeron pero no se tocaron.
- Contrato medido en TDLib: el esquema separa los dos tipos de efecto —`messageEffectTypeEmojiReaction select_animation:sticker effect_animation:sticker` (`tdlib/source/td/td/generate/scheme/td_api.tl:3535`) y `messageEffectTypePremiumSticker sticker:sticker` (`:3538`)— y `messageEffect` (`:3547`) lleva `static_icon`, `emoji`, `is_premium` y el tipo. Quien decide qué viaja es `tdlib/source/td/td/telegram/ReactionManager.cpp:1219`: la rama de `is_sticker()` (`tdlib/source/td/td/telegram/ReactionManager.h:213-214`, que es `effect_animation_id_ == FileId()`) pasa **sólo** el sticker (`:1221-1223`) y la de reacción de emoji pasa los dos (`:1225-1227`). TDLib fuerza TGS al rellenar el efecto: `get_sticker_format(sticker_id) != StickerFormat::Tgs` aparece dos veces (`tdlib/source/td/td/telegram/ReactionManager.cpp:1367` para el sticker, `:1380` para la animación) y en ambos descarta el id con «Receive effect … in wrong format». Por eso lo jugable es el `effect_animation` del caso emoji-reaction: la animación del caso premium vive en `sticker.full_type.premium_animation` (`tdlib/source/td/td/generate/scheme/td_api.tl:453`), un `file` que no es el `TdApi.Sticker` que esta vía sabe montar.
- El id ya llega con el mensaje: `effect_id` es campo de la clase `message` del esquema y el binding generado lo expone como `TdApi.Message.effectId` (`tdlib/src/main/java/org/drinkless/tdlib/TdApi.java:48329`), así que no hay que pedir nada para saber si un mensaje trae efecto.
- Modelo, `data/TGMessageEffect.java`: el constructor gana un cuarto argumento `@Nullable TdApi.Sticker animation` (`:14`), `from` lo rellena con `effectAnimation(effect.type)` (`:25`) y ese lector (`:30-34`) devuelve `effectAnimation` **sólo** si el tipo es `MessageEffectTypeEmojiReaction`; para el resto, null. Acceso por `animationSticker()` (`:49`).
- Carga, `telegram/Tdlib.java:4605-4622`: `loadMessageEffect(long, RunnableData<TGMessageEffect>)` pide un id suelto y **comparte la caché** `messageEffects` con `loadMessageEffects` (`:4552`), así que un efecto ya visto en la hoja del selector no se vuelve a pedir cuando llega su mensaje. Sin caché manda un `GetMessageEffect` y la entrega es siempre por `UI.post`, con o sin error.
- Disparo, dos sitios y ninguno más: `component/chat/MessagesAdapter.java:537-539`, dentro de la rama `!message.isOld()` que ya marca el mensaje como «being added» —así un chat que se re-pinta no vuelve a jugar un efecto viejo—, y `component/chat/MessagesManager.java:2100-2101`, en la rama en que el mensaje nuevo se fusiona en la última celda (`bottomMessage.combineWith(...)`), donde el id hay que pasarlo a mano porque el `msg` de la celda es el primer mensaje del grupo. La carga en lote del histórico (`addMessages(List, boolean)`) queda fuera a propósito: es una cola de mensajes viejos, no un mensaje que entra.
- Reproducción, `data/TGMessage.java:9515-9580`, enganchada al dibujado en `:2643` junto a `startSetReactionAnimationIfReady()`: los dos banderines y el id (`:9517-9519`) hacen que cada mensaje juegue una sola vez —`scheduleMessageEffectAnimation` (`:9523` y `:9529`) no re-programa lo ya programado ni lo ya jugado—; `playMessageEffectAnimationIfScheduled` (`:9537`) consume el pendiente, sale si `Settings.instance().needReduceMotion()` está activo (`:9546`), lee la posición en pantalla **antes** del salto asíncrono (`:9550-9553`) para no centrar sobre una celda que ya se movió, y monta el overlay (`:9560-9565`) con `ReactionsOverlayView.ReactionInfo.setSticker(animation, true)` (`navigation/ReactionsOverlayView.java:180`, una sola reproducción) y `setPosition(Point, int)` (`:252`); `addOverlay` (`:106-107`) se ocupa de desmontarlo al terminar. El filtro de formato (`:9571-9578`) descarta todo lo que no sea `StickerFormatTgs` porque `GifFile.toFileType` (`loader/gif/GifFile.java:120`) traduce TGS a `TYPE_TG_LOTTIE` (`:41`) y WebM a `TYPE_MPEG4` (`:39`) y lanza contra WEBP. Tamaño `MESSAGE_EFFECT_SIZE_DP = 150f` (`:9580`). Todo va sobre maquinaria existente —el mismo overlay de reacciones y el mismo `TGStickerObj`— y **sin recursos nuevos**: ni cadenas ni ids, así que ninguna cita de `strings.xml` o `ids.xml` se desplaza en este lote.
- Por qué no se llama `pendingMessageEffectId`: ese nombre es el efecto elegido en el compositor (`ui/MessagesController.java:5263-5310`) y viaja a la orden y al borrador. Son estados distintos —uno se decide antes de enviar, el otro se reproduce al recibir— y compartir nombre habría mezclado lo que el compositor guarda con lo que la lista tiene pendiente de pintar.
- Regresiones: `D:/Descargas/tgx update/tgx-message-effect-animation.py` → `== TOTAL 45/45 static checks` y `== TOTAL 17/17 seeds detected by their own predicate`. Las diecisiete semillas siembran las mentiras concretas que este lote podría contar: tipo premium con animación copiada, lector que devuelve la animación sin mirar el tipo, disparo también para mensajes viejos, disparo en la carga en lote del histórico, fusión que no pasa el id, `needReduceMotion` ignorado, formato no-TGS aceptado, posición leída después del salto asíncrono, bandera que permite repetir la animación y caché duplicada fuera de `dataLock`. El lente de beta.406 se ajustó a la par (`== TOTAL 73/73`, `== TOTAL 18/18`): su comprobación de que el modelo no arrastra la animación del caso premium mira ahora el cuerpo de `effectAnimation`, y la propiedad del lote se establece con `btn_sendEffect` / `canSetMessageEffect` / `withMessageEffect` en vez del nombre del tipo, que este batch sí menciona.
- Compilación: los cinco sabores en serie con `--no-parallel --max-workers=1 -PbetaVersionSuffix=-beta.408` → `BUILD SUCCESSFUL in 10m 25s`, 1518 tareas accionables (152 ejecutadas, 1366 actualizadas), registro `D:/Descargas/tgx update/compile-beta-408-flavors.log`; tipos previos en `compile-beta-408-types.log`. Sin `--offline` desde el primer intento, aplicada la nota de beta.407.
- APK: arm64-v8a 99.988.063 bytes, SHA-256 `0ddd37dd7559c7500f5d15904694ac287276832ca19db3d7b475af1247cd20e6`; x64 107.141.186 bytes, SHA-256 `2c1092fe2c213bf792392a350a73259ef5852e82388b54c2dba470471c5c8795`. Los dos tamaños salen idénticos a los de beta.406 y beta.407 —la trampa ya documentada—, así que la prueba de que el lote va dentro es el dex: 41.104 clases, cinco más que beta.407 y las cinco son desugars (`TGMessage$$ExternalSyntheticLambda97`/`98`, `Tdlib$$ExternalSyntheticLambda212`/`213`/`214`) porque el batch no estrena clase. `verify-beta-apks.py` exige además los tres símbolos del lote en el dex (`scheduleMessageEffectAnimation`, `playMessageEffectAnimationIfScheduled`, `messageEffectAnimationSticker`); `loadMessageEffect` se quedó fuera de esa lista por ser prefijo exacto del `loadMessageEffects` de beta.406, que habría pasado sin el lote. Informe `D:/Descargas/tgx update/tgx-beta-1834-408-release/verification.json`.
- Dispositivo: una ráfaga de `D:/Descargas/tgx update/device-burst-smoke.py` sobre el AVD `wrgram-test` (x86_64, levantado antes de necesitarlo con `-gpu swiftshader_indirect -no-boot-anim -no-snapshot-load -no-snapshot-save`): `install -r -t` → `Success`, `versionName=0.29.2.1834-beta.408-x64-debug`, `am start -W` con `Status: ok`, `LaunchState: COLD` y `TotalTime: 7921`, PID 2249 vivo durante la ráfaga, `mCurrentFocus` y `topResumedActivity` = `org.example.tgx/org.thunderdog.challegram.MainActivity`, `AuthorizationStateWaitTdlibParameters` → `AuthorizationStateReady`, y **0** líneas `AndroidRuntime` en la baseline y tras el arranque. El `pidof` diferido a los 6 s cayó con `device 'emulator-5554' not found`: el AVD murió entre las dos llamadas, que es la intermitencia ya medida, y el arnés lo registra como información, no como puerta (`rc=0`). Evidencia en `D:/Descargas/tgx update/tgx-beta-1834-408-release/device-smoke/` (`install.log`, `burst.log`, `pid-after-6s.log`, `verification.json`). Sin capturas y sin tocar la lista de chats: la sesión del AVD es la del dueño.
- Portón de lentes: `== lentes en el corpus 64 · excluidos 1 · con puertas rojas 17 · fallos 0` (`D:/Descargas/tgx update/gate-beta-408-2.log`). El intento anterior quedó en `fallos 2` y era del arnés, no del árbol: el lente nuevo comparaba el árbol sin commitear contra su lista de ficheros —la trampa que dejó escrita beta.406— y dos semillas de TDLib no coincidían literalmente con el C++ (doce espacios ante `LOG(ERROR)` cuando son catorce, y un paréntesis cerrado de menos), así que no se disparaban. Con eso corregido, `fallos 0`. Re-corrido después de comitear esta documentación (`76041bcb`, `32babf80`): `rc=0` y el mismo recuento, con las tres líneas de los lentes de efectos idénticas a la puerta previa (`45/45` + `17/17`, `49/49` + `19/19`, `73/73` + `18/18`) — `D:/Descargas/tgx update/gate-beta-408-3.log`. Aviso de proceso: el primer intento de este re-corrido se lanzó en segundo plano y su log quedó **en una línea** al cortarse el proceso a los diez minutos; la corrida siguiente, con holgura, escribió las 86 líneas. Un log de una puerta truncada no es una puerta verde.
- Límites honestos: **nadie ha visto la animación pintada**. El AVD bajo `swiftshader_indirect` no da capturas y la ráfaga llega hasta el arranque; los 150 dp (`data/TGMessage.java:9580`) y el centrado sobre la celda son decisiones de código, no verificadas visualmente. Los efectos de tipo **premium sticker** quedan sin reproducir: su animación está en `sticker.full_type.premium_animation` y este camino no la carga (`data/TGMessageEffect.java:30-34` la descarta). En un álbum fusionado, o cuando varias celdas comparten contenedor, la animación puede no llegar a dibujarse: el disparo depende de la celda que TDLib entrega como nueva (`component/chat/MessagesAdapter.java:537-539`) y este lote no añade caso para eso. Y nada se ejercitó contra un servidor: ni que un efecto real traiga `effect_animation` en TGS, ni qué hace la cuenta sin Premium.

## Lote publicado beta.407 (2026-11-30 UTC)

Efecto de mensaje en el reenvío suelto de la hoja de compartir. Cierra el hueco que beta.406 dejó dicho: TDLib admite el efecto en un reenvío, pero sólo cuando la orden lleva un id.

- Alcance decidido: la fila entra en el menú háptico de **Enviar** de `ui/ShareController.java`, que es el único reenvío del árbol con una hoja donde elegir algo. El reenvío que se hace desde el propio chat (`ui/MessagesController.java`, sitio B del inventario) no gana selector: heredar el efecto pendiente del compositor sería una regla propia, no una exigencia de TDLib, y el lente lo deja asserted.
- Contrato medido en el C++: `forward_messages` llama al validador con `allow_effect = message_count == 1` (`tdlib/source/td/td/telegram/MessagesManager.cpp:25004-25005`) y `forward_message` con `true` sin condición (`tdlib/source/td/td/telegram/MessagesManager.cpp:24659-24660`); el rechazo sale de `tdlib/source/td/td/telegram/MessageSendOptions.cpp:166-167` (`Can't use message effects in the method`) y la puerta de chat de `:163-164`. La aplicación usa siempre `TdApi.ForwardMessages` —uno y muchos ids por la misma clase, `tdlib/src/main/java/org/drinkless/tdlib/TdApi.java:123401`—, así que el efecto de un reenvío múltiple se caería en el servidor.
- El viaje, que es lo que hace que el lote no sea decoración: `forward_messages_impl` (`tdlib/source/td/td/telegram/MessagesManager.cpp:25035`) construye cada mensaje con las opciones ya validadas (`:25090`, `:25096`, `:25169`, `:25180` pasa `message_send_options` en la posición cuarta), `create_message_to_send` (`tdlib/source/td/td/telegram/MessagesManager.cpp:21065`) escribe `m->effect_id = MessageEffectId(options.effect_id)` en `:21222`, `do_forward_messages` (`tdlib/source/td/td/telegram/MessagesManager.cpp:24568`) lo convierte en `SEND_MESSAGE_FLAG_EFFECT` en `:24621-24623` y se lo pasa a `send_forward_message_query` (`:24628`, firma en `:24637`), que lo entrega al handler en `:24645-24649`.
- Cableado en `ui/ShareController.java`: `import` en `:89`; el catálogo se pide al montar la hoja (`:1179`, sólo con `mode == MODE_MESSAGES`) porque ésta puede ser el primer sitio de una sesión que lo necesita; la fila se añade en `:1208-1217` detrás de `firstMessageEffectTarget()`; el clic (`:1232-1234`) abre la hoja compartida de beta.406 (`TdlibUi.java:9169` es la puerta) con el estado vigente; el estado vive en `:3383-3391` y `firstMessageEffectTarget()` en `:3396-3411` exige un solo mensaje y devuelve el primer chat que admite efecto; el enganche `forwardEffectOptions` (`:3415-3421`) se llama en la posición de opciones de `TD.forwardMessages` (`:3513-3514`).
- Por qué una copia y no el objeto: la hoja comparte `sendOptions` con el comentario que manda junto al reenvío (`:3505`), y `Td.newSendOptions(options)` descarta el campo (`vkryl/td/src/main/kotlin/tgx/td/TdUtils.kt:1834-1857`), así que el id se escribe sobre una copia y después de la última reconstrucción. Con varios destinos se decide chat por chat: los grupos, foros, canales y secretos reciben el reenvío sin efecto en vez de un error.
- Sin recursos nuevos: reutiliza `R.id.btn_sendEffect` y las tres cadenas del compositor (`TgxMessageEffect`, `TgxMessageEffectValue`, `TgxMessageEffectNone` en inglés y español), así que ninguna cita de `strings.xml` o `ids.xml` se desplaza en este lote.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-message-effect-forward-regressions.py` → `== TOTAL 49/49 static checks` y `== TOTAL 19/19 seeds detected by their own predicate`. Dieciséis semillas tocan el cableado de la hoja (fila con varios mensajes, puerta propia, catálogo pedido después de la pregunta, efecto pegado al comentario, enganche sobre el objeto compartido, hoja abierta sin el vigente…) y tres la tabla de TDLib; las cuatro nuevas siembran el viaje: `create_message_to_send` que deja de copiar el id, `forward_messages_impl` que construye con opciones vacías, y `do_forward_messages` que pierde la bandera o el argumento del query. El lente de beta.406 se ajustó a la par: `== TOTAL 73/73` y `== TOTAL 18/18`, con la fila de la hoja reconocida como beta.407 en vez de negada.
- Compilación: los cinco sabores en serie con `--no-parallel --max-workers=1` y `-PbetaVersionSuffix=-beta.407`. **El primer intento con `--offline` cayó en 16 s** —`Could not resolve com.android.tools.lint:lint-gradle:32.5.1` al calcular las dependencias de `:tdlib:extractLatestDebugAnnotations`, con la caché en 31.13.2 y AGP 9.5.1 pidiendo 32.5.1—; sin `--offline` la misma orden dio `BUILD SUCCESSFUL in 8m 3s`, 1518 tareas accionables (474 ejecutadas, 90 desde caché, 954 actualizadas), registros `compile-beta-407-flavors.log` y `compile-beta-407-flavors-2.log`. La comprobación de tipos previa quedó en `compile-beta-407-types.log` (`BUILD SUCCESSFUL in 38s`).
- APK: arm64-v8a 99.988.063 bytes, SHA-256 `99608609b53403d43eb0b91b05e9e95f6f0ebc27583bee0910ea3cd2b1dd2bb9`; x64 107.141.186 bytes, SHA-256 `5cf111b0a316a7621415a923df1b8ef123a848e9372265f5b9902c50063236ca`. Los dos con `versionName` exacto, ABI única, alineación, firma V2 y las once clases requeridas; el verificador ganó además la comprobación de **símbolos del lote en el dex** (`pendingForwardEffectId`, `forwardEffectOptions`, `firstMessageEffectTarget`) porque este batch no estrena clase y el tamaño de los APK sale idéntico al de beta.406 —no es un APK repetido: 41.099 clases DEX, una más que beta.406, y la extra es `ShareController$$ExternalSyntheticLambda48`, el desugar de `this::setPendingForwardEffect`—. Informe `tgx-beta-1834-407-release/verification.json`.
- Commit de producto: `8a4889c17c21aaeeb184ffedabd1e203b6625b81` (`feat: offer a message effect when forwarding a single message`), empujado normal (`0e02918a..8a4889c1`). Tag anotado `beta.407`: objeto `5eb19775e5eb81f9ded99b46e250f6999035f14c`, target el commit de producto. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.407> (prerelease, «Telegram X beta 1834.407»), publicada el `2026-11-30T22:27:40Z`, `target_commitish=feature/official-flows` a la primera, con los dos assets `uploaded` y cotejados por `verify-release-remote.py` (`== TOTAL 2/2 remote assets match the local size and SHA-256`, en `tgx-beta-1834-407-release/remote-verification.json`).
- Actualizador beta.406→beta.407: `PASS: 9 version ordering invariants` y `PASS: 9 beta.406 to beta.407 release and asset selection invariants`. El selector volvió a fallar `rc=1` consultado justo después del `create` y pasó al repetir con los assets ya `uploaded`: la API tarda en exponerlos; nunca tomar ese rojo por del árbol.
- Dispositivo: una ráfaga de `D:/Descargas/tgx update/device-burst-smoke.py` sobre `emulator-5554` (AVD `wrgram-test`, x86_64, levantado antes de necesitarlo con `-gpu swiftshader_indirect -no-boot-anim -no-snapshot-load -no-snapshot-save`): `install -r -t` → `Success`, `versionName=0.29.2.1834-beta.407-x64-debug`, `am start -W` correcto, PID vivo también a los 6 s (2212), `mCurrentFocus` y `topResumedActivity` = `org.example.tgx/org.thunderdog.challegram.MainActivity`, `AuthorizationStateReady`, y **0** líneas `AndroidRuntime` en la baseline y tras el arranque. Evidencia en `tgx-beta-1834-407-release/device-smoke/` (`install.log`, `burst.log`, `pid-after-6s.log`, `verification.json`). Sin capturas y sin tocar la lista de chats: la sesión del AVD es la del dueño.
- Portón de lentes: `== lentes en el corpus 63 · excluidos 1 · con puertas rojas 16 · fallos 0` (`D:/Descargas/tgx update/verify-beta-407-full-gate-1.log`), con el lente nuevo dentro del corpus por su prefijo `tgx-` y `tgx-device-ui.py` excluido por ser CLI de dispositivo. Re-corrido al cerrar, ya con la documentación comiteada (`56ec72e8`) y las memorias actualizadas: `rc=0` y el mismo recuento, con las cuatro líneas de los dos lentes de efectos idénticas a las de la puerta previa (`49/49` + `19/19` y `73/73` + `18/18`) — `verify-beta-407-full-gate-2.log`. La sonda sobre `AI_CONTINUATION.md` (el fichero como argumento, no `--claims`) da 161 citas comprobadas, 0 fuera de rango, con las mismas cinco `RANCA` heredadas de beta.406 —ninguna de este lote— (`verify-beta-407-docs-citations.log`).
- Límites honestos: sigue sin haber **animación local** —TDLib dispara el efecto y aquí nada se pinta— (quedó cerrado en beta.408, ver su sección); el lote no toca `SendBusinessMessage` ni los resultados inline (`allow_effect=false`); los **álbumes reenviados** quedan fuera porque llegan como varios ids y TDLib los cuenta como reenvío múltiple; y nada se ejercitó contra un servidor: ni el reenvío real con efecto, ni el rechazo a un usuario sin Premium, ni la hoja pintada. El selector de la hoja sigue necesitando un aparato que renderice.

## Lote publicado beta.406 (2026-11-30 UTC)

- Alcance: efectos de mensaje en el compositor. Siete ficheros, 304 inserciones y 2 eliminaciones; cuatro Java (uno nuevo, `data/TGMessageEffect.java`), `res/values/strings.xml`, `res/values/ids.xml` y el nuevo `res/values-es/message_effect_strings.xml`. Ningún submódulo ni `gradle-wrapper.jar` entraron en el commit, y `vkryl/td` se leyó pero no se tocó.
- Contrato de fondo, medido en el C++ de TDLib: `MessageSendOptions::get_message_send_options` recibe el permiso como segundo booleano (`tdlib/source/td/td/telegram/MessageSendOptions.cpp:112`) y la puerta del efecto está en `tdlib/source/td/td/telegram/MessageSendOptions.cpp:161-169`: exige `DialogType::User` (`:163`, `Can't use message effects in the chat`) y `allow_effect` (`:166`, `Can't use message effects in the method`). La tabla de sitios en `MessagesManager.cpp`: `send_message` lo autoriza (`tdlib/source/td/td/telegram/MessagesManager.cpp:21929-21930`, los cuatro booleanos en verdadero), `send_message_group` también (`:22081-22082`, `true, true, false, false` → los álbumes sí admiten efecto), `send_inline_query_result_message` lo niega del todo (`:23191-23192`, cuatro falsos), `forward_message` lo autoriza (`:24659-24660`) y `forward_messages` sólo cuando `message_count == 1` (`:25003-25005`). El docstring generado, `tdlib/src/main/java/org/drinkless/tdlib/TdApi.java:56125`, dice «applicable only to sendMessage, sendMessageAlbum in private chats and forwardMessages with one message to private chats» y se queda corto: el reenvío suelto pasa `allow_effect=true` y él no lo nombra.
- El catálogo no se puede pedir: `TdApi.UpdateAvailableMessageEffects` (`tdlib/src/main/java/org/drinkless/tdlib/TdApi.java:100867`, dos listas `reactionEffectIds` y `stickerEffectIds`, `:100886`) llega solo, y lo que hace que TDLib lo rellene es `getMessageEffect` (`:132347`). `telegram/Tdlib.java:10408` era `// TODO(message-effects)` y tiraba el update; ahora copia las dos listas bajo `dataLock` (`:10410-10411`) y `telegram/Tdlib.java:4539` dispara `getMessageEffect(0)` una sola vez por contexto. Lectores: `getActiveMessageEffectIds` (`:4500`, reacciones primero y stickers después, en el orden en que TDLib los manda), `isMessageEffectActive` (`:4517`) y `loadMessageEffects` (`:4552`), que resuelve cada id con `getMessageEffect(id)`, escribe en un array por índice para que el orden no dependa de qué respuesta llegue antes, cachea en `messageEffects` y entrega por `UI.post`. `data/TGMessageEffect.java` guarda id, emoji y `isPremium` (el flag que TDLib documenta en `TdApi.java:54220` como «requiere Premium para usar el efecto», o sea decisión del servidor) y en este beta deliberadamente ningún campo de animación —beta.408 le añadió el cuarto campo, ver su sección—. Todo se limpia en `resetContextualData` (`telegram/Tdlib.java:7658-7661`).
- Elección: `telegram/TdlibUi.java:9173` (`showMessageEffectOptions`) reabre la puerta, descarta los efectos de pago sin Premium, y si no queda ninguno no abre nada; la fila 0 es `TgxMessageEffectNone` con `baseline_check_24` si no hay efecto activo o `baseline_block_24` si lo hay, y las siguientes se titulan con el emoji del efecto. Los ids de opción son negativos (`-1`, `-(i+2)`) y se decodifican con `-optionId - 1` (`:9204`), así que ninguna colisiona con los `R.id.btn_*` del menú. El contrato con quien llama es `MessageEffectCallback` (`:9163`) y la puerta compartida es `canSetMessageEffect` (`:9169`): chat de usuario no secreto y catálogo no vacío.
- Enganche: `telegram/TdlibUi.java:9219` (`withMessageEffect`) escribe el campo **in situ** y se llama siempre al final. El motivo, medido en el submódulo: la sobrecarga de copia `vkryl/td/src/main/kotlin/tgx/td/TdUtils.kt:1834-1857` reconstruye las opciones llamando a la versión de once argumentos y **no reenvía `effectId`** (el parámetro con defecto está en `:1815`), así que enganchear antes de la última transformación es perder el id sin ruido.
- Cableado en `ui/MessagesController.java`: la fila del menú háptico se añade en `ui/MessagesController.java:415-423` —primero `requestMessageEffectsLoad()` y luego `!isEditingMessage() && canSetMessageEffect(getChatId())`—; el clic abre la hoja en `ui/MessagesController.java:472-474`; el estado vive en `ui/MessagesController.java:5263-5310` (`pendingMessageEffectId` es lo que viaja a la orden y al borrador, `pendingMessageEffectEmoji` es sólo visual y puede ir por detrás); el id se gasta al enviar (`ui/MessagesController.java:12152`, dentro de `if (success)`), para que un efecto elegido no estrene el mensaje siguiente.
- Cinco puntos de enganche, no uno: `ui/MessagesController.java:12096` (`sendText`), `:12461` (`getSendMusicFunctions`), `:12726` (`sendFiles`), `:12781` (`sendPhotoCompressed`) y `:12826` (`sendPhotosAndVideosCompressed`). Los dos últimos son el bug real que encontró la auditoría de cierre: la galería y la cámara no salen por `sendText`, así que con sólo el texto el selector habría prometido un efecto que se perdía en silencio. Cada enganche va después de la última reconstrucción de ese camino.
- El viaje por el borrador: `ui/MessagesController.java:5507` pasa el id al cuarto argumento de `TdApi.DraftMessage` (`tdlib/src/main/java/org/drinkless/tdlib/TdApi.java:23681`), y tres puntos lo devuelven al compositor al leer `draftMessage.effectId`: abrir el chat (`ui/MessagesController.java:4067`), cerrar la edición (`:9433`) y cambiar el borrador (`:13485`). `restorePendingMessageEffect` (`:5275`) valida contra el catálogo antes de aceitar: un id que ya no llega o que es de pago sin Premium se suelta en vez de reenviarlo, porque TDLib lo rechazaría. El round-trip local ya existía en el submódulo (`vkryl/td/src/main/kotlin/tgx/td/TdBundle.kt:747` escribe `prefix + "_effect"`, `:757` lo lee), así que no hubo que tocarlo.
- I18n y accesibilidad: tres claves en `app/src/main/res/values/strings.xml:5092-5094` (fila, valor interpolado con el emoji, y «None»), sus tres sobreescrituras en `app/src/main/res/values-es/message_effect_strings.xml:3-5`, y el id `app/src/main/res/values/ids.xml:893`. La fila entra en el menú háptico del botón de enviar, que ya anuncia cuántas acciones tiene; el estado se lee en el propio título (`Efecto del mensaje: 🎉`) en lugar de depender del icono.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-message-effect-regressions.py` → `== TOTAL 73/73 static checks` y `== TOTAL 17/17 seeds detected by their own predicate`. Las diecisiete semillas rompen en memoria lo que este lote hace: puerta de tipo de diálogo anulada, `allow_effect` forzado a verdadero, catálogo que nunca se guarda, `getMessageEffect(0)` sin disparar, caché sin limpiar al cambiar de cuenta, Premium admitido sin Premium, fila ofrecida al editar o en chat secreto, borrador que pierde el id, alguno de los cinco caminos sin enganchar, enganche antes de la última reconstrucción, clave sin traducir y compañía. Es estático a propósito: todo vive en clases acopladas a Android y sin cuenta no hay catálogo que descargar.
- Compilación: los cinco sabores en serie con `--no-parallel --max-workers=1` y `-PbetaVersionSuffix=-beta.406` → `BUILD SUCCESSFUL in 18m 8s`, 1105 tareas accionables (181 ejecutadas, 12 desde caché, 912 actualizadas), registro `D:/Descargas/tgx update/build-beta-406-flavors.log`. Detalle de proceso que ahorra tiempo y evita una trampa conocida: sin `-Pabi`, cada sabor deja los cuatro ABI en su directorio, así que la pareja de salida (`arm64-v8a` y `x64` de `latest`) ya estaba construida y no hizo falta la compilación por ABI —no hubo APK comido—. Las dos compilaciones de revisión intermedas quedaron en `compile-beta-406-rereview.log` y `compile-beta-406-media-attach.log`.
- APK ARM64: 99.988.063 bytes; SHA-256 `c3fd8090f4ca7e0a61eb99373ab3f8a1a30bfeed10019bb5dabd089bc1a14e28`. APK x64: 107.141.186 bytes; SHA-256 `d93c87d04f452ad84a5fc956a337b08696f0e325c6558c8791cb9e9a58372ad6`. Ambos con 41.098 clases DEX (once más que beta.405), ABI única, alineación verificada, firma V2 y las once clases requeridas presentes —incluidas `TGMessageEffect` y `TdlibUi$MessageEffectCallback`, añadidas a la lista del verificador—, contra el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; informe `D:/Descargas/tgx update/tgx-beta-1834-406-release/verification.json` y registro `verify-beta-406-apks.log`.
- Commit de producto: `7ebc4d262d0436173d3e6313a23d48776ccc7d81` (`feat: send messages with a message effect`), empujado normal (`832a9ac4..7ebc4d26`). Tag anotado `beta.406`: objeto `c6f1dec01fa796d0001c8b36fd3ce66d7e46bc9a`, target `7ebc4d262d0436173d3e6313a23d48776ccc7d81`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.406> (prerelease, «Telegram X beta 1834.406»), publicada el `2026-11-30T21:16:10Z`, con los dos assets `uploaded` y tamaño y SHA-256 remotos cotejados por `verify-release-remote.py` (`== TOTAL 2/2 remote assets match the local size and SHA-256`, en `tgx-beta-1834-406-release/remote-verification.json`). La trampa de `target_commitish` no volvió: pasar el nombre de rama directamente en el `gh release create --target` dejó `feature/official-flows` sin ida y vuelta, como anticipaba la nota de beta.405.
- Actualizador beta.405→beta.406: `PASS: 9 version ordering invariants` y `PASS: 9 beta.405 to beta.406 release and asset selection invariants` (`check-406-selection.log`). El primer intento del selector salió `rc=1` y no era del árbol: se corrió con los assets todavía sin `state=uploaded`, y repetida la orden dio PASS. Regla: consultar la API después de ver los dos assets `uploaded`, no justo al crear la release.
- Dispositivo: un solo intento bastó, con el arnés nuevo `D:/Descargas/tgx update/device-burst-smoke.py`, que concentra toda la lectura permitida en una ráfaga de shell invitado en lugar de dormir los 15 s de `device-beta-smoke.py` (la ventana que §131 del handoff dejó medida). Sobre `emulator-5554` con el AVD `wrgram-test`: `install -r -t` → `Success`, `versionName=0.29.2.1834-beta.406-x64-debug`, arranque `COLD` con `TotalTime: 5172` ms, PID 3996 vivo también a los 6 s, `mCurrentFocus` y `topResumedActivity` = `org.example.tgx/org.thunderdog.challegram.MainActivity`, `AuthorizationStateWaitTdlibParameters` → `AuthorizationStateReady`, y búfer `crash` con 0 líneas `AndroidRuntime` antes y después. Esta vez el AVD no murió al pintar, así que la comprobación de persistencia corta sí salió. Evidencia en `D:/Descargas/tgx update/tgx-beta-1834-406-release/device-smoke/` (`install.log`, `burst.log`, `pid-after-6s.log`, `verification.json`). Sin capturas y sin tocar la lista de chats: la sesión del AVD es la del dueño.
- Portón de lentes: `== lentes en el corpus 62 · excluidos 1 · con puertas rojas 15 · fallos 0` (`D:/Descargas/tgx update/verify-beta-406-full-gate-2.log`). Los dos intentos anteriores quedaron en 1 y 2 fallos y eran de las lentes, no del árbol: las comprobaciones de alcance del lote estaban comparando el árbol sucio con la lista de ficheros de su propio beta, algo que se rompe en cuanto hay un lote sin comitear. `tgx-message-effect-regressions.py` y `tgx-message-repeat-regressions.py` usan ahora propiedad de contenido por `git grep` sobre los símbolos del lote, que es durable. Las citas de `strings.xml` e `ids.xml` se re-apuntaron **antes** del portón con `D:/Descargas/tgx update/fix-beta-406-citations.py` (diez reancladas por igualdad de contenido contra `HEAD`) y `tgx-citation-probe.py --claims` cerró en `ok 156 · huérfana 0 · floja 0`. Re-corrido al cerrar, ya con esta documentación comiteada (`e878dcdf`) y las memorias actualizadas: `rc=0` y `== lentes en el corpus 62 · excluidos 1 · con puertas rojas 15 · fallos 0`, con las dos líneas del lente del lote idénticas (`== TOTAL 73/73 static checks`, `== TOTAL 17/17 seeds detected by their own predicate`) — `verify-beta-406-full-gate-3.log`. La sonda sobre `AI_CONTINUATION.md` en concreto (pasándole el fichero como argumento, no por defecto) da 138 citas comprobadas, 0 fuera de rango (`verify-beta-406-docs-citations.log`).
- Límites honestos: **no hay reproducción de animación** —TDLib dispara el efecto en el servidor y nada se pinta aquí— (beta.408 la añadió, ver su sección), los **reenvíos** quedan fuera del lote aunque TDLib los admita sueltos en chat privado, los **resultados inline** no se enganchan porque el validador pasa `allow_effect=false`, y `SendBusinessMessage` (`TdApi.java:149620`) lleva su propio `effectId` que este lote no toca. Foro y temas no necesitaron cableado: `chatUserId != 0` los excluye solos, que es lo que exige `DialogType::User`. Nada se ejercitó contra un servidor: ni que un `effect_id` no nulo sea aceptado, ni qué error devuelve el servidor a un usuario sin Premium, ni el catálogo real de una cuenta. La interfaz tampoco se ha visto pintada: la ráfaga llega hasta el arranque, y el flujo de elegir y enviar un efecto sigue necesitando un aparato que renderice.

## Lote publicado beta.405 (2026-11-30 UTC)

- Alcance: repetición de mensajes programados. Once rutas, 165 inserciones y 17 eliminaciones; siete ficheros Java, `res/values/strings.xml`, `res/values/ids.xml` y el nuevo `res/values-es/schedule_repeat_strings.xml`. Ningún submódulo ni `gradle-wrapper.jar` entraron en el commit.
- Contrato de fondo, medido en el C++ de TDLib y no sólo en el enlace generado: el docstring de `tdlib/src/main/java/org/drinkless/tdlib/TdApi.java:55870` da el set legal (0, 86400, 7·86400, 14·86400, 30·86400, 91·86400, 182·86400, 365·86400, más 60 y 300 en el DC de pruebas), dice «for Telegram Premium users only» y añade «may be non-zero only in sendMessage and forwardMessages with one message requests». Quién decide de verdad es `MessageSendOptions::get_message_send_options` (`tdlib/source/td/td/telegram/MessageSendOptions.cpp:110`), que recibe el permiso como cuarto booleano, rechaza fuera del set (`tdlib/source/td/td/telegram/MessageSendOptions.cpp:69`) y responde `Repeated scheduled messages aren't supported` (`:67`) cuando el permiso es `false`. Los sitios reales: `send_message` lo autoriza (`tdlib/source/td/td/telegram/MessagesManager.cpp:21929`), `send_message_group` (`:22059`) lo niega en `:22081`, el forward de uno lo autoriza (`:24659`) y el forward múltiple sólo si `message_count == 1` (`:25003`). Y el docstring se queda corto en lo que importa a este lote: `edit_message_scheduling_state` guarda el periodo (`MessagesManager.cpp:24036`) y lo manda al servidor en el `EditMessageQuery` (`:24041`), así que cambiar la cadencia de un programado sí está en el contrato. La ventana de 367 días la valida TDLib (`MessageSendOptions.cpp:62`); la app no la duplica. En el árbol de producto, el set es exactamente el de TDLib menos los dos valores del DC de pruebas: `telegram/TdlibUi.java:9113`.
- `telegram/TdlibUi.java` concentra la elección. La hoja de programación pinta la fila `btn_sendScheduleRepeat` (`telegram/TdlibUi.java:9286`, dentro de `if (showRepeat)`) con el periodo activo interpolado en `TgxScheduleRepeatValue`, y la rama que reconoce ese id (`telegram/TdlibUi.java:9319`) llama a `showScheduleRepeatOptions` (`telegram/TdlibUi.java:9320`, definición en `:9144`) y se reabre a sí misma con el periodo elegido, así que fecha y cadencia se ajustan en un solo flujo en lugar de perder la fecha al cambiar la cadencia. La puerta está en `pickSchedulingState` (`telegram/TdlibUi.java:9251`): `allowRepeat && tdlib.hasPremium()` (`:9256`). Los dos constructores de `MessageSchedulingStateSendAtDate` de la hoja (`telegram/TdlibUi.java:9349` y `telegram/TdlibUi.java:9355`) llevaban un `0 /*TODO: repeat period*/`; ahora propagan `repeatPeriod`. La firma antigua de seis argumentos se conserva delegando en `(0, false)`, así que ningún llamador existente cambia de comportamiento sin decirlo. Re-apuntado en beta.408: las citas de este párrafo se escribieron antes de que beta.406 insertara la hoja de efectos en el mismo fichero y se habían quedado entre 65 y 66 líneas por detrás, y la sonda no lo avisaba porque seguían cayendo dentro de rango —línea no vacía pero de otro sitio—.
- Sobre un mensaje ya programado: `component/chat/MessageView.java:767` añade la fila `btn_messageRepeat` sólo si `msg.canSetScheduleRepeat()` (`data/TGMessage.java:763`: mensaje enviado, Premium, y `schedulingState` de tipo `SendAtDate`). `ui/MessagesController.java:7341` abre el selector y escribe con `EditMessageSchedulingState` (`:7348`) reutilizando el `sendDate` del propio mensaje, es decir cambiar la cadencia no mueve la fecha. El re-programar tampoco la pierde: `:7339` pasa el periodo actual (`getScheduleRepeatPeriod`, `data/TGMessage.java:757`) porque `EditMessageSchedulingState` reemplaza el estado completo.
- El pie del programado muestra la cadencia: `data/TGMessage.java:740` pasa el texto de fecha por `withScheduleRepeat` (`:752`), que deja el texto intacto si TDLib reporta un periodo sin etiqueta en este build. Preferir no decir nada a afirmar una cadencia equivocada.
- Quién puede pedirla, medido contra la cláusula «one message»: los sitios que producen un mensaje único reciben `, 0, true` — `component/chat/InputView.java:1695`, `component/sticker/StickerPreviewView.java:611`, `ui/CreatePollController.java:931`, `mediaview/MediaViewController.java:8373` — y los dos del compositor del chat reciben `, 0, !hasAttachedFiles()` (`ui/MessagesController.java:492` y `ui/MessagesController.java:2233`), para que un álbum con adjuntos no llegue a ofrecer repetición. `component/attach/MediaLayout.java:1160` y `ui/ShareController.java:1217` siguen deliberadamente con la firma antigua y periodo 0: son rutas de adjuntos y de compartir que pueden acabar en un `send_message_group`, y ahí el validador pasa el permiso a `false`.
- I18n y controles: diez claves en `app/src/main/res/values/strings.xml:5081-5090` (la fila, el valor interpolado y las ocho cadencias), su sobreescritura en `app/src/main/res/values-es/schedule_repeat_strings.xml` y los dos ids en `app/src/main/res/values/ids.xml:892-893`.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-message-repeat-regressions.py` → `== TOTAL 53/53 static checks` más `== TOTAL 15/15 seeds detected by their own predicate`. Las quince semillas rompen en memoria lo que este lote hace: periodo ilegal admitido, `hasPremium()` anulado, álbum al que se le ofrece repetición, fila visible en un mensaje no enviado, `sendDate` perdido al cambiar el periodo, cadencia no llevada al re-programar, `TODO` devuelto en los dos constructores, hueco en el set de ocho, clave de recurso sin traducción al español, y compañía. El lente es estático a propósito: no hay capa JVM que instancie `TdlibUi` sin Android.
- Compilación: `latest` en `BUILD SUCCESSFUL in 1m`, `lollipop+marshmallow+nop+qrs` en `BUILD SUCCESSFUL in 2m 51s`, ambos con `--no-parallel --max-workers=1` y 0 líneas `error:` (`build-beta-405-compile-latest.log`, `build-beta-405-compile-other-flavors.log`). ARM64 `BUILD SUCCESSFUL in 3m 47s`, x64 `BUILD SUCCESSFUL in 1m 21s`.
- APK ARM64: 99.970.247 bytes; SHA-256 `263a7837a03b2a7c39bd8f1fce6fbcd259a587c276d67b1cf3cae0b1b9f62599`. APK x64: 107.123.370 bytes; SHA-256 `aa4619bde2ad3f3b3e6f3c478ae8c058f090b4d53b11fa65561b0eca36d17c2b`. Ambos con 41.087 clases DEX, ABI única, alineación `-P 16`, firma V2 y las clases y inner del lote presentes —incluida `TdlibUi$ScheduleRepeatCallback`—, verificados contra el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; informe `D:/Descargas/tgx update/tgx-beta-1834-405-release/verification.json`. La comprobación se reiteró al cerrar la documentación y volvió a dar las mismas dos líneas.
- Tag anotado `beta.405`: objeto `b20fc8c218527512d196e45a1425679dac875601`, target `ca14de6a4e6bbef69e32b38ef05996e532625239`. Push normal de rama y tag (`1ce91196..ca14de6a`); la documentación va en un commit posterior sin mover la etiqueta.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.405> (prerelease), publicada el `2026-11-30T18:58:29Z`, con los dos assets `uploaded` y su tamaño y SHA-256 remotos cotejados por `D:/Descargas/tgx update/verify-release-remote.py` (`== TOTAL 2/2 remote assets match the local size and SHA-256`, registrado en `tgx-beta-1834-405-release/remote-verification.json`). Campo corregido otra vez: `gh release create --target` con el SHA completo de `ca14de6a` lo aceptó (el SHA corto sigue dando `422`) pero deja `target_commitish` igual al SHA, y el verificador exige el nombre de rama; `gh release edit beta.405 --repo webr0m/Telegram-X --target feature/official-flows` lo dejó como en beta.402 y beta.403. El binario no depende de ese campo, pero el descriptor publicado sí describe de dónde sale la release.
- Actualizador beta.404→beta.405: `PASS: 9 version ordering invariants` y `PASS: 9 beta.404 to beta.405 release and asset selection invariants`.
- Dispositivo, con lo que el emulador dio de sí: cuatro intentos en `emulator-5554` sobre el AVD `wrgram-test`. Los tres primeros murieron antes de poder medir nada —el proceso del AVD sale con `SIGSEGV` (exit 139) en cuanto TGX pinta algo bajo `-gpu swiftshader_indirect`, ya documentado en §91—. El control descarta que sea este lote: en reposo, sin instalar nada, el mismo AVD sobrevivió 90 segundos. El cuarto intento, muestreando desde el primer segundo en lugar de dormir los 15 de siempre —la regla que §131 del handoff dejó medida: un `sleep` largo entre lanzar y mirar pierde la ventana entera—, sacó la evidencia completa antes del pintado: `install -r` → `Success`, `versionName 0.29.2.1834-beta.405-x64-debug`, arranque `COLD` con `TotalTime: 7193` ms, PID 2445 vivo, `mCurrentFocus` y `topResumedActivity` = `org.example.tgx/org.thunderdog.challegram.MainActivity`, `AuthorizationStateWaitTdlibParameters` → `AuthorizationStateReady`, y búfer `crash` vacío. Las cuatro líneas `AndroidRuntime` que aparecen en el logcat no son de la app: el recuento antes de lanzar TGX era idéntico (4) y son init del zygote durante el arranque del sistema invitado. Pruebas en `D:/Descargas/tgx update/tgx-beta-1834-405-release/device-smoke/` (`install.log`, `version.log`, `burst.log`, `burst2.log`, `logcat-safe.log`, `verification.json`). Sin capturas y sin tocar la lista de chats: la sesión del AVD es la del dueño.
- Portón de lentes: `== lentes en el corpus 61 · excluidos 1 · con puertas rojas 14 · fallos 0` (`D:/Descargas/tgx update/verify-beta-405-full-gate-3.log`); los dos intentos previos quedaron en 1 y 2 fallos y eran míos, no del árbol — ver el punto de las citas. Re-corrido al cerrar, ya con esta documentación comiteada (`aa80a267`) y la memoria actualizada, volvió a dar `fallos 0` con `rc=0` y las mismas dos líneas del lente del lote (`== TOTAL 53/53 static checks`, `== TOTAL 15/15 seeds detected by their own predicate`) y `== 1802 citas comprobadas: 0 fuera de rango` en la sonda: `verify-beta-405-full-gate-4.log`. Sobre `AI_CONTINUATION.md` en concreto la sonda comprueba 88 citas, 0 fuera de rango.
- Trampa medida en esta sesión, y es de proceso: insertar once líneas en `strings.xml` y dos en `ids.xml` desplazó los números de línea de **todo lo citado posterior a ese punto en esos dos ficheros**, y el portón lo cazó como seis citas huérfanas (`tgx-citation-probe.py --claims`). Hubo que re-apuntar 65 citas entre `tgx-flows-handoff.md`, la memoria del cluster y este propio fichero, y cada re-apunte se validó por igualdad de contenido contra `HEAD`, no restando 11 a ciegas: varias notas ya venían desviadas una línea. Regla para el siguiente lote que toque recursos: re-apuntar las citas **antes** de correr el portón, y aparcar mientras la edición de esta documentación para que la comprobación de alcance del lente no la cuente como escritura de producto.
- Límites honestos: el contrato está leído del C++ de TDLib, pero nada de esto se ha ejercitado contra un servidor. No hay escritura probada sobre una cuenta: ni que un periodo no nulo sobreviva al `EditMessageQuery`, ni qué error devuelve el servidor a un usuario sin Premium —la puerta de Premium no está en el validador de `MessageSendOptions`, es del servidor, y la app la refleja con `hasPremium()` sin haberlo comprobado con una cuenta real—. Tampoco se ha visto en vivo el refresco del pie tras cambiar el periodo desde otro cliente; el pie se lee del estado que TDLib reporta y `edit_message_scheduling_state` marca el cambio (`MessagesManager.cpp:24036`), así que debería llegar solo, pero no está medido. Y la verificación visual sigue sin poder hacerse aquí: el emulador no pinta y `adb devices` está vacío, sin POCO ni emulador conectados.

## Lote publicado beta.404 (2026-11-30 UTC)

- Alcance: mensajes de bienvenida de grupos y canales. Ocho ficheros de producto, 530 inserciones y 1 eliminación; ningún submódulo ni `gradle-wrapper.jar` entraron en el commit.
- `telegram/Tdlib.java:7794` era `// TODO?`: el update se descartaba. Ahora escribe la caché por chat (`welcomeMessagesByChat`, declarada en `:8135`) y reenvía a `TdlibListeners.updateChatWelcomeMessages` (`:1100`), que reparte por `runChatUpdate` hacia el no-op nuevo de `telegram/ChatListener.java:44`. La caché se vacía con el resto de datos de la cuenta en `telegram/Tdlib.java:946`, y los lectores públicos son `welcomeMessages(chatId)` (`:8139`, nulo mientras la lista no se haya cargado) y `welcomeMessageCountMax()` (`:8121`).
- `telegram/Tdlib.java:11700` (`canSendWelcomeMessages`) es la única puerta de la función: creador o administrador con el derecho explícito `can_send_welcome_messages`. Ningún permiso por defecto de chat lo concede, así que la pantalla es inalcanzable para un miembro normal.
- `ui/WelcomeMessagesController.java` (nuevo, pantalla de administración): carga con `LoadChatWelcomeMessages` (`:102`), relee la caché en el update en lugar de fiarse de la respuesta —TDLib emite `updateChatWelcomeMessages` antes de resolver la petición—, y las cuatro mutaciones reales (`AddChatWelcomeMessage`, `EditChatWelcomeMessage`, `DeleteChatWelcomeMessage`, `DeleteAllChatWelcomeMessages`) pasan por un único emisor custodiado en `:326`. Cada fila conserva su `ContentPreview` y su `MediaPreview`, así que una bienvenida multimedia creada desde otro cliente se ve y se borra aunque no se reescriba aquí.
- `ui/ProfileController.java:5532` añade la fila sólo si el derecho lo permite; `:2768` la valued: recuento cargado si la lista ya está en caché, y si no `Chat.hasWelcomeMessages` («Ya configurados») o «Toca para configurar» — el primer lector de ese flag del árbol, sin inventar un número. `:6454` navega y `:8355` refresca la fila ante cualquiera de los dos updates.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-welcome-message-regressions.py` → `== TOTAL 68/68 static checks` más `== TOTAL 7/7 seeds detected by their own predicate`. Las semillas rompen en memoria el recorte del update, la caché, el `@TdlibThread`, el permiso, la guarda de mutación, el bloqueo de toques y el límite, y cada una se mide con el mismo predicado de la comprobación verde. El lente es estático a propósito: la lógica vive en clases acopladas a Android y no hay capa JVM que la ejecute sin duplicarla.
- Compilación: `latest` en `BUILD SUCCESSFUL in 1m 44s` y `lollipop+marshmallow+nop+qrs` en `BUILD SUCCESSFUL in 2m 38s`, ambos con `--no-parallel --max-workers=1` y 0 líneas `error:` (`build-beta-404-compile-latest.log`, `build-beta-404-compile-other-flavors.log`). ARM64 `BUILD SUCCESSFUL in 2m 58s`, x64 `BUILD SUCCESSFUL in 1m 21s`.
- APK ARM64: 99.949.099 bytes; SHA-256 `5d22d1ac94e51ed3946e2ad9bc8c5e5eb56906c57e93e77d62c40deb7a3a274a`. APK x64: 107.102.222 bytes; SHA-256 `af61664bbc49c8261f72b4887a38e28695e65a650a10e061552aed06fa3e15b6`. Ambos con 41.083 clases DEX, ABI única, alineación `-P 16`, firma V2 y las ocho clases de lote presentes —entre ellas `ui/WelcomeMessagesController`—, verificadas contra el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; informe `D:/Descargas/tgx update/tgx-beta-1834-404-release/verification.json`.
- Tag anotado `beta.404`: objeto `6449844abdb53b4fdb2a363d2b3127661e49c899`, target `0f9c01b7352a92471f0bf711d29c5073824d4c93`. Push normal de rama y tag (`8f5f36c6..0f9c01b7`), confirmado con `git ls-remote`. La documentación va en un commit posterior sin mover el tag.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.404> (prerelease), publicada el `2026-11-30T17:09:28Z`; dos assets `uploaded` con tamaño y SHA-256 remotos cotejados por `D:/Descargas/tgx update/verify-release-remote.py` y registrados en `tgx-beta-1834-404-release/remote-verification.json`. Trampa nueva medida: `gh release create beta.404 …` sobre un tag ya empujado fija `target_commitish` a la rama por defecto del repo (`main`), no a la rama del lote; `gh release edit beta.404 --repo webr0m/Telegram-X --target feature/official-flows` lo corrigió y `verify-release-remote.py` lo exige, así que el descriptor de la release vuelve a coincidir con beta.402 y beta.403. El binario no depende de ese campo.
- Actualizador beta.403→beta.404: 9/9 invariantes de release/asset para ARM64 y x64 (`verify-beta-404-update-selection.log`) y 9/9 de orden de versiones (`verify-beta-404-update-version.log`).
- Dispositivo: smoke x64 en `emulator-5554`, `install -r` → `Success`, `versionName 0.29.2.1834-beta.404-x64-debug`, PID 9032 vivo a los 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, sin excepción fatal y 0 entradas nuevas en el búfer `crash`. Sin capturas ni interacción con la lista de chats; informe `D:/Descargas/tgx update/tgx-beta-1834-404-release/device-smoke/verification.json`.
- Portón de lentes: `== lentes en el corpus 60 · excluidos 1 · con puertas rojas 13 · fallos 0` (`D:/Descargas/tgx update/verify-beta-404-full-gate.log`). El corpus pasó de 59 a 60 al entrar el lente de bienvenidas; la sonda de citas cerró con `1802 citas comprobadas: 0 fuera de rango` y sus reclamos en `156 ok · 103 no reclamada`, sin huérfanas.
- Límites honestos: la autoría es de texto plano sin formato —`editableMessage` (`ui/WelcomeMessagesController.java:248`) rechaza entidades y multimedia a propósito—; no hay programación de la bienvenida por horario ni autoría multimedia; y no se ha tocado una cuenta real, así que ni la carga, ni el alta, ni el borrado se han ejercitado contra un servidor: el smoke no abre chats y el TalkBack sigue pendiente.

## Lote publicado beta.403 (2026-11-30 UTC)

- Alcance: fact checks de mensajes en la propia burbuja. Nueve ficheros de producto, 297 inserciones y 1 eliminación; ningún submódulo ni `gradle-wrapper.jar` entraron en el commit.
- `data/FactCheckUtil.java` (nuevo, :26) concentra lo único que decide qué se pinta: texto mostrable, normalización del código de país, nombre legible y la igualdad que autoriza un rebuilt. Se descarta el código en lugar de adivinarlo, porque TDLib lo define como ISO 3166-1 alpha-2 y un `ZZ` suelto no comunica nada.
- `telegram/Tdlib.java:7960` era `// TODO`: el update se descartaba en silencio. Ahora reenvía a `TdlibListeners.updateMessageFactCheck` (`:881`), que parchea las copias de `pendingMessages` con la clave `chatId + "_" + messageId` —la misma forma que fija `updateMessageIsPinned`— y reparte por `runMessageUpdate` hacia el no-op de `telegram/MessageListener.java:36`.
- `component/chat/MessagesManager.java:4000` actualiza `sentMessages` y, sólo si el chat cargado coincide, hace refresh por `updateMessageFactCheck` (`:2427`) y `handleMessageChange`; no llama a `invalidateViewAt`, para no duplicar el camino de rebind.
- `data/TGMessage.java:7693` reutiliza el pie existente (`setFooter`) en vez de abrir geometría nueva: el footer ya participa en `computeBubbleWidth`, `computeBubbleHeight` y `computeHeight`, y los mensajes de registro de eventos conservan su slot. `:1297` lo aplica dentro de `buildLayout` tras la guarda de ancho, y `setFactCheck` (`:7701`) sólo mide de nuevo si el layout estaba construido y el contenido difiere; en un álbum mandatorio manda el representante (`affectsFooter = combined == msg`).
- Accesibilidad: la nota se dibuja en canvas y `ContentPreview` no incluye pies, así que `component/chat/MessageView.java:492` la añade a la descripción de contenido del nodo, de forma idempotente ante reinicializaciones. `values/strings.xml` aporta `MessageFactCheck` y `values-es/message_strings.xml` la traducción, con el convenio de nombres `<dominio>_strings.xml` que ya usa la carpeta.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-fact-check-regressions.py` → `== TOTAL 45/45 static checks; JVM assertions passed`, con 38 afirmaciones JVM que compilan `FactCheckUtil.java` tal cual está en el árbol contra un `TdApi` mínimo. El control `--red` (`== TOTAL 3/3 seeds detected by their own predicate`) siembra tres roturas en memoria y las mide con el mismo predicado de la comprobación verde: update vuelto a descartar, `buildLayout` sin aplicar el pie, y pie medido sin reconstruir.
- Entorno corregido durante el lote: `tgx-forum-topic-retry-regressions.py` estaba rojo por culpa del lente, no del árbol — `kotlin_jar()` devolvía `None` cuando la caché de Gradle no tiene `kotlin-stdlib/2.2.10`, ese `None` entraba en el `-cp` y la JVM no cargaba `f307.Main`. Ahora descarga el artefacto a `lens-deps/` como respaldo y quedó `rc=0` con 400/400 en ambos modos de fuzz; la entrada de caché verificada es `30de6faa127a4a012db8e71bf1b9c0a99b1402b2`.
- Compilación: cinco sabores en serie con `--no-parallel --max-workers=1`, 0 líneas `error:` y los cuatro ABI de cada sabor en disco (`D:/Descargas/tgx update/build-beta-403-five-flavors.log`). El tramo reanudado `lollipop+marshmallow+nop+qrs` cerró en `BUILD SUCCESSFUL in 1h 7m 30s` tras 888 tareas; `latest` se había empaquetado en el tramo previo, cortado por el límite de tiempo del registro y no por un fallo.
- APK ARM64: 99.924.675 bytes; SHA-256 `480622b447f65cd548dd3420ef97243dcda5bb1b7b94d3e267df1bca9ae2de4d`. APK x64: 107.077.798 bytes; SHA-256 `daa330f9e25ec7e08de288813aca7dfa0995c0805600a66fb390470f9115909f`. Ambos con 41.070 clases DEX, ABI única, alineación `-P 16`, firma V2 y las siete clases de lote presentes, verificadas contra el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; informe `D:/Descargas/tgx update/tgx-beta-1834-403-release/verification.json`.
- Tag anotado `beta.403`: objeto `793fbdc6faf401fdd77e4f79edb8176e411bca47`, target `9dde3283e7a17c595dadf29627405badbb6d2c27`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.403> (prerelease), publicada el `2026-11-30T03:26:25Z`; dos assets `uploaded` con tamaño y SHA-256 remotos cotejados por `D:/Descargas/tgx update/verify-release-remote.py` y registrados en `tgx-beta-1834-403-release/remote-verification.json`.
- Actualizador beta.402→beta.403: 9/9 invariantes de release/asset para ARM64 y x64 (`verify-beta-403-update-selection.log`) y 9/9 de orden de versiones (`verify-beta-403-update-version.log`).
- Dispositivo: smoke x64 en `emulator-5554`, `install -r` → `Success`, PID 6550 vivo a los 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, sin excepción fatal y 0 entradas nuevas en el búfer `crash`. Sin capturas ni interacción con la lista de chats; informe `D:/Descargas/tgx update/tgx-beta-1834-403-release/device-smoke/verification.json`.
- Portón de lentes: `== lentes en el corpus 59 · excluidos 1 · con puertas rojas 12 · fallos 0` (`D:/Descargas/tgx update/verify-beta-403-full-gate.log`). El corpus pasó de 58 a 59 al entrar el lente de fact checks.
- Límites honestos: la autoría por moderadores (`setMessageFactCheck`, `canSetFactCheck`, `fact_check_length_max`) queda fuera a propósito y el lente lo fija como invariante; los updates de fact check no se reenvían a `ThreadInfo`, así que un hilo de foro puede necesitar el próximo lote; y sigue sin probarse en una conversación real con un fact check auténtico ni con TalkBack — el smoke no abre chats.

## Lote publicado beta.402 (2026-11-30 UTC)

- Alcance: calendario de mensajes del chat, una pantalla nueva accesible. Cinco ficheros de producto, 780 inserciones y 0 eliminaciones; ningún submódulo ni `gradle-wrapper.jar` entraron en el commit.
- `ui/MessageCalendarController.java` (nuevo) pagina el historial con `GetChatHistory (chatId, fromMessageId, 0, 100, false)` — TDLib rechaza el filtro vacío que exigiría `GetChatMessageCalendar`, y los filtros parciales omitirían tipos de mensaje — con 20 páginas automáticas por carga, timeout de 15 s, cancelación por generación más identidad de handler, y cursor = mensaje válido más antiguo. La frontera inclusiva de `GetChatHistory` no se cuenta dos veces: `message.id < fromMessageId`.
- `ui/MessageCalendarView.java` (nuevo) fija la rejilla a 6×7 celdas con claves de día `YYYYMMDD` y de mes `YYYYMM` calculadas en UTC sobre un `utcTimeOffset` constante (sin DST), mes de apertura anclado a la página más reciente sólo si el usuario no navegó, y cada día como vista enfocable de 48 dp con estado seleccionado y semántica `Button` cuando actúa; las filas usan `IMPORTANT_FOR_ACCESSIBILITY_NO` para no ocultar a los hijos.
- `ui/MessagesController.java` expone la entrada en el desbordamiento sólo en chats normales: fuera de hilos, temas de foro, chats secretos, registro de eventos, previews, programados y listas ocultas/vacías. `ids.xml` añade cinco ids y `strings.xml` doce cadenas, incluido el plural `MessageCalendarMessages_one/_other`.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-message-calendar-regressions.py`, 31/31 invariantes estáticas más 89 afirmaciones JVM (52 de aritmética de fecha, cobertura y fusión; 37 de paginación, fronteras y errores) extraídas de los métodos reales del controlador; registro `D:/Descargas/tgx update/verify-beta-402-message-calendar-history.log`.
- Compilación: cinco sabores en serie con `--no-parallel --max-workers=1` → `BUILD SUCCESSFUL in 1m 34s` y 0 líneas `error:` (`D:/Descargas/tgx update/build-beta-402-five-flavors-final.log`). ARM64 `BUILD SUCCESSFUL in 1m 3s`, x64 `BUILD SUCCESSFUL in 52s`.
- APK ARM64: 99.924.207 bytes; SHA-256 `acf9627a1fdbdc8abec7c4a1c8b4b499db85b527f291c157764fee0f265e3ab0`. APK x64: 107.077.330 bytes; SHA-256 `1b096b3e632a7a5eb454bbbeb26336d2c19d2813a8154d3c2a34dd72c247bfe4`. Ambos con 41.067 clases DEX, ABI correcta, alineación y firma V2 verificadas contra el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; informe `D:/Descargas/tgx update/tgx-beta-1834-402-release/verification.json`.
- Tag anotado `beta.402`: objeto `b209cf56cfaafcf0b880891c096892fbc6df7310`, target `bd21fdacac19411303ae6e70f9b5148c10587cd8`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.402> (prerelease), publicada el `2026-11-30T01:04:47Z`; dos assets `uploaded` con tamaños y digests remotos cotejados en `D:/Descargas/tgx update/tgx-beta-1834-402-release/remote-verification.json`.
- Actualizador beta.401→beta.402: 9/9 invariantes de release/asset para ARM64 y x64; registro `D:/Descargas/tgx update/verify-beta-402-update-selection.log`.
- Dispositivo: smoke x64 en `emulator-5554`, `install -r` → `Success`, PID 6171 vivo a los 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, sin excepción fatal y 0 entradas nuevas en el búfer `crash`. Sin capturas ni interacción con la lista de chats; informe `D:/Descargas/tgx update/tgx-beta-1834-402-device/verification.json`.
- Portón de lentes: `== lentes en el corpus 58 · excluidos 1 · con puertas rojas 11 · fallos 0` (`D:/Descargas/tgx update/verify-beta-402-full-gate-final.log`). La sonda de citas había quedado en 56 huérfanas por deriva de líneas; `D:/Descargas/tgx update/fix-beta-402-citations.py` reancló 84 números contra el árbol vivo y `tgx-citation-probe.py --claims` cerró en `156 ok · 103 no reclamada · 0 huérfana · 0 floja` (`D:/Descargas/tgx update/verify-beta-402-claims-final.log`).
- Límites honestos: la validación funcional en una conversación real y TalkBack siguen pendientes — el smoke no abre pantallas Mini App ni chat; la altura del día es fija (48 dp) pero el ancho se reparte entre siete columnas, así que una pantalla muy estrecha puede quedar por debajo de ese mínimo; y el calendario recorre el historial sin filtros, por lo que en chats muy largos la primera pintura depende de las 20 páginas automáticas y ofrece continuación manual.

## Lote publicado beta.401 (2026-11-29)

- Alcance: resistencia del selector inline existente, sin convertirlo en una búsqueda paralela de varios bots. Cinco ficheros de producto, 179 inserciones y 60 eliminaciones.
- `helper/InlineSearchContext.java:307,665,737,765` introduce generación de consulta, parsing aislado de cabecera/resultados y guardas completas de bot, chat, query y generación. Una respuesta retrasada o una paginación de otra consulta ya no puede renderizarse; el error 406 termina el progreso y la paginación fallida conserva los parciales.
- `component/attach/MediaBottomInlineBotsController.java:66,110,146` separa el índice de búsqueda de la lista de bots encontrados, continúa tras errores individuales y cancela las cadenas de top chats/respaldo al destruirse. El estado de destrucción es visible entre hilos de TDLib.
- `telegram/Tdlib.java:5275-5300` añade sobrecargas con completion sin romper llamadas existentes; el completion de envío sólo corre cuando TDLib devuelve `Message` y después se conserva el manejo genérico del mensaje.
- `ui/MessagesController.java:10560-10579,12301` difiere la limpieza del compositor hasta el envío confirmado y exige el mismo texto y generación de consulta. `data/InlineResultMultiline.java:100` evita desreferenciar URLs nulas/vacías al elegir el color de acento.
- Regresiones reproducibles: `D:/Descargas/tgx update/tgx-inline-resilience-regressions.py`, 53/53 invariantes, registro `D:/Descargas/tgx update/verify-beta-401-inline-resilience.log`; `D:/Descargas/tgx update/tgx-inline-resilience-jvm.py`, 19/19 casos conductuales sobre métodos reales extraídos, registro `D:/Descargas/tgx update/verify-beta-401-inline-resilience-jvm.log`.
- Compilación final `latest`: `BUILD SUCCESSFUL in 43s` (`D:/Descargas/tgx update/build-beta-401-inline-final.log`). Cinco sabores seriales con `--no-parallel --max-workers=1`: `BUILD SUCCESSFUL in 6m` (`D:/Descargas/tgx update/build-beta-401-five-flavors-serial.log`).
- APK ARM64: `BUILD SUCCESSFUL in 1m 5s`; 99.900.147 bytes; SHA-256 `455c28522d50b8246b6dc56b5ff8e63576eb110d8a9e4220cbefe76abb3e965b`. APK x64: `BUILD SUCCESSFUL in 1m 5s`; 107.053.270 bytes; SHA-256 `e1a103e7b52b62a5fd372ff62cf73eb739d2b4863a356b79afcdb0e64d0a3f3b`.
- Ambos APK: 41.053 clases DEX, ABI correcta, alineación y firma V2 verificadas, certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; informe `D:/Descargas/tgx update/tgx-beta-1834-401-release/verification.json`.
- Dispositivo: smoke x64 en `emulator-5554`, PID 5665 estable a los 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, sin excepción fatal ni entradas nuevas en crash. Sin capturas ni interacción con chats; informe `D:/Descargas/tgx update/tgx-beta-1834-401-release/smoke-final/verification.json`.
- Commit de producto: `2646d11437c5213877ceb66e15959fdbcbc57f97` (`fix: isolate inline bot search failures`), empujado a `origin/feature/official-flows`. Tag anotado `beta.401` sobre ese commit; la documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.401> (prerelease), publicada el `2026-11-29T23:12:31Z`; dos assets `uploaded`, tamaños y digests remotos cotejados en `D:/Descargas/tgx update/tgx-beta-1834-401-release/remote-verification.json`.
- Actualizador beta.400→beta.401: 9/9 invariantes de release/asset para ARM64 y x64; registro `D:/Descargas/tgx update/verify-beta-401-update-selection.log`.
- Límites: no se hizo una prueba funcional del selector en una conversación real ni TalkBack; el smoke sólo acredita instalación/arranque. Los submódulos y `gradle-wrapper.jar` conservan sus cambios previos ajenos y quedaron fuera del commit.

## Lote publicado beta.400 (2026-11-29)

- Añade acceso accesible desde Contactos a `SettingsCloseBirthdaysController`, con filas `UserView`, fecha TDLib, apertura de chat privado y ocultado confirmado durante 24 horas.
- `closeBirthdayUsers == null` conserva el significado de desconocido y muestra progreso; una lista vacía confirmada tiene su propio estado. Los usuarios que aún no están en caché también mantienen progreso y la pantalla se reconstruye al recibir `UpdateUser`.
- La lista sigue el orden autoritativo de `UpdateContactCloseBirthdays`; `HideContactCloseBirthdays` no limpia datos de forma optimista y espera la actualización de TDLib. Sus callbacks se publican en el hilo UI con guardas de destrucción.
- Commit de producto: `150c98addb5476ac3ce47b09fc259c2cdeea3e28`; 4 ficheros, 229 inserciones. Empujado a `origin/feature/official-flows`.
- Tag anotado `beta.400`: objeto `d76dfd84edef9cf1b6b6b52fa24c6d920299b26e`, peeled target `150c98addb5476ac3ce47b09fc259c2cdeea3e28`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.400> (prerelease), publicada el `2026-11-29T22:44:15Z`.
- Regresiones: `D:/Descargas/tgx update/tgx-close-birthdays-regressions.py`, 30/30 invariantes; registro `D:/Descargas/tgx update/verify-beta-400-close-birthdays.log`.
- Compilación incremental y cinco sabores finales aprobados. La primera corrida paralela de cinco sabores detectó una carrera previa entre tareas nativas que comparten `vkryl/leveldb/jni/leveldb/out/x86_64`; la repetición segura con `--no-parallel --max-workers=1` terminó `BUILD SUCCESSFUL in 2m 8s` sin limpiar ni borrar artefactos. Registro final: `D:/Descargas/tgx update/build-beta-400-five-flavors-serial.log`.
- APK ARM64 final: `BUILD SUCCESSFUL in 1m 41s`; 99.883.763 bytes; SHA-256 `44d3180c240e73dde563c9678aaf9d3f530791c1c2a420c6b283e8a706ed3f2a`.
- APK x64 final: `BUILD SUCCESSFUL in 1m 8s`; 107.036.886 bytes; SHA-256 `99742879dbe2d3228524c0c9219883b0ae56dc6eb11398a9ae62e92e35317f27`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, alineación y firma V2 válidas, 41.046 clases DEX y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`. Dos assets remotos `uploaded`, con tamaños y digests cotejados; evidencia en `D:/Descargas/tgx update/tgx-beta-1834-400-release/`.
- AVD `wrgram-test`: instalación `Success`, PID 5466 estable durante 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, cero excepciones fatales y cero entradas nuevas de crash. El `versionName` instalado incluye el sufijo nativo `-x64-debug`. Sin capturas ni interacción con chats; no se ocultaron cumpleaños reales ni se hizo una prueba TalkBack completa.
- Selección real del actualizador beta.399→beta.400: 9/9 invariantes; registro `D:/Descargas/tgx update/verify-beta-400-update-selection.log`.
- Los dos submódulos ajenos y `gradle/wrapper/gradle-wrapper.jar` quedaron fuera del commit y no se restauraron ni limpiaron. Los APK siguen siendo assets de release, no historial Git.

## Lote publicado beta.399 (2026-11-29)

- Admite encuestas normales con una opción no vacía y quizzes de una opción marcada como correcta; sigue rechazando listas vacías y quizzes sin respuesta correcta.
- `CreatePollController.java` conserva respuestas múltiples, combinaciones actuales de respuestas correctas y `pollAnswerCountMax`; el envío comprueba `options.isEmpty()` y, para quizzes, `correctOptionIds.isEmpty()`.
- Commit de producto: `afc9c93871093f2c82df848d1e71f1b587c1e0a9`; 1 fichero, 4 inserciones y 2 eliminaciones. Empujado a `origin/feature/official-flows`.
- Tag anotado `beta.399`: objeto `c1576968d26f68a31e9724df897ec799930a6907`, peeled target `afc9c93871093f2c82df848d1e71f1b587c1e0a9`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.399> (prerelease), publicada el `2026-11-29T21:57:25Z`.
- Regresiones: `D:/Descargas/tgx update/tgx-single-option-poll-regressions.py`, 11 aserciones de encuestas/quizzes más guardas de envío y límite del servidor; registro `D:/Descargas/tgx update/verify-beta-399-single-option-poll.log`.
- Compilación ARM64: `BUILD SUCCESSFUL in 46s`; x64: `BUILD SUCCESSFUL in 56s`; cinco sabores: `BUILD SUCCESSFUL in 1m 6s`. Registros `D:/Descargas/tgx update/build-beta-399-*.log`.
- APK ARM64: 99.881.323 bytes; SHA-256 `0b813e641117984f9d4c38924022e4583b42f31e597aa548d7daf149a24d55e8`.
- APK x64: 107.034.446 bytes; SHA-256 `38bdb8cb4e657d784796f7957023dab486b3189447c43dda697c59430b736b69`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, alineación y firma V2 válidas, 41.038 clases DEX y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`. Dos assets remotos `uploaded`, con tamaños y digests cotejados.
- AVD `wrgram-test`: instalación `Success`, PID 4814 estable durante 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, cero excepciones fatales y cero entradas nuevas de crash. Sin capturas ni interacción con chats; no se envió una encuesta real.
- Selección real del actualizador beta.398→beta.399: 9/9 invariantes; registro `D:/Descargas/tgx update/verify-beta-399-update-selection.log`.
- Los dos submódulos ajenos y `gradle/wrapper/gradle-wrapper.jar` quedaron fuera del commit y no se restauraron ni limpiaron. Los APK siguen siendo assets de release, no historial Git.

## Lote publicado beta.398 (2026-11-29)

- Añade mensaje opcional y selector público/privado a la compra directa de regalos coleccionables en reventa; reutiliza el compositor y los strings de `StarsGiftsController`.
- `StarsCollectibleController.java` revalida regalo, vendedor, precio, cuenta y `GetUserFullInfo` del destinatario antes de `SendResoldGift`. Respeta `giftTextLengthMax` por puntos de código y no cobra si falla la validación.
- Regla de mensajes pagados: texto vacío siempre permitido; sin cargo por mensajes, texto permitido; en Stars, el precio del regalo debe ser mayor o igual al precio del mensaje; en TON no se compara de forma insegura y el texto debe estar vacío si el destinatario cobra.
- Commit de producto: `cdd2ad58b50b23e152c3297af4382fb5f036e03e`; 1 fichero, 58 inserciones y 6 eliminaciones. Empujado a `origin/feature/official-flows`.
- Tag anotado `beta.398`: objeto `812232d3f8c961e7d8f204f23d6c14ceb9c6007f`, peeled target `cdd2ad58b50b23e152c3297af4382fb5f036e03e`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.398> (prerelease), publicada el `2026-11-29T21:47:28Z`.
- Regresiones: `D:/Descargas/tgx update/tgx-signed-resale-gifts-regressions.py`, 11 aserciones de restricción de pago/puntos de código más orden y guardas del flujo; registro `D:/Descargas/tgx update/verify-beta-398-signed-gifts.log`.
- Compilación ARM64: `BUILD SUCCESSFUL in 48s`; x64: `BUILD SUCCESSFUL in 41s`; cinco sabores: `BUILD SUCCESSFUL in 57s`. Registros `D:/Descargas/tgx update/build-beta-398-*.log`.
- APK ARM64: 99.881.319 bytes; SHA-256 `72c4ada6eaa4313b0166e7ba71ee18e8641a81de07035d00e163cbabbcfa6dcf`.
- APK x64: 107.034.446 bytes; SHA-256 `cf6968c39d2200c590633f0595d66dc44eee90e07c68d94f2d2c79848253096b`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, alineación y firma V2 válidas, 41.038 clases DEX y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`. Dos assets remotos `uploaded`, con tamaños y digests cotejados.
- AVD `wrgram-test`: instalación `Success`, PID 4614 estable durante 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, cero excepciones fatales y cero entradas nuevas de crash. Sin capturas ni interacción con chats. No se hizo una compra real con fondos.
- Selección real del actualizador beta.397→beta.398: 9/9 invariantes; registro `D:/Descargas/tgx update/verify-beta-398-update-selection.log`.
- Los dos submódulos ajenos y `gradle/wrapper/gradle-wrapper.jar` quedaron fuera del commit y no se restauraron ni limpiaron. Los APK siguen siendo assets de release, no historial Git.

## Lote publicado beta.397 (2026-11-29)

- Publica las correcciones de revisión posteriores a beta.396: regeneración de resúmenes estructurados, orden preorder de entidades RichText, etiquetas de enlaces, texto thinking y captiones de Instant View.
- Commit de producto: `db36af6787f452602328ba05afd640bf4f4afb6b`; 4 ficheros, 40 inserciones y 10 eliminaciones. Empujado a `origin/feature/official-flows`.
- Tag anotado `beta.397`: objeto `ef6a768a8827bb4409da43a13a0ce00ab08d49fb`, peeled target `db36af6787f452602328ba05afd640bf4f4afb6b`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.397> (prerelease), publicada el `2026-11-29T21:30:40Z`.
- Regresiones: `tgx-rich-message-regressions.py` pasa actualización estructurada, preorder/etiquetas, 109 rutas, 36 PageBlocks, 31 RichTexts, 48 previews y privacidad/pago; `check-github-update-version.py` pasa 9/9.
- Compilación ARM64: `BUILD SUCCESSFUL in 1m 3s`; x64: `BUILD SUCCESSFUL`; cinco sabores con tareas Java: `BUILD SUCCESSFUL in 58s`. Registros `D:/Descargas/tgx update/build-beta-397-*.log`.
- APK ARM64: 99.864.939 bytes; SHA-256 `8d06f3a1683fd3a1ce9c8667179373a987b6d288d69abbc40759222668689c08`.
- APK x64: 107.018.062 bytes; SHA-256 `929865497ddbef6ede24a6db05dec85e06b62dda4b4c7ce93dba0a1b9a886997`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, alineación y firma V2 válidas, 41.033 clases DEX y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`. Tamaños y SHA-256 remotos cotejados; dos assets `uploaded`.
- AVD `wrgram-test`: instalación `Success`, PID 4364 estable durante 15 segundos, `MainActivity` reanudada, `AuthorizationStateReady`, cero excepciones fatales y cero entradas nuevas de crash. Sin capturas ni interacción con chats.
- Selección real del actualizador beta.396→beta.397: 9/9 invariantes para ARM64/x64, orden inverso de la API, ABI ausente y desconocida; registro `D:/Descargas/tgx update/verify-beta-397-update-selection.log`.
- Los dos submódulos ajenos y `gradle/wrapper/gradle-wrapper.jar` quedaron fuera del commit y no se restauraron ni limpiaron. Los APK siguen siendo assets de release, no historial Git.

## Lote publicado beta.396 (2026-11-29)

- Cierra el inventario de mensajes no compatibles: los 109 constructores conocidos de `MessageContent` tienen ruta explícita. Sólo quedan tres exclusiones deliberadas: `MessageUnsupported` del servidor y los dos contenidos exclusivos de bots `MessagePassportDataReceived`/`MessageWebAppDataReceived`.
- Los mensajes estructurados y de servicio usan resúmenes semánticos en chat, previews, notificaciones, copia y resultados inline. Se omiten datos sensibles de pasaportes, facturas, widgets, TON y envíos; nunca se pagan facturas automáticamente.
- Instant View cubre 36/36 `PageBlock` y 31/31 `RichText`, incluidos documentos, encabezados, matemáticas, citas expandibles y filas de botones inertes. El botón inline `CopyText` usa la ruta accesible existente.
- Commit de producto: `712f93a62e44d12b05c33e24b676e6a07b9e9991`; 21 ficheros, 1.145 inserciones y 184 eliminaciones. Empujado a `origin/feature/official-flows`.
- Tag anotado `beta.396`: objeto `5cad1aae955a2fec9383ced0fb694be9987e1953`, peeled target `712f93a62e44d12b05c33e24b676e6a07b9e9991`. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.396> (prerelease), publicada el `2026-11-29T20:31:32Z`.
- Auditoría reproducible: `D:/Descargas/tgx update/tgx-rich-message-regressions.py`; 109 rutas de mensaje, 3 exclusiones deliberadas, 36 PageBlocks, 31 RichTexts, 48 previews push y 11 botones inline, más guardas de privacidad y pago nativo.
- Orden de versiones del actualizador: `D:/Descargas/tgx update/check-github-update-version.py`, 9/9 invariantes; registro `D:/Descargas/tgx update/verify-beta-396-update-version.log`.
- Build ARM64: `BUILD SUCCESSFUL in 36s`, 215 tareas; `D:/Descargas/tgx update/build-beta-396-arm64.log`.
- APK ARM64: `TGX-Example-0.29.2.1834-beta.396-arm64-v8a-debug.apk`; 99.864.939 bytes; SHA-256 `b883c1eeaab6bc1bdb5aa237d6c59c10a1309236e2a7bdd7c21c8ab74b15e224`.
- Build x64: `BUILD SUCCESSFUL in 1m 7s`, 215 tareas; `D:/Descargas/tgx update/build-beta-396-x64.log`.
- APK x64: `TGX-Example-0.29.2.1834-beta.396-x64-debug.apk`; 107.018.062 bytes; SHA-256 `dfcda0761350154fdf788a011834c4d51668d5ffd9bc4eb9ee1c1305eb8d8045`.
- Ambos APK: paquete `org.example.tgx`, `versionName` completa con ABI/debug, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, alineación válida, firma V2 y 41.033 clases DEX. Certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; clases nuevas verificadas. Tamaños y SHA-256 remotos cotejados; dos assets `uploaded`.
- AVD `wrgram-test`, x86_64 con GPU del host: instalación `Success`; PID 3777 estable durante 15 segundos; `MainActivity` reanudada; `AuthorizationStateReady`; cero excepciones fatales y cero entradas nuevas de crash. Sin capturas ni interacción con chats. Evidencia en `D:/Descargas/tgx update/tgx-beta-1834-396-device/`.
- Selección real del actualizador contra las releases de GitHub: `D:/Descargas/tgx update/check-github-update-selection-beta396.py`, 9/9 invariantes; beta.395 selecciona beta.396 para ARM64/x64, beta.396 no se actualiza a sí misma y se rechazan ABI ausente/desconocida. La descarga e instalación automática completa en la app sigue pendiente.
- Revisión posterior a la publicación: se corrigieron localmente la regeneración de resúmenes al actualizar mensajes estructurados, el orden preorder de entidades RichText anidadas y la pérdida de etiquetas de enlaces, captiones de mapa/embebidos, cabecera de artículos relacionados, texto de bloques thinking y captiones sin medios de collage/slideshow. Regresiones en `D:/Descargas/tgx update/verify-beta-396-post-review-regressions.log`; compilación `BUILD SUCCESSFUL in 55s` en `D:/Descargas/tgx update/build-beta-396-post-review-fixes.log`.
- Esas correcciones posteriores no están en el commit, tag ni APK beta.396. En el momento de documentar beta.396 no se había creado beta.397; posteriormente, con autorización para esta secuencia, se publicaron como beta.397 sin sustituir assets de beta.396. Ver «Lote publicado beta.397».
- Límites reales de beta.396: medios de pago sólo como resumen, miniaturas de mensajes ricos incompletas, botones RichText inertes y TalkBack pendiente. El assemble conjunto de los cinco sabores no terminó en esta continuación; los dos APK `latest` de release sí se construyeron y verificaron por separado.
- Los dos submódulos ajenos y `gradle/wrapper/gradle-wrapper.jar` quedaron fuera del commit de producto y no se restauraron ni limpiaron. Los APK son assets de release, no historial Git.

## Lote publicado beta.395 (2026-11-29)

- Reúne la corrección del comparador del actualizador y cuatro lotes de accesibilidad: cuatro superficies decorativas, `PageBlockFile`/`CustomResultView`, `SwirlView` y el botón de emoji del compositor.
- Commit de producto: `3acb701a5d4d3c1575b76df47cc750b8712569a2`; 13 ficheros de producto, 154 inserciones y 17 eliminaciones. Empujado a `origin/feature/official-flows`.
- Tag anotado `beta.395`: objeto `47a3b180d6558eb58e8bdc2bbab79a8ceac5f19a`, apunta al commit de producto. La documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.395> (prerelease), publicada el `2026-11-29T17:32:48Z`.
- Auditorías reproducibles sobre el árbol acumulado anterior al commit: actualizador 9/9 y selección 8/8, decorativas 29/29, `PageBlockFile` 58/58, `SwirlView` 43/43 y emoji 38/38; total 185/185.
- Compilación conjunta de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs` sobre el árbol de release: `BUILD SUCCESSFUL in 18s`, 470 tareas (6 ejecutadas, 3 desde caché, 461 actualizadas); `D:/Descargas/tgx update/build-beta-395-five-flavors.log`.
- Build ARM64: `BUILD SUCCESSFUL in 1m 32s`, 215 tareas; `D:/Descargas/tgx update/build-beta-395-arm64.log`.
- APK ARM64: `TGX-Example-0.29.2.1834-beta.395-arm64-v8a-debug.apk`; 99.790.379 bytes; SHA-256 `d98b334412065af0160b0dd27e43b52455604cab4d9900325b9ad8972aa00d3b`.
- Build x64: `BUILD SUCCESSFUL in 46s`, 215 tareas; `D:/Descargas/tgx update/build-beta-395-x64.log`.
- APK x64: `TGX-Example-0.29.2.1834-beta.395-x64-debug.apk`; 106.943.502 bytes; SHA-256 `3227dc5bd2368201aca3512fb6f0286bdd9fbb28c2f32574b9d652a93ab9b67b`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, `zipalign -c -p 4` válido y firma V2 con el certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`. Tamaños y SHA-256 remotos cotejados; assets `uploaded`.
- AVD `wrgram-test`, x86_64 con GPU del host: instalación `Success`; arranque en frío `Status: ok`, `TotalTime: 2605`, `WaitTime: 2609`; PID 3900, `MainActivity` en primer plano, `AuthorizationStateReady` y búfer de crash sin entradas fatales. Sin capturas ni interacción con la lista de chats.
- Evidencia: `D:/Descargas/tgx update/device-beta-395-launch.log`, `device-beta-395-activities.log`, `device-beta-395-logcat.log`, `device-beta-395-crash.log` y `release-beta-395-verification.json`.
- `AI_CONTINUATION.md`, los dos submódulos ajenos y `gradle/wrapper/gradle-wrapper.jar` quedaron fuera del commit de producto. Los APK son assets de release, no historial Git.
- Pendiente real: validación funcional específica con TalkBack de las cuatro superficies decorativas, `PageBlockFile`, `SwirlView` y el botón de emoji; el fallback antiguo de `SwirlView` sólo está cubierto por arnés.
- Pendiente real: probar detección, descarga e instalación automática desde beta.395 hacia una release posterior; la migración manual desde beta.393/beta.394 sigue necesaria por el comparador roto.

## Lote publicado beta.392 (2026-11-27)

- `CircleCounterBadgeView` ahora delega la descripción al `CircleButton` real y propaga `setEnabled`; la galería etiqueta su cámara y la búsqueda del chat etiqueta resultado anterior/siguiente con recursos localizados.
- Los dos accesos de desbloqueo biométrico de `PasscodeController` usan la etiqueta existente `passcode_biometrics`.
- `ViewPagerPositionView`, `CameraBlurView` y `WebsiteEmptyImageView` quedan marcados como decorativos.
- Verificación estática: 11 invariantes de accesibilidad en verde.
- Commit de producto: `9733f3336f8241074a5b7a5f2103030cdfc45f45`; empujado a `origin/feature/official-flows`.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.392> (prerelease); tag y target apuntan al commit de producto, y la documentación va en un commit posterior sin mover el tag.
- Build arm64: `:app:assembleLatestDebug -Pabi=arm64 -PbetaVersionSuffix=-beta.392 --offline`, `BUILD SUCCESSFUL in 1m 6s`.
- APK arm64: `TGX-Example-0.29.2.1834-beta.392-arm64-v8a-debug.apk`; versión `0.29.2.1834-beta.392-arm64-v8a-debug`; tamaño `99.730.151` bytes; SHA-256 `d782c3928090a0bfe443047ceddd90e988313bb202bc896630135d9fc4d7f3a3`.
- Build x64: el mismo comando con `-Pabi=x86_64`, `BUILD SUCCESSFUL in 1m 8s`.
- APK x64: `TGX-Example-0.29.2.1834-beta.392-x64-debug.apk`; versión `0.29.2.1834-beta.392-x64-debug`; tamaño `106.883.274` bytes; SHA-256 `a8cee6ca2069bc3d3d42f6e575f82919564c5242f7700cabdeb5ffba074f327b`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, target SDK 37, firma V2 válida y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; tamaños y digestos remotos cotejados.
- Dispositivo: no hay uno utilizable (`adb` muestra un transporte `offline`), por lo que la prueba en pantalla queda pendiente.
- Los submódulos y `gradle-wrapper.jar` siguen sin tocarse.

## Lote publicado beta.393 (2026-11-27)

- `GitHubUpdateClient` consulta `https://api.github.com/repos/webr0m/Telegram-X/releases?per_page=20`, incluye prereleases y elige el APK más reciente compatible con ABI y sabor SDK.
- La descarga se hace en streaming al directorio privado `externalFilesDir/updates`, con progreso, cancelación, límite de 512 MB, verificación de tamaño y SHA-256, y renombrado atómico desde `.part`.
- Antes de abrir el instalador se validan paquete, `versionName` y coincidencia de firma con la app instalada; `FileProvider` expone sólo el directorio `updates/`.
- `AppUpdater` conserva los modos prompt/always/sólo Wi-Fi/never, limita las consultas automáticas a una cada 15 minutos y permite forzar la comprobación manual.
- Los enlaces de actualización y beta subscription apuntan a `https://github.com/webr0m/Telegram-X/releases`; el canal anterior de Telegram/Play sólo se usa si no hay configuración GitHub.
- Commit de producto: `a62efe16bc9aea5ea13194723f451704b172627b`, empujado a `origin/feature/official-flows`.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.393> (prerelease); el tag anotado apunta al commit de producto.
- Build arm64: `:app:assembleLatestDebug -Pabi=arm64 -PbetaVersionSuffix=-beta.393 --offline`; `BUILD SUCCESSFUL` (`D:/Descargas/tgx update/build-beta-393-arm64.log`).
- APK arm64: `TGX-Example-0.29.2.1834-beta.393-arm64-v8a-debug.apk`; 99.762.967 bytes; SHA-256 `f4bcfc75d7a23938eac935ab675c544729ff835407cdd30776bd45b697fd19a3`.
- Build x64: el mismo comando con `-Pabi=x86_64`; `BUILD SUCCESSFUL` (`D:/Descargas/tgx update/build-beta-393-x64.log`).
- APK x64: `TGX-Example-0.29.2.1834-beta.393-x64-debug.apk`; 106.916.090 bytes; SHA-256 `ef2da77c4f8cd253adb44e52f9c9473cbe8acdcef6fe660b92ebc911cdfcede0`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, `minSdk=33`, `targetSdk=37`, firma V2 válida y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; tamaños y digestos remotos cotejados, assets `uploaded`.
- Compilación de producto: cinco sabores disponibles (latest, lollipop, marshmallow, nop y qrs), `BUILD SUCCESSFUL in 47s` (`D:/Descargas/tgx update/build-github-updater-final.log`).
- Dispositivo: la prueba funcional del actualizador sigue pendiente porque el único transporte ADB estaba `offline`.
- Migración: quien tenga beta.392 debe instalar beta.393 manualmente una vez, porque beta.392 no contiene el nuevo actualizador. La primera actualización automática real podrá comprobarse desde beta.393 hacia una release posterior.
- Las próximas betas deben seguir firmándose con el mismo certificado; si cambia la clave, el actualizador rechazará el APK.

## Lote publicado beta.394 (2026-11-28)

- Reúne los ocho lotes de accesibilidad `CameraControlButton`, `HeaderButton`, `RelativeSessionLayout`, `MenuMoreWrap`, `GiftHeaderView`, `MiniAppController`, `ShareController` y `ToggleHeaderView2`.
- `ToggleHeaderView2` dibuja título y subtítulo con `Canvas` y ahora publica ambos en un único `contentDescription`, actualizado sólo cuando cambia el texto y con `TYPE_WINDOW_CONTENT_CHANGED`. Cubre el filtro global de chats y los estados de la cabecera de traducción.
- La revisión previa detectó y corrigió una regresión de `HeaderView`: el menú promocionado conservaba la ocultación de la vista previa. Ahora guarda la importancia exacta de cada nodo y la restaura al promoverlo.
- Auditoría final conjunta: 25/25 invariantes en verde. Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 42s`, registro en `D:/Descargas/tgx update/build-toggle-header-a11y-final.log`.
- Commit de producto: `db6decdebd514e4779e722a38d5a04471a930d33`; empujado a `origin/feature/official-flows`. El tag anotado `beta.394` apunta a ese commit y la documentación va en un commit posterior sin moverlo.
- Release: <https://github.com/webr0m/Telegram-X/releases/tag/beta.394> (prerelease).
- Build arm64: `:app:assembleLatestDebug -Pabi=arm64 -PbetaVersionSuffix=-beta.394 --offline`; `BUILD SUCCESSFUL in 1m 44s`, registro en `D:/Descargas/tgx update/build-beta-394-arm64.log`.
- APK arm64: `TGX-Example-0.29.2.1834-beta.394-arm64-v8a-debug.apk`; 99.790.379 bytes; SHA-256 `b3beb3ef71b82c731bfddf8c544e1f819cd9997c038dd17c7d761f0018e878eb`.
- Build x64: el mismo comando con `-Pabi=x86_64`; `BUILD SUCCESSFUL in 1m 5s`, registro en `D:/Descargas/tgx update/build-beta-394-x64.log`.
- APK x64: `TGX-Example-0.29.2.1834-beta.394-x64-debug.apk`; 106.943.502 bytes; SHA-256 `f139f8e1b7be62f2adae1d5c5847bb6b47a701901959f44da00de42acd42a0f2`.
- Ambos APK: paquete `org.example.tgx`, `versionCode=1834000`, minSdk 33, target SDK 37, ABI correcto, firma V2 válida y certificado debug `6e9530ff0d13b296292dad593eb82770c5bc25147a05e6bb32a7afca36adf15f`; tamaños y digestos remotos cotejados, assets `uploaded`.
- Dispositivo: TalkBack sigue sin probarse porque ADB sólo muestra `127.0.0.1:5037 offline`. También sigue pendiente comprobar una actualización automática real desde beta.393.
- Los submódulos y `gradle-wrapper.jar` conservan sus cambios previos ajenos y no entraron en el commit.

## Lote local CameraControlButton (2026-11-27, publicado en beta.394)

- `CameraControlButton` asocia sus cinco iconos a recursos localizados: cambiar a cámara trasera/delantera y flash off/on/automático.
- La descripción se actualiza tanto en `setIconRes` como en `changeIcon`; el giro de cámara la cambia al sustituir el icono y emite `TYPE_WINDOW_CONTENT_CHANGED`.
- `RecordAudioVideoController` etiqueta el wrapper clicable del botón de vídeo circular, actualiza su descripción al cambiar de cámara y marca el `CameraControlButton` hijo como `IMPORTANT_FOR_ACCESSIBILITY_NO` para evitar un nodo duplicado.
- Recursos añadidos en `app/src/main/res/values/strings.xml`: `AccessibilitySwitchToRearCamera`, `AccessibilitySwitchToFrontCamera`, `AccessibilityFlashOff`, `AccessibilityFlashOn` y `AccessibilityFlashAuto`.
- Verificación estática: 19 invariantes en verde (unicidad XML, mapeo icono → recurso, actualización de descripción, anuncio de cambios y wrapper accesible único).
- Compilación final: `:app:compileLatestDebugJavaWithJavac`, `:app:compileLollipopDebugJavaWithJavac`, `:app:compileMarshmallowDebugJavaWithJavac`, `:app:compileNopDebugJavaWithJavac` y `:app:compileQrsDebugJavaWithJavac`; `BUILD SUCCESSFUL in 50s` (`D:/Descargas/tgx update/build-camera-control-a11y.log`).
- El primer intento usó un `switch` sobre IDs de `R.drawable`, que no son constantes en esta configuración; se sustituyó por comparaciones directas antes de la compilación final.
- `git diff --check` limpio. Dispositivo no probado: `adb devices -l` sigue mostrando sólo `127.0.0.1:5037 offline`.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Lote local HeaderButton (2026-11-28, publicado en beta.394)

- `HeaderButton` añade `setContentDescriptionRes` para etiquetas localizadas con argumentos, anuncio de `TYPE_WINDOW_CONTENT_CHANGED` sólo cuando cambia la descripción, estado accesible checked/checkable y un gate de `performClick` que exige vista visible, habilitada y alfa mayor que cero.
- `HeaderView` etiqueta sus helpers estables (Done, Reply, Edit, Copy, View, Retry, Delete, Share, More y Search); `BackHeaderButton`, `LockHeaderButton`, `StopwatchHeaderButton` y `ClearButton` derivan la etiqueta de su acción o estado real.
- Los IDs ambiguos se corrigen en cada pantalla según el clic: seleccionar archivos, elegir un bot inline, abrir galería, procesar solicitudes de ingreso, bloquear usuario, eliminar historial de llamadas, abrir un juego externo, copiar enlace, editar foto, PiP y acciones de mensajes.
- Los estados dinámicos actualizan icono y etiqueta juntos: PIN/fijado, mute/silenciado, bloqueo de app, temporizador de auto-borrado con valor, traducción/detener traducción y toggle de cadenas sin traducir con estado checked.
- Los menús de vista previa de `HeaderView` quedan fuera del árbol accesible; los menús real/transformado de `ProfileController` alternan su accesibilidad, los botones de multimedia deshabilitados dejan de ser nodos y las decoraciones de vista previa de carpetas no son clicables ni accesibles.
- `EmojiStatusSelectorEmojiPage` sincroniza el factor de `ClearButton` para que sólo sea accionable al completar su aparición; `ClearButton` sincroniza `enabled` con ese factor.
- Se añadieron 16 recursos `Accessibility*` en `app/src/main/res/values/strings.xml`.
- Verificación estática: 30/30 invariantes en verde (API y eventos, helpers, subclases, estados dinámicos, duplicados, decorativos y unicidad de recursos).
- Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 29s`.
- `git diff --check` limpio. TalkBack no probado en dispositivo: ADB sigue sin un transporte utilizable.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Lote local RelativeSessionLayout (2026-11-28, publicado en beta.394)

- `RelativeSessionLayout` publica la acción personalizada «Terminate session» mediante `AccessibilityNodeInfoCompat.AccessibilityActionCompat`, resolviendo el bloqueo del `AccessibilityAction` de plataforma.
- `SettingsSessionsController` instala o retira la acción al vincular cada fila y comparte `canRemoveSession` con el callback de swipe. Sólo otras sesiones habilitadas, sin terminación global o individual en curso, exponen la acción; la sesión actual no la expone.
- La acción abre `killSession`, el mismo diálogo de confirmación que el swipe, en vez de terminar directamente la sesión. Publicación y despacho exigen API 21+, listener, vista visible, habilitada y alfa mayor que cero; el cambio de listener emite `TYPE_WINDOW_CONTENT_CHANGED`.
- Verificación estática: 15/15 invariantes en verde (API compatible, etiqueta localizada, gates, predicado compartido, reciclaje, confirmación y ausencia de destrucción directa).
- Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 29s`, 459 tareas accionables (16 ejecutadas, 443 actualizadas).
- `git diff --check` limpio. TalkBack no probado en dispositivo: ADB sólo muestra `127.0.0.1:5037 offline`.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Lote local MenuMoreWrap (2026-11-28, publicado en beta.394)

- `MenuMoreWrap.addItem(Tdlib, MenuItem, OnClickListener)` consolida título y subtítulo de las filas ricas en un único `contentDescription` del `FrameLayoutFix` clicable. Los `NoScrollTextView` hijos quedan fuera del árbol accesible para evitar que TalkBack repita el texto; cubre las selecciones de remitente de mensajes y adjuntos.
- Las filas con checkbox publican `checkable` y `checked` en `onInitializeAccessibilityNodeInfo`; al alternar el valor actualizan `TYPE_WINDOW_CONTENT_CHANGED` antes de ejecutar el listener existente. También aplica a «Hide media» en el visor multimedia.
- El overload simple basado en `TextView` conserva su semántica nativa y `MenuMoreWrapAbstract` no se modifica porque sólo controla dimensiones y animación del popup.
- Verificación estática: 14/14 invariantes en verde (etiqueta consolidada, hijos ocultos, estado del checkbox, anuncio de cambio y preservación de listeners/IDs).
- La primera compilación falló en los cinco sabores porque el override anónimo se declaró `protected`; se corrigió a `public`, la firma requerida por `View`.
- Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 30s`, 459 tareas accionables (16 ejecutadas, 443 actualizadas).
- `git diff --check` limpio. TalkBack no probado en dispositivo: ADB sólo muestra `127.0.0.1:5037 offline`.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Lote local GiftHeaderView (2026-11-28, publicado en beta.394)

- `GiftHeaderView` dibujaba la cabecera y la descripción con `Canvas`, sin hijos ni `contentDescription`: ambos textos eran invisibles para TalkBack. Ahora publica un único nodo con cabecera y descripción separadas por salto de línea.
- `buildContent` crea una sola vez el header localizado y el `TdApi.FormattedText` procesado, y los comparte entre los `TextWrapper` que dibujan y la descripción accesible. Se usa `description.text`, no el markdown crudo, para no anunciar asteriscos.
- La descripción se actualiza al medir y al cambiar los recursos; `TextUtils.equals` evita anuncios repetidos y `TYPE_WINDOW_CONTENT_CHANGED` sólo se envía cuando cambia el texto real. La vista sigue sin ser clicable y no añade hijos, listeners ni recursos.
- `GiftCodeController` conserva los pares `GiftLink/GiftLinkDesc` y `GiftLinkActivated/GiftLinkActivatedDesc`; `SettingHolder` no necesita cambios.
- Verificación estática: 14/14 invariantes en verde (texto compartido con pintura, descripción procesada, nodo único, comparación de cambios, recursos activados/no activados y ausencia de acciones).
- La primera compilación falló por un import incorrecto de `TdApi`; se corrigió a `org.drinkless.tdlib.TdApi`, el paquete usado por el proyecto.
- Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 23s`, 459 tareas accionables (16 ejecutadas, 443 actualizadas), registro en `D:/Descargas/tgx update/build-gift-header-a11y.log`.
- `git diff --check` limpio. TalkBack no probado en dispositivo: ADB sólo muestra `127.0.0.1:5037 offline`.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Lote local MiniAppController (2026-11-28, publicado en beta.394)

- El `MiniAppViewport` host era clicable para expandir, pero no tenía descripción accesible; el handle sí expone «Expand» y ejecuta la misma acción. El host queda con `IMPORTANT_FOR_ACCESSIBILITY_NO`, eliminando el nodo duplicado sin usar `NO_HIDE_DESCENDANTS`.
- La exclusión sólo afecta la semántica del host: conserva su listener táctil, el handle etiquetado, el arrastre vertical, el `WebView` y todos sus descendientes. `MiniAppViewport` no se modifica.
- Siguen disponibles las cuatro vías de expansión: toque en el host, clic accesible del handle, arrastre hacia arriba del handle y evento `web_app_expand` del bridge. El gesto hacia abajo para minimizar también se conserva.
- Verificación estática: 12/12 invariantes en verde (host único excluido, descendientes preservados, handle localizado, listeners, cuatro expansiones, `WebView` accesible y recursos en inglés/español).
- Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 1m 29s`, registro en `D:/Descargas/tgx update/build-miniapp-host-a11y.log`.
- `git diff --check` limpio. TalkBack no probado en dispositivo: ADB sólo muestra `127.0.0.1:5037 offline`.
- Prueba pendiente: abrir una Mini App compacta, confirmar un único nodo «Expand», expandir con TalkBack, navegar el contenido del `WebView` y comprobar que el arrastre táctil de minimizar/expandir sigue funcionando.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Lote local ShareController (2026-11-28, publicado en beta.394)

- El botón de envío `btn_done` era un `CustomImageView` clicable sin descripción accesible; ahora usa el recurso existente `R.string.Send`, sin cambiar el envío ni la programación de mensajes.
- `btn_emoji` cambiaba entre iconos de emoji, formato, cierre y teclado sin etiqueta. `setEmojiButtonIcon` actualiza icono y descripción juntos en los seis puntos de cambio: «Open emoji keyboard», «Open text formatting», «Close emoji keyboard» o «Show keyboard», según `emojiShown`, `emojiState` y el icono objetivo.
- `TextUtils.equals` evita reasignaciones repetidas y `TYPE_WINDOW_CONTENT_CHANGED` sólo se anuncia cuando cambia la acción real. `processEmojiClick`, el panel existente y `sendMenu.attachToView(okButton)` se conservan.
- Se añadieron cuatro recursos `Accessibility*` en inglés en `app/src/main/res/values/strings.xml`; el resto de idiomas usa el fallback en inglés hasta traducirlos.
- Verificación estática: 13/13 invariantes en verde (envío etiquetado, seis cambios centralizados, mapeo de estados, comparación de descripciones, evento de cambio y conservación de acciones).
- Compilación final de `latest`, `lollipop`, `marshmallow`, `nop` y `qrs`: `BUILD SUCCESSFUL in 1m 19s`, registro en `D:/Descargas/tgx update/build-share-controller-a11y.log`.
- `git diff --check` limpio. TalkBack no probado en dispositivo: ADB sólo muestra `127.0.0.1:5037 offline`.
- Prueba pendiente: recorrer los cuatro estados del botón de emoji/formato con TalkBack, confirmar que cada etiqueta activa la acción esperada y verificar el envío y la programación desde el menú existente.
- Este lote quedó incluido en el commit de producto `db6decde` y en el prerelease beta.394.

## Comandos de referencia
Compilar:
``powershell
$env:JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.5.102-hotspot"
$env:PATH="C:\Program Files\Microsoft\jdk-25.0.5.102-hotspot\\bin;C:\Program Files\Microsoft\jdk-25.0.5.102-hotspot\bin;C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot\bin;C:\WINDOWS\system32;C:\WINDOWS;C:\WINDOWS\System32\Wbem;C:\WINDOWS\System32\WindowsPowerShell\v1.0\;C:\WINDOWS\System32\OpenSSH\;C:\Program Files\PuTTY\;C:\Program Files\dotnet\;C:\Program Files (x86)\cloudflared\;C:\Windows\System32\Scripts\;C:\Program Files\Git\cmd;C:\Program Files\GitHub CLI\;C:\Program Files\Calibre2\;C:\Program Files\nodejs\;C:\Program Files\Cloudflare\Cloudflare WARP\;C:\Users\ridro_nr05yut\AppData\Local\Programs\gitleaks;C:\Users\ridro_nr05yut\.cargo\bin;C:\Users\ridro_nr05yut\AppData\Local\Programs\Streamlink\bin;C:\WINDOWS\system32;C:\WINDOWS;C:\WINDOWS\System32\Wbem;C:\WINDOWS\System32\WindowsPowerShell\v1.0\;C:\WINDOWS\System32\OpenSSH\;C:\Program Files\PuTTY\;C:\Program Files\dotnet\;C:\Program Files (x86)\cloudflared\;C:\Windows\System32\Scripts\;C:\Program Files\Git\cmd;C:\Program Files\GitHub CLI\;C:\Users\ridro_nr05yut\AppData\Local\Programs\Python\Python313;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WindowsApps;C:\Users\ridro_nr05yut\instl\teldrive;C:\Users\ridro_nr05yut\.installer\bin;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WindowsApps;C:\Users\ridro_nr05yut\AppData\Local\Programs\Microsoft VS Code\bin;C:\Users\ridro_nr05yut\AppData\Local\GitHubDesktop\bin;C:\Program Files\socialstream;C:\Users\ridro_nr05yut\AppData\Local\Programs\DockerDesktop\resources\bin;C:\Users\ridro_nr05yut\AppData\Local\Programs\Ollama;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\CaddyServer.Caddy_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Users\ridro_nr05yut\.dotnet\tools;C:\Users\ridro_nr05yut\AppData\Local\Programs\Microsoft VS Code\bin\copilot-shim;C:\Users\ridro_nr05yut\AppData\Roaming\npm;C:\Users\ridro_nr05yut\AppData\Local\Programs\glab;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\aria2.aria2_Microsoft.Winget.Source_8wekyb3d8bbwe\aria2-1.37.0-win-64bit-build1;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\nilaoda.N_m3u8DL-RE_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\DenoLand.Deno_Microsoft.Winget.Source_8wekyb3d8bbwe;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\yt-dlp.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-N-127043-g5a54fcf75e-win64-gpl\bin;C:\Users\ridro_nr05yut\AppData\Local\Microsoft\WinGet\Packages\yt-dlp.yt-dlp_Microsoft.Winget.Source_8wekyb3d8bbwe"
cd D:\Descargas\tgx
.\gradlew :app:assembleLatestDebug '-Pabi=arm64' '-PbetaVersionSuffix=-beta.NNN' --offline
``

Publicar (sólo con autorización explícita del owner para beta.NNN):
``powershell
git add <archivos>
git commit -m "feat(a11y): ..."
git push origin feature/official-flows
gh release create beta.NNN "app/build/outputs/apk/latest/debug/TGX-Example-0.29.2.1834-beta.NNN-arm64-v8a-debug.apk" --repo webr0m/Telegram-X --title "beta.NNN" --notes "..." --prerelease
``
