# Historias de usuario — Fase 2 (Apartado 2)

Documento de análisis del **apartado 2: «Del análisis a la implementación»**.
Se redacta **antes de implementar** las operaciones JDBC, siguiendo el enunciado
de la Fase 2 y usando la guía `grill-with-docs` (análisis + vocabulario de dominio).

Fuentes usadas para detectar escenarios y reglas:
- `EnunciadoPractica.md` (Fase 1).
- `docs/02_modelo_relacional_y_diccionario.md`.
- `docs/07_reglas_de_negocio.md`.
- `docs/08_operaciones_jdbc_futuras.md`.
- `docs/00_entrega.md` y `ANALISIS_01_ENCARGO.md` (temporal, apartado 1).

## 1. Cómo leer este catálogo

- **Catálogo orientativo:** 72 historias (referencia del enunciado: ~70).
- **Cobertura:** los 9 bloques del enunciado de Fase 1 y los 13 escenarios de comprobación.
- **Primer corte aprobado:** historias marcadas como `CORTE-1` (alta de estación completa y base del menú/conexión). El resto queda planificado para ampliar.
- **Estado inicial:** todas están `Pendiente` porque aún no se ha implementado el código JDBC de estas operaciones.

### Plantilla usada

| Campo | Significado |
| --- | --- |
| ID | Identificador único de la historia |
| Bloque Fase 1 | Apartado del enunciado de Fase 1 que cubre |
| Usuario / objetivo | Qué quiere conseguir el usuario |
| Condiciones de aceptación | Qué debe cumplirse para darla por válida |
| Comprobación desde menú | Cómo se prueba sin ejecutar SQL a mano |
| Casos que debe rechazar | Situaciones que la aplicación no debe aceptar |
| Control | Qué valida MySQL y qué valida Java |
| Estado | Pendiente / En curso / Hecha |

## 2. Registro en Git (recomendación, no ejecutada)

El enunciado pide registrar las historias en Git antes de implementar. Yo no hago
Git. Recomendación para cuando tú lo decidas:

```text
git add PracticasGASOLINERA/GasolineraDesdeCero/docs/10_historias_usuario.md
git add PracticasGASOLINERA/GasolineraDesdeCero/docs/11_mejoras_fase1.md
git add PracticasGASOLINERA/GasolineraDesdeCero/docs/12_verificacion_corte1.md
git add PracticasGASOLINERA/GasolineraDesdeCero/src
git commit -m "feat: añade menú Fase 2 y alta de estaciones con JDBC"
```

Revisa antes el contenido con `git status` y `git diff`.

## 3. Historias de usuario

## Bloque A — Aplicación, menú y conservación de lo anterior

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-01 `CORTE-1` | General / encargo | Como empleado quiero un menú de terminal para gestionar la gasolinera sin usar SQL. | El menú muestra opciones claras, lee la opción, ejecuta la acción y vuelve al menú hasta salir. | Ejecutar la app y recorrer opciones; no se escribe SQL. | Opción inexistente, texto no numérico, opción vacía. | Java: validación de entrada. | Hecha (probada sin BD) |
| HU-02 `CORTE-1` | General | Como empleado quiero volver al menú tras una operación o error para seguir trabajando. | Tras éxito o error controlado, la app no se cierra y muestra el menú. | Provocar un error de validación y después una consulta correcta. | Que un error cierre la aplicación. | Java: try/catch y flujo del menú. | Hecha (probada sin BD) |
| HU-03 | CSV/JSON/Pagos | Como empleado quiero seguir usando clientes y pagos en CSV/JSON como antes. | Las opciones de alta/listado/búsqueda de clientes y registro/consulta de pagos siguen funcionando. | Probar opciones de clientes y pagos con datos existentes. | Perder datos antiguos o cambiar el formato sin aviso. | Java: código existente de `Gasolinera`, `I_Almacenamiento*`. | Pendiente |
| HU-04 | CSV/JSON/Pagos | Como responsable quiero comprobar la alternativa CSV y la alternativa JSON con los mismos datos. | Existe una forma documentada de ejecutar/comprobar cada alternativa y ver los mismos datos. | Cargar datos de ejemplo y consultar en JSON y en CSV según la opción/documentación. | Mezclar CSV y JSON sin indicarlo o sobrescribir datos sin documentar. | Java: selección de almacenamiento; doc de comprobación. | Pendiente |
| HU-05 | Pagos | Como responsable quiero que la información de `Pagos` se conserve al añadir MySQL. | Los pagos antiguos siguen legibles y no se reinterpretan como cobros de tienda. | Consultar pagos antiguos tras usar funciones nuevas. | Cambiar significado de campos de `Pago`. | Java: no modificar modelo `Pago`; MySQL: tabla/uso separado para cobros. | Pendiente |
| HU-06 | General | Como responsable quiero configurar la conexión sin guardar credenciales en el código. | La app lee URL/usuario/contraseña de variables de entorno y muestra un error claro si faltan. | Ejecutar sin variables y ver mensaje; ejecutar con variables y conectar. | Credenciales escritas en Java o en el repo. | Java: lectura de entorno y mensajes. | Hecha (variables de entorno obligatorias; sin credenciales por defecto en código) |
| HU-07 `CORTE-1` | General | Como responsable quiero preparar una base de datos de pruebas separada. | Existe una utilidad/proceso que ejecuta el esquema necesario sobre una BD de pruebas y permite volver al estado inicial. | Ejecutar la utilidad de preparación y comprobar tablas/datos iniciales. | Usar la BD real sin avisar o dejar la BD a medias. | Java/JDBC: ejecución de scripts DDL; MySQL: esquema. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-08 | General | Como responsable quiero saber qué controles hace MySQL y cuáles Java. | La documentación indica por operación/regla dónde se valida. | Revisar la tabla de reglas y comprobar un rechazo de MySQL y otro de Java. | Documentar como automático algo que no lo es. | Documentación + pruebas. | Pendiente |

## Bloque B — Estaciones y puesta en servicio

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-09 `CORTE-1` | Estaciones | Como administrador quiero dar de alta una estación con su ficha de facturación y su primer surtidor. | Se crean estación, ficha y surtidor en una sola operación confirmada; si falla algo, no queda nada a medias. | Menú “Alta de estación”; introducir datos válidos; consultar estación creada. | Alta parcial, código repetido, ficha sin estación, estación sin surtidor. | MySQL: PK/FK/UNIQUE/CHECK. Java: transacción y validaciones. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-10 `CORTE-1` | Estaciones | Como administrador quiero consultar estaciones con su ficha y surtidores. | El listado muestra datos de estación, configuración y surtidores asociados. | Menú “Listar estaciones”. | Mostrar datos mezclados entre estaciones. | Java/JDBC: SELECT por tabla y mapeo a objetos; se carga ficha y surtidores aparte. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-11 | Estaciones | Como administrador quiero añadir un surtidor a una estación existente. | El surtidor queda asociado a una sola estación y con número visible único dentro de ella. | Menú “Añadir surtidor”; consultar estación. | Surtidor sin estación, número visible repetido en la misma estación, código de equipo repetido. | MySQL: UNIQUE(codigo_equipo), UNIQUE(estacion_id, numero_visible), FK. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-12 | Estaciones | Como administrador quiero modificar datos de una estación o su ficha. | Se actualizan los campos permitidos manteniendo reglas de unicidad y 1:1. | Menú “Editar estación/ficha”; consultar después. | Dejar estación sin ficha, duplicar código, poner siguiente número <= 0. | MySQL: UNIQUE/CHECK. Java: validación y transacción conjunta. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-13 | Estaciones | Como administrador quiero dar de baja un surtidor, pero no el último de la estación. | Se elimina un surtidor no último; el último se conserva. | Crear estación con 2 surtidores, borrar uno, intentar borrar el restante. | Borrar el último surtidor. | Java: conteo dentro de transacción con `SELECT ... FOR UPDATE`; MySQL: FK RESTRICT. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-14 | Estaciones | Como administrador quiero impedir fichas de facturación compartidas o independientes. | Cada estación tiene exactamente una ficha y cada ficha pertenece a una estación. | Intentar crear segunda ficha para una estación. | Dos fichas para una estación; ficha sin estación. | MySQL: UNIQUE(estacion_id), FK NOT NULL. Java: alta conjunta y edición solo si ya existe ficha. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-15 | Estaciones | Como administrador quiero ver el estado de servicio de los surtidores. | El estado (operativo/averiado/mantenimiento) se muestra y puede cambiarse. | Cambiar estado y consultar listado. | Estado fuera de catálogo. | MySQL: CHECK/ENUM lógico. Java: enum `EstadoServicio`. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque C — Personal y organización del trabajo

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-16 | Personal | Como responsable quiero dar de alta empleados en una estación. | El empleado se crea con datos obligatorios y estación actual. | Menú “Alta empleado”; listar empleados. | DNI/código duplicado, estación inexistente, falta contacto obligatorio según regla. | MySQL: UNIQUE/FK. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-17 | Personal | Como responsable quiero asignar una función a un empleado con su periodo. | Se registra asignación con fecha inicio y condiciones de la función. | Asignar función y consultar historial. | Función inexistente, fechas inválidas, solape de misma función. | MySQL: FK. Java: comprobación de solapamiento. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-18 | Personal | Como responsable quiero retirar o finalizar una función sin borrar el historial. | La asignación queda cerrada con fecha fin; el historial sigue visible. | Finalizar función y consultar asignaciones anteriores. | Borrar historial, fecha fin anterior a inicio. | MySQL: CHECK fechas. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-19 | Personal | Como responsable quiero que un empleado pueda tener varias funciones compatibles a la vez. | Se permiten funciones distintas simultáneas; no la misma solapada. | Asignar cajero y expendedor en periodos compatibles. | Dos periodos solapados de la misma función. | Java: control de solape. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-20 | Personal | Como responsable quiero cambiar la estación actual de un empleado sin alterar ventas antiguas. | La adscripción cambia; las ventas anteriores conservan su estación. | Cambiar estación y consultar ventas previas. | Reescribir estación histórica de ventas. | MySQL: venta guarda estación. Java: no actualizar ventas. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-21 | Personal | Como responsable quiero asignar supervisor y evitar ciclos. | Un empleado puede tener 0 o 1 supervisor; no puede supervisarse a sí mismo ni crear ciclos. | Asignar supervisor; intentar ciclo A->B->A. | Auto-supervisión, ciclo directo o indirecto. | Java: comprobación de cadena de supervisión. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-22 | Personal | Como responsable quiero consultar empleados sin supervisor y supervisores con varios a cargo. | La consulta distingue ambos casos. | Menú “Consultar supervisión”. | Resultado inconsistente. | Java/JDBC: SELECT. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-23 | Personal | Como responsable quiero dar de baja lógica/gestionar empleados sin funciones temporalmente. | El empleado puede existir sin función activa en ese momento. | Crear empleado sin asignación y consultarlo. | Obligar siempre a una función si el enunciado permite transición. | Java: modelo flexible. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque D — Clientes y tarjetas de fidelización

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-24 | Clientes | Como empleado quiero registrar clientes identificados. | Se crea cliente con código único y datos permitidos. | Menú alta/listado cliente. | Código duplicado, datos obligatorios vacíos. | MySQL: UNIQUE/NOT NULL. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-25 | Clientes | Como empleado quiero registrar un cliente sin todos los medios de contacto, según criterio. | Se acepta falta de un contacto opcional si el criterio lo permite. | Alta con email sin teléfono o viceversa (según criterio documentado). | Dejar ambos vacíos si la regla exige uno. | Java: validación; MySQL: `ck_cliente_contacto`. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-26 | Tarjetas | Como responsable quiero registrar tarjetas emitidas sin titular. | La tarjeta existe con número único y sin cliente asignado. | Alta tarjeta sin cliente; listar tarjetas libres. | Número de tarjeta duplicado. | MySQL: UNIQUE, FK nullable. Java: comprobación previa. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-27 | Tarjetas | Como responsable quiero asignar una tarjeta a un cliente. | Un cliente tiene como máximo una tarjeta y la tarjeta un solo titular. | Asignar tarjeta libre a cliente sin tarjeta. | Asignar dos tarjetas al mismo cliente, reasignar tarjeta ocupada. | MySQL: UNIQUE y `UPDATE ... WHERE cliente_id IS NULL`. Java: `Cliente.asignarTarjeta`. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-28 | Tarjetas | Como responsable quiero consultar clientes con y sin tarjeta y tarjetas sin asignar. | La consulta muestra los tres casos. | Menú de consulta tarjetas/clientes. | Mezclar tarjetas asignadas como libres. | Java/JDBC: SELECT de clientes y SELECT de tarjetas libres/asignadas. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-29 | Clientes | Como empleado quiero poder registrar una venta anónima sin crear cliente. | La venta se guarda con cliente nulo. | Registrar venta sin cliente. | Exigir cliente para cualquier compra. | MySQL: cliente_id nullable. Java: flujo opcional. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque E — Tienda y productos

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-30 | Productos | Como responsable quiero dar de alta productos envasados y a granel. | Cada producto tiene referencia única, modalidad estable, precio > 0 y estado. | Alta de dos productos, uno de cada modalidad. | Referencia duplicada, precio 0/negativo, modalidad inválida. | MySQL: UNIQUE/CHECK. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-31 | Productos | Como responsable quiero que la cantidad se valide según la modalidad. | Envasado: entero positivo. Granel: decimal compatible con precisión de pesada. | Vender 1,5 de envasado (rechazo) y 0,750 de granel (aceptación si precisión lo permite). | 1,5 unidades en envasado; granel con precisión inválida. | Java: `Producto.validarCantidad(...)` / regla de negocio. | Hecha (dominio + opción de comprobación en menú; pendiente de ejecutar con MySQL) |
| HU-32 | Productos | Como responsable quiero cambiar el precio vigente de un producto. | El catálogo actualiza el precio y el cambio real genera historial. | Cambiar precio desde menú y consultar historial. | Precio <= 0, guardar mismo precio como cambio. | MySQL: CHECK precio; trigger historial. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-33 | Productos | Como responsable quiero consultar el catálogo de productos. | Se listan referencia, descripción, precio vigente, modalidad y estado. | Menú “Listar productos”. | Mostrar precio histórico como vigente. | Java/JDBC: SELECT. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-34 | Productos | Como responsable quiero retirar un producto sin romper ventas antiguas. | El producto pasa a retirado/no disponible pero sigue identificable en tickets. | Retirar producto y consultar ticket antiguo. | Borrar producto con ventas asociadas o perder trazabilidad. | MySQL: FK RESTRICT. Java: cambio de estado (no DELETE). | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-35 | Precios | Como responsable quiero consultar el historial de cambios de precio. | Se ve producto, precio anterior, nuevo y fecha/hora. | Menú “Historial de precios”. | Entradas manuales desde Java o historial incompleto. | MySQL: trigger + tabla historial. Java/JDBC: consulta. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque F — Proveedores y acuerdos de suministro

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-36 | Proveedores | Como responsable quiero dar de alta un proveedor con su acuerdo de suministro. | No se confirma proveedor aislado sin producto ni producto sin proveedor en el alta inicial. | Alta conjunta proveedor+producto+acuerdo. | Alta parcial; proveedor sin acuerdo. | MySQL: FKs. Java: transacción de alta conjunta. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-37 | Proveedores | Como responsable quiero registrar varios productos por proveedor y varios proveedores por producto. | La relación N:M queda registrada sin duplicar el mismo acuerdo vigente. | Añadir acuerdo existente con otro proveedor. | Acuerdo duplicado proveedor-producto. | MySQL: UNIQUE(proveedor, producto). Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-38 | Proveedores | Como responsable quiero consultar acuerdos de suministro. | Se muestra proveedor, producto, referencia proveedor, precio compra y plazo. | Menú “Listar acuerdos”. | Mostrar acuerdos inexistentes. | Java/JDBC: SELECT JOIN. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-39 | Proveedores | Como responsable quiero impedir borrar el último acuerdo de un proveedor o producto. | Si es el último acuerdo, la operación se rechaza. | Intentar borrar único acuerdo. | Dejar proveedor o producto aislado. | Java: comprobación de conteo con bloqueo; MySQL: FK. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-40 | Proveedores | Como responsable quiero actualizar condiciones de un acuerdo. | Se actualizan precio de compra/plazo/referencia manteniendo unicidad. | Editar acuerdo y consultar. | Precio de compra <= 0, duplicado. | MySQL: CHECK/UNIQUE. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque G — Campañas promocionales

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-41 | Campañas | Como responsable quiero crear campañas promocionales. | La campaña tiene código único, nombre, descripción y fechas válidas. | Alta campaña y listado. | Fecha fin anterior a inicio, código duplicado. | MySQL: CHECK/UNIQUE. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-42 | Campañas | Como empleado quiero inscribir un cliente en una campaña. | Se guarda inscripción con fecha y no se duplica. | Inscribir cliente y consultar campaña. | Inscripción duplicada, cliente inexistente, campaña inexistente. | MySQL: UNIQUE(cliente,campaña), FK. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-43 | Campañas | Como responsable quiero consultar campañas sin inscritos y clientes sin campañas. | La consulta muestra ambos casos. | Menú de consultas campañas. | Ocultar campañas vacías. | Java/JDBC: LEFT JOIN. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-44 | Campañas | Como empleado quiero gestionar inscripciones múltiples en ambos sentidos. | Un cliente puede estar en varias campañas y una campaña tener varios clientes. | Inscribir mismo cliente en dos campañas y dos clientes en una. | Duplicar misma pareja cliente-campaña. | MySQL: UNIQUE. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-45 | Campañas | Como responsable quiero impedir inscribir fuera de periodo si se aplica esa regla. | La fecha de inscripción debe ser coherente con la campaña. | Inscribir antes de inicio o después de fin. | Inscripción fuera de periodo (si se decide aplicar). | Java: validación de fechas; regla documentada (se aplica). | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque H — Ventas y cobros

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-46 | Ventas | Como cajero quiero registrar una venta de tienda con al menos una línea. | Se guarda venta, líneas y total; cada línea tiene número de orden único en la venta. | Menú “Registrar venta”; consultar ticket. | Venta sin líneas, línea sin producto, orden repetido. | MySQL: FK/UNIQUE(venta,orden). Java: transacción y validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-47 | Ventas | Como cajero quiero registrar ventas anónimas o de cliente identificado. | La venta acepta cliente nulo o cliente existente. | Registrar una venta con cliente y otra sin cliente. | Cliente inexistente. | MySQL: FK nullable. Java: comprobación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-48 | Ventas | Como cajero quiero que el precio cobrado se guarde en la línea. | La línea guarda precio unitario aplicado e importe; cambios futuros del catálogo no la alteran. | Vender, cambiar precio del producto, consultar ticket antiguo. | Recalcular tickets antiguos. | MySQL: columnas en linea_venta. Java: copia precio vigente al vender. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-49 | Ventas | Como cajero quiero cobrar una venta con uno o varios pagos. | Se registran cobros con importe, fecha/hora y medio; la suma se controla. | Registrar venta y pagar en efectivo+tarjeta. | Suma de cobros mayor que total, cobro negativo. | Java: validación de suma. MySQL: FK/CHECK importe > 0. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-50 | Ventas | Como cajero quiero ver el estado de pago de una venta. | Venta sin cobro suficiente = pendiente; suma exacta = pagada. | Consultar venta antes y después de completar cobros. | Marcar pagada si falta dinero; añadir cobros tras pagada. | Java: lógica de estado. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-51 | Ventas | Como cajero quiero consultar tickets con sus líneas y cobros. | La consulta muestra cabecera, líneas, total y cobros. | Menú “Consultar ticket”. | Ticket incompleto o líneas de otra venta. | Java/JDBC: SELECT JOIN. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-52 | Ventas | Como responsable quiero impedir modificar líneas de ventas cerradas. | No se cambian cantidades/precios de una venta registrada; solo operaciones permitidas. | Intentar editar línea pagada. | Alterar histórico de venta. | Java: no exponer edición; MySQL: sin UPDATE funcional de líneas. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-53 | Ventas | Como cajero quiero calcular importes con redondeo monetario coherente. | Importe de línea y total usan redondeo HALF_UP a 2 decimales. | Venta con cantidad decimal y precio con decimales. | Importes con redondeos inconsistentes. | Java: `Validaciones.redondearImporte(...)` en dominio; `setScale(2, HALF_UP)` en servicios. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque I — Devoluciones

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-54 | Devoluciones | Como cajero quiero registrar una devolución parcial de una línea pagada. | Se guarda devolución con cantidad, motivo, fecha, empleado e importe reintegrado; la línea original no cambia. | Menú “Devolver producto”; consultar ticket y devoluciones. | Devolver venta no pagada, cantidad <= 0, motivo vacío. | MySQL: FK/CHECK. Java: transacción y validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-55 | Devoluciones | Como cajero quiero hacer varias devoluciones sucesivas de la misma línea. | La suma devuelta no supera cantidad comprada ni importe de la línea. | Devolver parte, luego otra parte válida. | Segunda devolución que excede lo pendiente. | Java: suma de devoluciones anteriores; MySQL: datos consistentes. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-56 | Devoluciones | Como cajero quiero que el reintegro use el precio cobrado, no el vigente. | El importe se calcula con el precio unitario de la línea original. | Cambiar precio actual y devolver ticket antiguo. | Reintegrar con precio nuevo. | Java: cálculo desde línea venta. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-57 | Devoluciones | Como sistema quiero rechazar devoluciones simultáneas que excedan lo pendiente. | Dos ejecuciones concurrentes no pueden devolver más unidades de las disponibles. | Ejecutar dos apps a la vez sobre la misma línea. | Ambas devoluciones aceptadas si exceden total. | MySQL: transacción/aislamiento. Java: `SELECT ... FOR UPDATE` o control equivalente. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-58 | Devoluciones | Como cajero quiero registrar si la mercancía devuelta es apta para venta. | Se guarda el indicador de aptitud sin afectar stock en esta fase. | Registrar devolución apta/no apta y consultarla. | Perder el dato de aptitud. | MySQL: columna booleana. Java: formulario. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-59 | Devoluciones | Como responsable quiero consultar devoluciones de un ticket/línea. | Se ven cantidades, importes, motivo, empleado y fecha. | Menú “Consultar devoluciones”. | No poder rastrear una devolución. | Java/JDBC: SELECT JOIN. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-60 | Devoluciones | Como cajero quiero que la cantidad devuelta respete la modalidad del producto. | Envasado: unidades enteras; granel: precisión de pesada. | Devolver 0,5 de un envasado. | Decimales no válidos en envasado/granel. | Java: `Producto.validarCantidad(...)`. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque J — Incidencias de trabajo

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-61 | Incidencias | Como responsable quiero registrar una incidencia en una estación. | Se crea con referencia única, descripción, fecha/hora apertura y estado. | Alta incidencia y listado. | Referencia duplicada, estación inexistente. | MySQL: UNIQUE/FK. Java: validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-62 | Incidencias | Como responsable quiero asignar un responsable de la misma estación. | El empleado asignado trabaja en la estación de la incidencia. | Asignar empleado de la estación; intentar con empleado de otra. | Responsable de otra estación. | Java: comparación de IDs de estación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-63 | Incidencias | Como responsable quiero dejar incidencias sin asignar o reasignarlas. | Puede haber incidencia sin responsable y puede cambiar después. | Crear sin responsable y luego asignar. | Obligar responsable en apertura si el enunciado no lo exige. | MySQL: FK nullable. Java: flujo. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-64 | Incidencias | Como responsable quiero cerrar o resolver una incidencia. | El estado cambia y se conserva el responsable actual. | Resolver incidencia y consultarla. | Perder responsable o estado. | Java/JDBC: UPDATE controlado. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-65 | Incidencias | Como responsable quiero consultar incidencias por estado/estación/empleado. | La consulta distingue sin asignar, asignadas y resueltas. | Menú de consultas incidencias. | Resultados mezclados. | Java/JDBC: SELECT. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## Bloque K — Precios, trigger y trazabilidad

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-66 | Historial precios | Como responsable quiero que un cambio real de precio genere historial automático. | Al cambiar precio, se guarda precio anterior, nuevo y fecha/hora. | Cambiar precio y consultar historial. | No registrar cambio real. | MySQL: trigger. Java: solo ejecuta UPDATE del producto. | Hecha (trigger SQL listo; pendiente de ejecutar con MySQL) |
| HU-67 | Historial precios | Como responsable quiero que no se genere historial si el precio no cambia o solo cambia la descripción. | Mismo precio o cambio no relacionado no crea fila. | Guardar mismo precio; cambiar descripción. | Fila falsa en historial. | MySQL: condición del trigger. | Hecha (trigger SQL listo; pendiente de ejecutar con MySQL) |
| HU-68 | Historial precios | Como responsable quiero comprobar el trigger también desde SQL externo. | Una modificación directa en BD genera historial igualmente. | Ejecutar UPDATE en MySQL y consultar historial. | Que solo funcione desde Java. | MySQL: trigger en BD. | Hecha (trigger SQL listo; pendiente de ejecutar con MySQL) |
| HU-69 | Historial precios | Como responsable quiero que un rollback deshaga precio e historial. | Si la transacción falla, no queda ni el precio nuevo ni la entrada histórica. | Provocar fallo tras cambiar precio dentro de transacción. | Historial huérfano tras rollback. | MySQL: transacción/trigger. Java: rollback. | Hecha (trigger SQL listo; pendiente de ejecutar con MySQL) |
| HU-70 | Trazabilidad | Como responsable quiero que tickets antiguos conserven su precio cobrado. | Consultar ticket antiguo tras cambios de catálogo muestra el precio original. | Comparar ticket antes/después de cambiar precio. | Ticket recalculado. | MySQL: precio en linea_venta. Java: no recalcular. | Hecha (cubierta por diseño/código listo; pendiente de ejecutar con MySQL) |

## Bloque L — Casos de error y controles transversales

| ID | Bloque Fase 1 | Usuario / objetivo | Condiciones de aceptación | Comprobación desde menú | Casos que debe rechazar | Control | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| HU-71 | Reglas | Como usuario quiero mensajes claros cuando una operación se rechaza. | El mensaje indica qué falló y no se pierde información previa. | Provocar duplicado, FK inexistente, cantidad inválida. | Mensaje técnico críptico o cierre de app. | Java: captura de excepciones SQL/validación. | Hecha (código listo; pendiente de ejecutar con MySQL) |
| HU-72 | Reglas | Como responsable quiero evitar referencias a registros inexistentes. | No se pueden crear ventas, cobros, asignaciones o acuerdos con IDs/códigos inexistentes. | Usar código inexistente en alta. | Filas huérfanas. | MySQL: FK. Java: comprobación previa amigable. | Hecha (código listo; pendiente de ejecutar con MySQL) |

## 4. Resumen de cobertura

- Total historias: **72**.
- Marcadas para primer corte (`CORTE-1`): **HU-01, HU-02, HU-06, HU-07, HU-09, HU-10**.
- Escenarios explícitos de Fase 1 cubiertos: los 13 listados en `ANALISIS_01_ENCARGO.md`.
- Conservación de CSV/JSON/Pagos: HU-03, HU-04, HU-05.
- Transacciones/altas conjuntas: HU-07, HU-09, HU-36, HU-46, HU-54, HU-57, HU-69.
- Devoluciones simultáneas: HU-57.

## 5. Próximo paso recomendado (sin ejecutar)

1. Revisar este catálogo y ajustar/redactar las historias que quieras.
2. Registrar en Git cuando lo decidas (ver sección 2).
3. Empezar implementación solo por las historias `CORTE-1`, manteniendo Main/CSV/JSON/Pagos intactos.
4. Cuando una historia pase a hecha, actualizar su estado y añadir clase/método real.

## 6. Registro de avance del CORTE-1

Clases creadas o modificadas para el primer corte:

| Archivo | Función principal |
| --- | --- |
| `src/Main.java` | Punto de entrada. Crea la `Gasolinera` antigua (JSON/CSV) y delega el menú a `Menu`. |
| `src/Menu.java` | Menú nuevo. Tiene opciones MySQL y un submenú para clientes/pagos de la Fase 1. Muestra errores y vuelve al menú. |
| `src/gasolinera/persistencia/EstacionDAO.java` | SQL de la tabla `estacion`: insertar, listar y buscar por id. |
| `src/gasolinera/persistencia/ConfiguracionFacturacionDAO.java` | SQL de la ficha 1:1 de facturación: insertar y buscar por estación. |
| `src/gasolinera/persistencia/SurtidorDAO.java` | SQL de `surtidor`: insertar primer surtidor y listar por estación. |
| `src/gasolinera/servicios/ServicioEstaciones.java` | Alta conjunta con transacción (commit/rollback) y consulta de estaciones completas. |
| `src/gasolinera/persistencia/PrepararBD.java` | Ejecuta `sql/01_esquema.sql`, `sql/02_triggers.sql` y `sql/03_datos.sql`. |

Ampliación HU-11 a HU-15 (mismos archivos, métodos nuevos):

| Método | Historia | Qué hace |
| --- | --- | --- |
| `ServicioEstaciones.anadirSurtidor(...)` | HU-11 | Comprueba que no se repita código/número y guarda el surtidor. |
| `ServicioEstaciones.editarEstacion(...)` | HU-12 / HU-14 | Actualiza estación y ficha en la misma transacción; exige que la ficha exista. |
| `ServicioEstaciones.bajaSurtidor(...)` | HU-13 | Bloquea la estación con `FOR UPDATE`, cuenta y rechaza borrar el último surtidor. |
| `ServicioEstaciones.cambiarEstadoSurtidor(...)` | HU-15 | Valida pertenencia y cambia el estado usando el enum Java. |
| `ServicioEstaciones.buscarEstacionCompleta(...)` | Apoyo | Carga una estación concreta con ficha y surtidores para las opciones del menú. |

Ampliación HU-24 a HU-28:

| Archivo / método | Historia | Qué hace |
| --- | --- | --- |
| `ClienteDAO.java` | HU-24 / HU-25 | Inserta, busca y lista clientes; comprueba código repetido. |
| `TarjetaFidelizacionDAO.java` | HU-26 / HU-27 / HU-28 | Alta de tarjeta libre, búsqueda por número, asignación segura y consultas. |
| `ServicioClientes.altaCliente(...)` | HU-24 / HU-25 | Valida código, nombre y al menos un contacto antes de insertar. |
| `ServicioClientes.altaTarjetaLibre(...)` | HU-26 | Evita números duplicados y crea la tarjeta sin titular. |
| `ServicioClientes.asignarTarjeta(...)` | HU-27 | Usa el dominio para impedir dos tarjetas por cliente y la UPDATE para impedir reasignar una ocupada. |
| `ServicioClientes.listarClientes()` | HU-28 | Carga clientes y vincula sus tarjetas asignadas; deja `null` los que no tienen. |

Nota: el `Cliente` de CSV/JSON (paquete raíz) y el `Cliente` de MySQL
(`gasolinera.dominio`) conviven. En `Menu.java` se usa el nombre completo del
nuevo para evitar confusiones.

HU-29 ya está implementada junto con HU-46: cuando el menú deja vacío el id de
cliente, `ServicioVentas.registrarVenta(...)` guarda `cliente_id = null` y MySQL
acepta la venta anónima. No se crea ningún cliente genérico.

Ampliación HU-30 a HU-35:

| Archivo / método | Historia | Qué hace |
| --- | --- | --- |
| `ProductoDAO.java` | HU-30/32/33/34 | Inserta, lista, busca, actualiza precio y cambia estado. |
| `HistorialPrecioDAO.java` | HU-35 | Solo consulta `historial_precio` (el trigger lo escribe). |
| `ServicioProductos.java` | HU-30..35 | Valida datos, evita referencia duplicada y evita precio igual. |
| `Menu.menuProductos()` | HU-30..35 | Submenú de alta, listado, cambio precio, retirada, historial y prueba de cantidad. |

Ampliación HU-16 a HU-23, HU-36 a HU-45, HU-46 a HU-53 y HU-54 a HU-60:

| Archivo / método | Historia | Qué hace |
| --- | --- | --- |
| `EmpleadoDAO.java`, `FuncionDAO.java`, `AsignacionFuncionDAO.java` | HU-16..23 | SQL de empleados, catálogo de funciones y periodos con condiciones. |
| `ServicioPersonal.java` | HU-16..23 | Altas, solapes de la misma función, cierre sin borrar historial, cambio de estación y supervisión sin ciclos. |
| `ProveedorDAO.java`, `AcuerdoSuministroDAO.java`, `ServicioProveedores.java` | HU-36..40 | Alta conjunta de proveedor y acuerdo, listados y baja protegida del último acuerdo. |
| `CampaniaDAO.java`, `InscripcionCampaniaDAO.java`, `ServicioCampanias.java` | HU-41..45 | Alta de campañas, inscripciones únicas y consultas LEFT JOIN. |
| `VentaDAO.java`, `LineaVentaDAO.java`, `CobroDAO.java` | HU-46..53 | SQL de cabeceras, líneas con precio cobrado y cobros parciales. |
| `ServicioVentas.registrarVenta(...)` | HU-29, HU-46..48, HU-53 | Transacción completa; el cliente puede ser null y el precio se copia del catálogo. |
| `ServicioVentas.registrarCobro(...)` | HU-49, HU-50 | Suma cobros y marca PAGADA solo si la suma es exactamente el total. |
| `DevolucionDAO.java` | HU-54..60 | Inserta devoluciones, suma cantidades/importes y consulta por línea, ticket o todas. |
| `ServicioDevoluciones.registrarDevolucion(...)` | HU-54..60 | Bloquea la línea con `FOR UPDATE`, valida la modalidad, limita lo pendiente y reintegra con el precio cobrado. |
| `Menu.menuVentas()`, `Menu.menuDevoluciones()` | HU-46..60 | Submenús para usar todas estas operaciones sin escribir SQL. |
| `IncidenciaDAO.java` | HU-61..65 | Inserta, cambia responsable/estado y consulta por estado, estación, empleado o sin asignar. |
| `ServicioIncidencias.java` | HU-61..65 | Abre sin responsable, exige la misma estación por ID, reasigna, libera y resuelve conservando el responsable. |
| `Menu.menuIncidencias()` | HU-61..65 | Submenú de alta, asignación, liberación, resolución y consultas. |

HU-71 y HU-72 no necesitan clases nuevas: `Menu.mostrarError(...)` muestra el
motivo de la validación o el SQLState/código MySQL sin cerrar la aplicación, y
los servicios comprueban antes de insertar que existan estaciones, empleados,
clientes, productos, funciones y campañas. Las claves foráneas de MySQL son la
última barrera.

HU-66 a HU-70 tampoco necesitan código Java nuevo: el trigger
`sql/02_triggers.sql` (`trg_producto_precio_historial`) se ejecuta AFTER UPDATE
sobre `producto` y solo inserta en `historial_precio` cuando
`NEW.precio_venta <> OLD.precio_venta` (HU-66 y HU-67). Al vivir en MySQL, también
funciona desde Workbench/SQL externo (HU-68). Como la operación va en transacción
InnoDB, un `ROLLBACK` deshace el precio nuevo y la fila del historial (HU-69).
HU-70 queda cubierta porque `linea_venta` guarda `precio_unitario` e `importe` al
vender y el código no los recalcula nunca desde el catálogo.

Comprobaciones realizadas **sin MySQL**:

- Compilación de todo el proyecto con `javac` y los drivers disponibles: sin errores tras cada bloque (CORTE-1, HU-11..15, HU-16..23, HU-24..28, HU-30..35, HU-36..40, HU-41..45, HU-46..53, HU-54..60 y HU-61..65).
- Ejecución de `Main`, opción `4` (ver configuración) y opción `0` (salir): el menú se muestra y cierra correctamente.
- Menú con opciones `1` a `20` y `0`: se muestra correctamente. Se ha comprobado entrar y volver de los submenús `15` (campañas), `16` (personal), `17` (ventas), `18` (devoluciones) y `19` (incidencias).
- Los comentarios de Java indican qué hace cada clase/método, qué variables de entorno hay que definir y qué ocurre si falla la conexión o un dato.

Pendiente de comprobar **con MySQL encendido** (ver detalle en `docs/12_verificacion_corte1.md`):

- Opción `3`: preparar BD; opción `1`/`2`: alta/listado de estación completa y rollback ante error.
- HU-11..15: añadir/editar/borrar surtidores y cambio de estado (sin poder borrar el último).
- HU-24..29: clientes/tarjetas y venta anónima (`cliente_id` null).
- HU-30..40: productos, historial de precios, proveedores y acuerdos.
- HU-41..45: campañas e inscripciones (incluida fecha fuera de periodo y duplicado).
- HU-16..23: personal, periodos de función, cierre de historial, cambio de estación y supervisión sin ciclos.
- HU-46..53: ventas con líneas, cobros parciales/exactos y ticket con precio cobrado.
- HU-54..60: devoluciones parciales/sucesivas, precio cobrado, aptitud y prueba simultánea HU-57 (`FOR UPDATE`).
- HU-61..65: incidencias (misma estación, sin responsable, resolución y consultas).
- HU-66..70: trigger desde menú y desde SQL externo, rollback y trazabilidad de tickets antiguos.
