# Cash Counter 1.2 — Android

Proyecto Android en Kotlin + Jetpack Compose.

## Funciones
- Conteo de billetes y monedas en columnas separadas, con desplazamiento vertical compartido.
- Denominaciones precargadas automáticamente según el código de moneda seleccionado (USD, EUR, COP, PEN, MXN, ARS, CLP, BRL, GBP, CAD, AUD y JPY).
- Cada denominación permite usar los botones + y - o escribir directamente la cantidad.
- Botón «Borrar todo» para reiniciar el conteo.
- Calculadora de cambio con billetes a la izquierda y monedas a la derecha; ambas columnas se desplazan juntas.
- Icono para borrar de una vez el desglose de cambio, sin borrar el valor de compra ni el dinero recibido.
- Navegación inferior más compacta, con indicador rojo para la sección seleccionada.
- El gesto de retroceso desde Configuración regresa a la pantalla principal.
- Configuración de moneda/país, idioma español/inglés y apariencia clara, oscura o según el sistema.
- Integración de Google Mobile Ads Next-Gen SDK con banner adaptable.

## Anuncios
- ID de aplicación: `ca-app-pub-6949717503043005~6776370602`.
- ID de banner: `ca-app-pub-6949717503043005/9159825519`.
- Debug utiliza el ID oficial de prueba de Google; Release utiliza el ID real.
- Antes de distribuir, completar privacidad/consentimiento y verificar la aprobación de AdMob. No hacer clic en anuncios propios.

## Requisitos
- JDK 17.
- Android SDK compileSdk 35; minSdk 24.

Este ZIP contiene el código fuente, no un APK compilado. La compilación se realiza mediante el flujo de GitHub Actions configurado en el repositorio.
