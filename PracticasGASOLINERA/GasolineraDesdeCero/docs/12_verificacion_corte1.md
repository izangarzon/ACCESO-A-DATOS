# Verificación del apartado 2 (hasta incidencias, controles y trigger)

Guía para comprobar las historias implementadas del apartado 2 sin escribir SQL a
mano: CORTE-1 (HU-01, HU-02, HU-06, HU-07, HU-09, HU-10), HU-11 a HU-15,
HU-16 a HU-23, HU-24 a HU-29, HU-30 a HU-35, HU-36 a HU-40, HU-41 a HU-45,
HU-46 a HU-53, HU-54 a HU-60, HU-61 a HU-65, HU-66 a HU-70 y los controles HU-71 y HU-72.
Este documento acompaña a `docs/10_historias_usuario.md`.

## 1. Qué se ha implementado

- Menú nuevo con opciones MySQL (`src/Menu.java`).
- Submenú con clientes/pagos CSV/JSON de la Fase 1 (no se ha borrado).
- Alta conjunta de estación + ficha + primer surtidor con transacción
  (`src/gasolinera/servicios/ServicioEstaciones.java`).
- Consulta de estaciones con ficha y surtidores.
- Alta, edición y baja controlada de surtidores, y cambio de estado (HU-11 a HU-15).
- Alta de clientes y tarjetas libres, asignación y consultas (HU-24 a HU-28).
- Productos, cambio de precio, retirada y consulta de historial (HU-30 a HU-35).
- Proveedores y acuerdos: alta conjunta con transacción, listado, edición y
  baja protegida del último acuerdo (HU-36 a HU-40).
- Campañas y inscripciones: alta, inscribir clientes, listados y consultas de
  campañas/clientes sin inscripciones (HU-41 a HU-45).
- Personal: alta de empleados, periodos de función con condiciones, cierre sin
  borrar historial, cambio de estación actual, supervisión sin ciclos y consultas
  (HU-16 a HU-23).
- Ventas de tienda: registro con líneas y precio copiado, venta anónima sin
  cliente, cobros parciales, estado de pago y ticket completo (HU-29 y HU-46 a HU-53).
- Devoluciones: sobre líneas pagadas, varias parciales, reintegro con el precio
  cobrado, aptitud para vender, bloqueo `FOR UPDATE` y consultas (HU-54 a HU-60).
- Incidencias: apertura sin responsable, asignación del mismo empleado de la
  estación, reasignación, resolución y consultas por estado/estación/empleado
  (HU-61 a HU-65).
- Mensajes de error claros y comprobación de ids inexistentes antes de insertar
  (HU-71 y HU-72).
- Trigger de historial de precios: el cambio real de precio genera historial,
  un cambio sin variación no, y un ROLLBACK deshace precio e historial
  (HU-66 a HU-69, `sql/02_triggers.sql`).
- Trazabilidad de tickets: las líneas guardan el precio cobrado y no se
  recalculan al cambiar el catálogo (HU-70).
- Utilidad para ejecutar los scripts SQL (`src/gasolinera/persistencia/PrepararBD.java`).

## 2. Variables de entorno

Las clases Java leen estas variables antes de conectar:

| Variable | Ejemplo | Para qué sirve |
| --- | --- | --- |
| `GASOLINERA_MYSQL_URL` | `jdbc:mysql://localhost:3306/gasolinera_mysql?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | Dirección del servidor y base de datos. |
| `GASOLINERA_MYSQL_USER` | `gasolinera` | Usuario de MySQL. |
| `GASOLINERA_MYSQL_PASSWORD` | contraseña del aula | Contraseña del usuario. |

En PowerShell, desde la carpeta del proyecto:

```powershell
$env:GASOLINERA_MYSQL_URL = "jdbc:mysql://localhost:3306/gasolinera_mysql?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:GASOLINERA_MYSQL_USER = "gasolinera"
$env:GASOLINERA_MYSQL_PASSWORD = "1234"
```

En IntelliJ: `Run > Edit Configurations > Environment variables`.

Si no defines las variables, la conexión fallará con un mensaje claro indicando cuál falta (no hay credenciales por defecto en el código). La opción `4` del menú muestra la URL y el usuario configurados, pero **nunca muestra la contraseña**.

## 3. Cómo ejecutar

Con Maven (si está instalado):

```powershell
mvn compile exec:java -Dexec.mainClass=Main
```

Sin Maven, usando `javac` y situándote en la carpeta del proyecto (los nombres
de los drivers pueden cambiar de versión):

```powershell
javac -encoding UTF-8 -cp "RUTA\mysql-connector-j.jar;RUTA\sqlite-jdbc.jar" -d target\classes (Get-ChildItem src -Filter *.java -Recurse).FullName
java -cp "target\classes;RUTA\mysql-connector-j.jar;RUTA\sqlite-jdbc.jar" Main
```

## 4. Pruebas del menú

| Orden | Opción | Qué hacer | Resultado esperado |
| --- | --- | --- | --- |
| 1 | `4` | Ver configuración | Muestra URL y usuario; indica si la contraseña es de ejemplo o está en variable. |
| 2 | `3` | Preparar BD | Pregunta confirmación; ejecuta los tres scripts; termina con “Base de datos preparada correctamente.” |
| 3 | `1` | Alta de estación | Introducir datos válidos; debe decir “Estación creada correctamente.” y mostrar ficha y surtidor. |
| 4 | `2` | Listar estaciones | Debe aparecer la estación creada con su ficha y su surtidor. |
| 5 | `5` | Añadir surtidor a la estación creada | Debe crear el surtidor con número 2. |
| 6 | `6` | Editar estación y ficha | Cambiar teléfono y texto del pie; debe actualizarse todo junto. |
| 7 | `8` | Cambiar estado del surtidor 1 | Debe mostrar el nuevo estado al listar estaciones. |
| 8 | `7` | Baja del surtidor 2 y después del 1 | La primera baja funciona; la del último debe rechazarse. |
| 9 | `1` | Repetir código de estación | Debe aparecer error y **no** debe quedar una estación a medias. |
| 10 | `9` | Alta de cliente MySQL | Crear cliente con solo email (teléfono vacío). Debe aceptarlo. |
| 11 | `9` | Alta de cliente sin contacto | Debe rechazarse con mensaje claro. |
| 12 | `11` | Alta de tarjeta libre | Crear dos tarjetas sin titular. |
| 13 | `12` | Asignar tarjeta al cliente | Debe asignarse; intentar asignar la misma tarjeta a otro cliente debe fallar. |
| 14 | `10` | Listar clientes y tarjetas | Deben aparecer clientes con tarjeta, sin tarjeta y tarjetas libres. |
| 15 | `13` | Productos | Alta de un envasado y un granel; listar; cambiar precio; ver historial; retirar. |
| 16 | `14` | Proveedores y acuerdos | Alta proveedor+acuerdo, añadir otro acuerdo, listar, intentar borrar último. |
| 17 | `15` | Campañas | Alta campaña; inscribir cliente; listar; inscribir de nuevo el mismo cliente (debe fallar); intentar fecha fuera de periodo (debe fallar); consultar campañas/clientes sin inscripciones. |
| 18 | `16` | Personal | Alta empleado; asignar función con periodo; intentar solapar la misma función (debe fallar); asignar otra función distinta (debe permitirse); finalizar periodo; cambiar estación; asignar supervisor e intentar un ciclo (debe fallar); consultar supervisión y empleados sin función activa. |
| 19 | `17` | Ventas y cobros | Registrar una venta con cliente y otra anónima; cobrar una parte (debe quedar pendiente), cobrar el resto (debe pasar a PAGADA); intentar cobrar de más (debe fallar); consultar ticket con líneas y cobros. |
| 20 | `18` | Devoluciones | Devolver parte de una línea pagada; repetir otra devolución válida; intentar superar lo comprado (debe fallar); cambiar el precio del producto y comprobar que el reintegro sigue usando el precio cobrado; consultar devoluciones por ticket y por línea; probar HU-57 desde dos terminales. |
| 21 | `19` | Incidencias | Abrir una incidencia (sin responsable); asignar empleado de otra estación (debe fallar); asignar uno de la misma; dejarla sin responsable; volver a asignar; resolver; consultar por estado, estación, empleado y sin responsable; intentar modificar una resuelta (debe fallar). |
| 22 | `13` + SQL | Historial precios (HU-66..69) | Cambiar precio de un producto: debe aparecer una fila nueva en historial. Repetir el mismo precio: no debe crear fila. Desde MySQL Workbench ejecutar `UPDATE producto SET precio_venta = ... WHERE ...` y consultar `historial_precio`: debe aparecer la fila (HU-68). En una transacción SQL hacer UPDATE y luego `ROLLBACK`: no deben quedar ni precio nuevo ni fila nueva (HU-69). |
| 23 | `17` + `13` | Trazabilidad (HU-70) | Consultar un ticket antiguo, cambiar el precio del producto en la opción 13 y volver a consultar el ticket: la línea debe mostrar el precio cobrado original. |
| 24 | `20` | Clientes y pagos | Deben funcionar las opciones antiguas de CSV/JSON. |
| 25 | `0` | Salir | “Hasta pronto.” y termina. |

Datos de ejemplo para la prueba 3:

```text
Código de estación: E-TEST-01
Nombre comercial: Estación Prueba
Dirección: Calle Falsa 1
Teléfono: 600000001
Fecha de apertura: 2024-05-10
Código de configuración: CFG-TEST-01
Serie de tickets: A
Siguiente número de ticket: 1
Texto al pie del ticket: Gracias
Código de equipo del surtidor: SUR-TEST-001
Número visible del surtidor: 1
Tipo de combustible: 1 (GASOLINA_95)
Estado del surtidor: 1 (OPERATIVO)
```

Datos de ejemplo para las pruebas 10 a 13:

```text
Cliente:
  Código: C-TEST-01
  Nombre: Cliente Prueba
  Teléfono: (vacío)
  Email: cliente@ejemplo.es
  Matrícula: 1234ABC

Tarjetas libres:
  Número: T-TEST-001, fecha emisión 2024-05-10
  Número: T-TEST-002, fecha emisión 2024-05-10

Asignación:
  Id cliente: el que muestre el listado
  Número de tarjeta libre: T-TEST-001
  Fecha de asignación: 2024-05-12
```

Datos de ejemplo para la prueba 17 (campañas):

```text
Campaña 1:
  Código: CAMP-TEST-01
  Nombre: Verano 2024
  Descripción: Promoción de verano
  Fecha de inicio: 2024-06-01
  Fecha de fin: 2024-08-31

Campaña 2:
  Código: CAMP-TEST-02
  Nombre: Invierno 2024
  Descripción: Promoción de invierno
  Fecha de inicio: 2024-12-01
  Fecha de fin: 2025-02-28

Inscripción:
  Id campaña: la del verano
  Id cliente: el de C-TEST-01
  Fecha de inscripción: 2024-06-15 (dentro del periodo)
  Repetir la misma pareja campaña-cliente: debe rechazarse
  Probar fecha 2024-05-31: debe rechazarse (antes del inicio)
  Inscribir el mismo cliente en CAMP-TEST-02 con fecha 2024-12-15: debe permitirse
```

Datos de ejemplo para la prueba 18 (personal):

```text
Empleado nuevo:
  Código: EMP-TEST-01
  DNI: 77777777G
  Nombre: Empleado Prueba
  Teléfono: 600777777
  Email: (vacío)
  Fecha de incorporación: 2025-01-10
  Estación: la que muestre el listado (por ejemplo EST-001)

Funciones del catálogo (ya cargadas por sql/03_datos.sql):
  FUN-CAJ (Cajero), FUN-EXP (Expendedor),
  FUN-RTI (Responsable de tienda), FUN-JEF (Jefe de estación)

Periodo de cajero:
  Empleado: el id de EMP-TEST-01
  Función: FUN-CAJ
  Desde: 2025-02-01 08:00
  Hasta: (vacío = sigue vigente)
  Límite de devoluciones: 100.00
  Repetir otro periodo de cajero desde 2025-03-01: debe rechazarse por solape

Periodo de expendedor al mismo tiempo:
  Función: FUN-EXP
  Desde: 2025-02-01 08:00
  Hasta: (vacío)
  Acreditación: AC-TEST-01
  Caducidad: 2027-12-31
  Debe permitirse porque es una función distinta

Ciclo de supervisión:
  Asignar como supervisor de EMP-TEST-01 a EMP-001 (Ana).
  Después intentar asignar a EMP-TEST-01 como supervisor de EMP-001: debe fallar.
```

Datos de ejemplo para la prueba 19 (ventas y cobros):

```text
Venta identificada:
  Ticket: T-TEST-VENTA-01
  Estación: la de E-TEST-01
  Empleado: el de EMP-TEST-01
  Cliente: el de C-TEST-01
  Fecha y hora: 2025-03-01 10:00
  Productos: el id de un envasado, cantidad 2

Venta anónima (HU-29):
  Ticket: T-TEST-VENTA-02
  Cliente: (vacío)
  Productos: el id de un granel, cantidad 1.500

Cobros de T-TEST-VENTA-01:
  Primero 5.00 en efectivo: debe quedar pendiente
  Después el resto en tarjeta: debe pasar a PAGADA
  Un cobro adicional: debe rechazarse
```

Datos de ejemplo para la prueba 20 (devoluciones):

```text
Línea: la del ticket T-TEST-VENTA-01 (id que muestra el listado)
  Cantidad a devolver: 1
  Motivo: Producto defectuoso
  Fecha y hora: 2025-03-02 11:00
  Apta para venta: n
  Segunda devolución de 1 unidad: debe permitirse
  Tercera devolución de 1 unidad: debe rechazarse (solo se compraron 2)

Comprobación HU-56:
  Cambiar el precio de ese producto con la opción 13
  Consultar la devolución antigua: el reintegro no debe cambiar
```

Datos de ejemplo para la prueba 21 (incidencias):

```text
Incidencia 1:
  Referencia: INC-TEST-01
  Estación: la de E-TEST-01
  Descripción: Surtidor con display parpadeante
  Fecha y hora de apertura: 2025-04-01 09:30
  Debe quedar ABIERTA y sin responsable

Asignación:
  Empleado de otra estación (por ejemplo EMP-004): debe rechazarse
  Empleado de E-TEST-01 (por ejemplo EMP-001): debe aceptarse y pasar a EN_CURSO
  Repetir la referencia INC-TEST-01 al abrir otra: debe rechazarse

Consultas:
  Estado EN_CURSO: debe aparecer INC-TEST-01
  Sin responsable: debe aparecer INC-TEST-01 solo mientras esté liberada
  Resolver: debe conservarse EMP-001 como responsable
  Intentar asignar o liberar después de resuelta: debe fallar
```

## 5. Cómo comprobar CSV/JSON y Pagos (funcionalidad anterior)

La opción `20` abre el submenú antiguo de clientes/pagos. No usa MySQL y no borra
los datos antiguos.

- **JSON (clientes):** `data/clientes.json` (o la ruta que use `Gasolinera` en tu
  ejecución). Prueba: opción `20` -> alta/listar/buscar clientes. Deben verse los
  clientes ya guardados de la Fase 1.
- **CSV (pagos):** `data/pagos.csv`. Prueba: opción `20` -> procesar pago y
  consultar pagos. Los pagos nuevos se añaden al CSV y los anteriores siguen ahí.
- **Ambas alternativas:** se pueden consultar pagos filtrando por matrícula/fecha
  (CSV) y listar clientes (JSON) en la misma ejecución. No hace falta preparar
  MySQL para esta opción.

Si falta un fichero, la app lo crea o muestra el error correspondiente según el
caso; la funcionalidad MySQL es independiente.

## 6. Controles: qué aplica MySQL y qué aplica Java

| Regla / caso | MySQL | Java |
| --- | --- | --- |
| Claves técnicas y FKs | PK/FK en todas las tablas; evitan referencias inexistentes (HU-72). | Los servicios comprueban antes el id y muestran mensaje claro (HU-71). |
| Unicidad de códigos/referencias | UNIQUE (estación, empleado, DNI, función, cliente, tarjeta, producto, proveedor, campaña, ticket, incidencia, etc.). | Se comprueba antes en algunos casos para dar mensaje amigable; si llega a SQL, se muestra SQLState/código. |
| Estación + ficha + primer surtidor | FK y NOT NULL. | Transacción en `ServicioEstaciones.altaEstacionCompleta()`; `rollback` si falla algo (HU-07/09). |
| No borrar el último surtidor | — | `ServicioEstaciones.bajaSurtidor()` bloquea estación con `FOR UPDATE`, cuenta y rechaza (HU-13). |
| Al menos un contacto de cliente/empleado | CHECK en tablas `cliente` y `empleado`. | Validación previa en servicios (HU-25/HU-16). |
| Tarjeta única por cliente / no reasignar ocupada | UNIQUE en `cliente_id` y UPDATE condicionado. | `ServicioClientes.asignarTarjeta()` valida dominio y filas actualizadas (HU-27). |
| Precio vigente en producto; histórico aparte | `historial_precio` + trigger AFTER UPDATE. | Java solo hace UPDATE del precio; no inserta historial (HU-35/HU-66..69). |
| Historial solo si cambia el precio | Trigger `IF NEW.precio_venta <> OLD.precio_venta`. | — |
| No editar/borrar historial desde app | — | `CambioPrecio` sin setters; no hay DAO de borrado/update de historial (HU-52/HU-66..70). |
| Acuerdo vigente único por proveedor/producto y no borrar último | Índices/estructura y FK. | `ServicioProveedores` controla vigencia/baja del último acuerdo (HU-36..40). |
| Inscripción campaña no duplicada / dentro de periodo | UNIQUE(cliente,campaña) y FK. | `ServicioCampanias` valida periodo y duplicado (HU-42..45). |
| Periodos de función no solapados (misma función) | FK/CHECK fechas. | `AsignacionFuncionDAO.existeSolape()` + validación de fechas (HU-17..19). |
| Supervisor sin auto-ciclo | FK y CHECK `supervisor_id <> id`. | `ServicioPersonal.asignarSupervisor()` recorre la cadena y rechaza ciclos indirectos (HU-21). |
| Venta/líneas/cobros coherentes | FK, CHECK importes>0, UNIQUE(venta,orden), `estado` CHECK. | Transacción al registrar venta; copia precio vigente a línea; suma cobros y solo marca PAGADA si es exacta (HU-46..53). |
| Venta anónima | `cliente_id` nullable. | Se pasa `null` si el usuario deja el cliente vacío (HU-29/HU-47). |
| Devolución no excede lo comprado | CHECK cantidad/importe. | Transacción + `SELECT ... FOR UPDATE` en línea, suma devoluciones anteriores, valida modalidad y precio cobrado (HU-54..60). |
| Incidencia responsable de la misma estación | FK nullable y CHECK estado/responsable. | `ServicioIncidencias` compara IDs de estación y controla estados (HU-61..65). |
| Errores comprensibles | Devuelve códigos/SQLState. | `Menu.mostrarError()` muestra mensaje y no cierra la app (HU-71). |

## 7. Qué ocurre si falla algo

| Situación | Mensaje / comportamiento | Cómo corregirlo |
| --- | --- | --- |
| Falta la tabla o la base | Error SQL con SQLState y código MySQL; el menú sigue abierto. | Ejecutar primero la opción `3`. |
| `Access denied` | Error de acceso; el menú sigue abierto. | Revisar `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`. |
| El driver no está en el classpath | `ClassNotFoundException` / `No suitable driver`. | Añadir el jar de MySQL al classpath o usar Maven. |
| Fecha mal escrita | “Formato de fecha incorrecto. Usa AAAA-MM-DD”. | Escribir, por ejemplo, `2024-05-10`. |
| Número mal escrito | “Debes introducir un número válido.” | Escribir solo dígitos. |
| Código de estación repetido | Error SQL; se hace `rollback` y no queda alta parcial. | Cambiar el código y repetir. |
| Cliente sin teléfono ni email | “Debe informarse al menos un medio de contacto.” | Rellenar teléfono o email. |
| Tarjeta con número repetido | “Ya existe una tarjeta con ese número.” | Cambiar el número. |
| Tarjeta ya asignada | “No hay ninguna tarjeta libre con ese número (o ya está asignada).” | Elegir otra tarjeta libre. |
| Último acuerdo de proveedor/producto | “No se puede eliminar el último acuerdo del proveedor.” (o del producto). | Añadir otro acuerdo antes de borrar. |
| Código de campaña repetido | Error SQL por UNIQUE; se muestra SQLState y código MySQL. | Cambiar el código de campaña. |
| Fecha de campaña fin anterior a inicio | “La fecha de fin no puede ser anterior a la de inicio.” | Escribir fechas coherentes. |
| Inscripción repetida | “Ese cliente ya está inscrito en esta campaña.” | Elegir otra campaña para el mismo cliente. |
| Inscripción fuera de periodo | “La fecha de inscripción debe estar dentro del periodo de la campaña.” | Elegir una fecha entre inicio y fin. |
| Código o DNI de empleado repetido | “Ya existe un empleado con ese código.” / “…con ese DNI.” | Cambiar el dato y repetir. |
| Empleado sin teléfono ni email | “Debe informarse al menos un medio de contacto.” | Rellenar teléfono o email. |
| Solape de la misma función | “Ya hay un periodo de esa misma función solapado con estas fechas.” | Elegir otras fechas u otra función distinta. |
| Fecha con hora mal escrita (personal, ventas y devoluciones) | Error de formato de fecha. | Escribir `AAAA-MM-DD HH:MM`, por ejemplo `2025-02-01 08:00`. |
| Auto-supervisión o ciclo | “Un empleado no puede supervisarse a sí mismo.” / “La supervisión crearía un ciclo.” | Elegir otro supervisor. |
| Referencia de ticket repetida | “Ya existe un ticket con esa referencia.” | Cambiar la referencia y repetir. |
| Venta sin líneas o con menos cantidades que productos | “La venta debe tener al menos una línea y cantidades para cada producto.” | Añadir productos con su cantidad. |
| Id de estación, empleado, cliente o producto inexistente | “No existe … con ese id.” | Elegir un id del listado. |
| Cobro que supera el total | “La suma de cobros supera el importe de la venta.” | Introducir un importe menor o igual que el pendiente. |
| Cobro sobre venta ya pagada | “La venta ya está pagada; no se pueden añadir cobros.” | No hay más cobros permitidos en ese ticket. |
| Devolver una venta no pagada | “Solo se pueden devolver líneas de una venta pagada.” | Registrar antes los cobros que falten. |
| Devolver más de lo pendiente | “Solo quedan X unidades pendientes de devolver en esa línea.” | Reducir la cantidad o elegir otra línea. |
| Cantidad no válida para la modalidad | Error de `Producto.validarCantidad(...)`: envasado solo enteros, granel admite decimales. | Escribir una cantidad coherente con el producto. |
| Motivo de devolución vacío | “El motivo de la devolución es obligatorio.” | Escribir el motivo. |
| Referencia de incidencia repetida | “Ya existe una incidencia con esa referencia.” | Cambiar la referencia. |
| Responsable de otra estación | “El responsable debe trabajar en la estación de la incidencia.” | Elegir un empleado de la estación correcta. |
| Incidencia resuelta que se intenta modificar | “La incidencia ya está resuelta.” | No se puede cambiar; ábrela como nueva si hace falta. |
| Resolver sin responsable | “La incidencia no tiene responsable.” | Asignar un responsable antes de resolver. |
| Estado de consulta mal escrito | “Estado no válido. Escribe ABIERTA, EN_CURSO o RESUELTA.” | Escribir uno de esos tres valores. |
| Scripts no encontrados | “No se encuentra el fichero: …\sql\...” | Ejecutar desde `PracticasGASOLINERA/GasolineraDesdeCero`. |

## 8. Estado real de la verificación

- Compilación con `javac` tras cada bloque (CORTE-1, HU-11..15, HU-16..23,
  HU-24..28, HU-30..35, HU-36..40, HU-41..45, HU-46..53, HU-54..60 y HU-61..65): **correcta**.
- Menú con opciones `1` a `20`, opción `4`, submenús `15`, `16`, `17`, `18` y `19`
  (entrar y volver) y opción `0`: **probados sin MySQL**.
- Opciones `1`, `2`, `3`, `5` a `19`: **código listo, pendiente de probar con MySQL encendido**.
- HU-66 a HU-70: trigger `sql/02_triggers.sql` revisado y documentación/pruebas añadidas; **pendiente de ejecutar con MySQL** (HU-68 y HU-69 requieren prueba manual en SQL).
- Opción `20` (CSV/JSON): funcionalidad antigua conservada; se comprueba con MySQL o sin él.

Cuando se ejecuten con MySQL, marca los resultados aquí y actualiza los estados
en `docs/10_historias_usuario.md`.

Nota sobre la baja simultánea: `ServicioEstaciones.bajaSurtidor` usa
`SELECT ... FOR UPDATE` sobre la estación. Así, si dos terminales intentan bajar
los dos últimos surtidores a la vez, el segundo espera y vuelve a contar: encontrará
que solo queda uno y rechazará la baja. Es el control pedido para HU-13.

Nota sobre inscripciones simultáneas (HU-42 y HU-44):
`ServicioCampanias.inscribirCliente` comprueba el duplicado en Java y la tabla
`inscripcion_campania` tiene `UNIQUE (campania_id, cliente_id)`. Si dos terminales
inscriben al mismo cliente en la misma campaña a la vez, la segunda inserción
falla con error SQL y no queda la pareja repetida. Sí se permite que un cliente
esté en campañas distintas.

Nota sobre periodos y supervisión (HU-17, HU-19 y HU-21): antes de insertar un
periodo, `AsignacionFuncionDAO.existeSolape` comprueba en MySQL que no hay otro
periodo de LA MISMA función en esas fechas; las funciones distintas sí pueden
coincidir. `ServicioPersonal.asignarSupervisor` recorre la cadena de supervisores
y rechaza la auto-supervisión y los ciclos indirectos.

Nota sobre devoluciones simultáneas (HU-57): `ServicioDevoluciones.registrarDevolucion`
ejecuta PRIMERO `LineaVentaDAO.bloquearPorId(...)` (`SELECT ... FOR UPDATE`).
Mientras esa transacción está abierta, otra terminal que intente devolver la misma
línea se queda esperando. Cuando la primera hace `commit`, la segunda vuelve a
contar las unidades y el dinero ya devueltos y rechaza la operación si se pasa del
tope. Para probarlo: abre dos terminales con el mismo menú, elige la misma línea
en ambas y confirma las dos devoluciones casi a la vez; solo debe aceptarse una.
Si hay un error, `rollback` deja la línea como estaba.

Nota sobre el precio de los tickets antiguos (HU-48 y HU-70): `linea_venta`
guarda `precio_unitario` e `importe` en el momento de vender. Ni el menú de ventas
ni el de devoluciones recalculan esos valores con el catálogo actual.

Nota sobre el responsable de incidencias (HU-62): `ServicioIncidencias` compara
los IDs de estación del empleado y de la incidencia. La clase de dominio
`Incidencia.asignarResponsable` compara objetos con `!=`, pero al leer desde JDBC
cada consulta crea un objeto `Estacion` distinto; por eso en el servicio se
comprueba por ID para no rechazar a un empleado que sí trabaja allí. MySQL además
impide con un CHECK que una incidencia ABIERTA tenga responsable.

Nota sobre HU-71 y HU-72: `Menu.mostrarError(...)` muestra el mensaje de la
validación y, si es un error SQL, el SQLState y el código MySQL; la aplicación no
se cierra. Antes de insertar, los servicios comprueban que existan los ids
relacionados (estación, empleado, cliente, producto, función, campaña) y las
claves foráneas impiden filas huérfanas si se intenta saltar esa comprobación.

Nota sobre trigger e historial (HU-66 a HU-70): `sql/02_triggers.sql` crea
`trg_producto_precio_historial`. Solo guarda historial si el precio nuevo es
distinto al anterior (`NEW.precio_venta <> OLD.precio_venta`), por eso no se
genera fila al cambiar solo la descripción ni al guardar el mismo precio. El
trigger está en MySQL, así que HU-68 se comprueba con un `UPDATE` hecho fuera de
Java. HU-69 se comprueba con `START TRANSACTION; UPDATE ...; ROLLBACK;` y luego
consultando `producto` e `historial_precio`. HU-70 ya se puede ver en el menú:
el ticket conserva el precio cobrado aunque el catálogo cambie.
