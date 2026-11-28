# FiadoFácil

App Android (Java) para controlar los fiados de la **Bodega Cruz de Chalpón** (Miracosta, Chota, Cajamarca).
Paquete: `com.fiadofacil.respaldo` · Arquitectura MVVM (Activity → ViewModel → Repository → Room / Retrofit / Firebase).

## Novedades de esta versión
### Lo último
- **Aviso de nueva versión (sin Play Store):** al abrir la app (y en ⋮ → *Buscar actualización*) se revisa el documento `config/app` de Firestore. Si su `versionCode` es mayor que el de la app instalada, aparece *Nueva versión disponible → Actualizar*, que abre el enlace del APK.
  - Campos de `config/app`: `versionCode` (número), `versionName` (texto), `apkUrl` (enlace de descarga), `novedades` (texto, opcional), `obligatoria` (true/false, opcional).
  - Las reglas de `firebase/firestore.rules` ahora permiten leer `config` (solo lectura).
- **Versión 1.1 (versionCode 2).** Sube el `versionCode` en `app/build.gradle` en cada versión nueva.
- **Firma de producción:** con un `keystore.properties` en la carpeta raíz (storeFile, storePassword, keyAlias, keyPassword), la versión *release* se firma sola con tu llave. Nunca compartas la llave ni ese archivo.
- **Respaldo inteligente:** la nube recibe solo lo nuevo o lo que cambió desde el último respaldo (cada registro guarda una «huella»). Un respaldo diario gasta unas pocas decenas de escrituras aunque la bodega tenga años de datos, siempre dentro del plan gratis.
- **Respaldo automático diario** (WorkManager): por defecto a las **10:00 p. m.**, solo si hay internet y con sesión de Firebase. Se activa/desactiva y se cambia la hora en *Resumen → Respaldo de datos*. Si a esa hora no hay señal, se hace apenas vuelva el internet.
  - En celulares Xiaomi/Redmi (MIUI/HyperOS) conviene permitir *Inicio automático* y poner *Ahorro de batería: Sin restricciones* para FiadoFácil.
- **Precio unitario de cada producto** en la boleta (a la derecha), en el comprobante de texto y en el historial del cliente. Se guarda el precio del momento del fiado; los fiados antiguos toman el precio del catálogo. Los productos repetidos salen como «2 × Gaseosa · S/ 2.50 c/u».
- **Recordatorio más corto y cordial** por WhatsApp (saludo, saldo, Yape y firma «Bodega Cruz de Chalpón – Miracosta»); el detalle va en la boleta.
- **Nuevo nombre: FiadoFácil**, con **ícono nuevo** (toldo, bodega con cruz y check) y logo con el nombre en la bienvenida y el login.
- **Login con banner**: toldo, logo, nombre de la bodega y lema.
- **Boleta PNG** con el mismo diseño del banner: toldo, degradado verde y logo de la bodega.
- **Registrar pago**: a la derecha de *Deuda / Pago* se ve **cuánto debe** el cliente elegido, y en *Pago* aparece el botón **Pagar todo** que pone el total en el monto.
- Botón *Elegir de mis contactos* en azul suave.
- El proyecto, el paquete (`com.fiadofacil.respaldo`) y las copias de respaldo antiguas siguen funcionando; no hace falta desinstalar.

### Diseño nuevo
- **Pantalla de bienvenida** con el logo de MiFiadoFacil (animación de entrada).
- **Franja fija "BODEGA CRUZ DE CHALPÓN"** arriba en todas las pantallas, con el logo de la bodega (tienda con toldo y cruz). Si cambias el nombre en *Datos de la bodega*, la franja se actualiza.
- **Banner de saludo en Clientes:** "¡Buenos días/tardes/noches!", cuánto te deben hoy (el monto se anima) y cuántos clientes están en rojo.
- **Gráfico en Resumen:** barras de *fiado* (rojo) vs. *cobrado* (verde) de las últimas 6 semanas, dibujado con Canvas (sin librerías).
- **Desliza un cliente a la derecha → Cobrar:** abre *Registrar pago* con el cliente ya elegido.
- **Modo oscuro manual:** botón de la luna / sol arriba en *Clientes*. Se recuerda al volver a abrir la app.
- **Categorías con ícono y color** (Abarrotes, Bebidas, Lácteos, Panadería, Limpieza, Aseo, Otros) en el catálogo y en los productos que lleva el cliente. Se detectan solas por el nombre.
- **Foto del producto** al crear o editar un producto del catálogo (galería o cámara).
- **Elegir de mis contactos** (dentro de *Nuevo cliente*): la app pide permiso de Contactos una vez y muestra su propia lista con buscador (así funciona también en Xiaomi/MIUI). Si no das permiso, intenta con la agenda del sistema.
- **Frase del día** en el banner de *Clientes*: una frase distinta cada día (136 frases). Tócala para verla completa o compartirla.
- **¿Olvidaste tu contraseña o correo?** en el inicio de sesión:
  - Con Firebase: te llega un enlace a tu correo para crear una contraseña nueva.
  - En modo local: al crear la cuenta la app te da un **código de recuperación** (ej. `K7PM-Q2XD`); con él pones una contraseña nueva. Las cuentas antiguas sin código se restablecen con el correo y reciben su código.
  - *Olvidé mi correo* muestra el correo usado en ese celular.
- Animaciones suaves al cambiar de pantalla y en las listas, sombras en las tarjetas e ilustraciones cuando una lista está vacía.
- Base de datos versión 5 (se agregan `categoria` e `imagen` a productos). **No hace falta desinstalar**: la migración conserva tus datos.

### Anteriores
- **Mis productos (catálogo):** menú ⋮ → *Mis productos*. Trae 60 productos típicos de bodega con precio referencial; puedes agregar, cambiar precios y eliminar. Desde ahí, menú ⋮ → *Importar de internet (API REST)* trae más productos de Open Food Facts.
- **API REST real (Open Food Facts):** *Actualizar catálogo* descarga productos que se venden en Perú (JSON con Retrofit) sin configurar nada.
- **Clientes desde tus contactos:** botón *Elegir de mis contactos* al crear o editar un cliente (solo se lee el contacto elegido).
- **DNI, dirección y foto de perfil** opcionales para cada cliente (galería o cámara).
- **QR de Yape:** se agrega en *Datos de la bodega y Yape*, sale en las boletas y se puede mostrar en grande (*Mostrar mi QR de Yape*).
- **Mensajes de WhatsApp detallados** con *negritas*: lista de productos de cada fiado, total, días de atraso y **número de Yape** con su titular.
- **Boleta en imagen (PNG)**: el recordatorio y los comprobantes se pueden enviar como un ticket bonito, o como texto.
- **Comprobante al fiar o pagar**: apenas guardas una deuda o un pago, la app ofrece enviárselo al cliente por WhatsApp.
- **Recordatorio una vez al día** por cliente.
- **Productos que lleva el cliente**: se agregan uno por uno (con el precio del catálogo sumado al monto).
- **Datos de la bodega y Yape** editables desde el menú ⋮ de *Clientes*.
- Ícono y logo oficiales de **MiFiadoFácil**.
- **Respaldo visible** en la pestaña *Resumen*: en la nube (Firebase) o en un archivo `.json` que funciona sin internet.
- Botón **Cerrar sesión** (ícono arriba a la derecha en *Clientes* y botón rojo en *Resumen*).
- **Mora para clientes en rojo (RN-13):** si un cliente con más de 30 días de atraso quiere seguir fiando, la app pide confirmar una mora (5 % sugerido, editable) sobre su deuda actual y la registra en el historial.
- **Calendario** para elegir la fecha de la deuda o del pago, con atajos *Hoy* y *Ayer*.
- **Íconos de varón y mujer** en la lista, el detalle y el resumen de clientes.

## 1. Abrir y ejecutar (funciona de inmediato en modo local)
1. Descomprime el ZIP y en Android Studio elige **File > Open** → carpeta `MiFiadoFacil`.
2. Espera a que termine **Gradle Sync** (la primera vez descarga dependencias, necesita internet).
3. Conecta tu celular (Depuración USB activada) o abre un emulador y pulsa **Run ▶**.
4. En el login toca **Crear cuenta** (correo + contraseña de 6 caracteres o más). Sin Firebase, la cuenta queda guardada solo en el celular.

## 2. Activar Firebase (Authentication + Cloud Firestore)
1. Entra a https://console.firebase.google.com → crea un proyecto.
2. Agrega una app **Android** con el paquete `com.fiadofacil.respaldo`.
3. Descarga **google-services.json** y cópialo dentro de la carpeta `app/`.
4. En la consola: **Authentication > Método de acceso > Correo electrónico/contraseña > Habilitar**.
5. **Firestore Database > Crear base de datos** y en la pestaña **Reglas** pega el contenido de `firebase/firestore.rules`.
6. Vuelve a sincronizar Gradle y ejecuta. El login ya usa Firebase y en el menú ⋮ de Clientes funcionan **Respaldar en la nube** y **Restaurar respaldo**.

## 4. API REST (Retrofit + JSON)
- La app consume la API pública de **Open Food Facts**: `GET https://world.openfoodfacts.org/api/v2/search?countries_tags_en=peru&fields=code,product_name,brands&page_size=100`
- Menú ⋮ → **Actualizar catálogo (API REST)**. En **Logcat** filtra por `FiadoAPI` para ver el JSON recibido.
- Los productos de la API se agregan como sugerencias (sin precio); los productos locales con precio se conservan.
- Sin internet o si la API falla, la app muestra el error y sigue usando el catálogo guardado.

## Dónde está cada evidencia del informe
| Evidencia | Clases |
|---|---|
| Persistencia local (Room) | `data/local/AppDatabase`, `ClienteDao`, `MovimientoDao` |
| CRUD con manejo de errores | `ClienteRepository`, `MovimientoRepository` |
| Conectividad | `util/Red` |
| Retrofit + JSON | `data/remote/*`, `ProductoRepository` |
| Firebase Auth / Firestore | `AuthRepository`, `RespaldoRepository` |
| Reglas de negocio (semáforo, límite, RN-05, RN-09, RN-10, RN-11) | `util/CalculadoraSaldo`, `util/Semaforo`, repositorios |
| Mora para clientes en rojo (RN-13) | `MovimientoRepository.registrar`, `RegistrarActivity.mostrarDialogoMora` |
| Respaldo en archivo JSON | `RespaldoRepository.exportarArchivo / importarArchivo` |
