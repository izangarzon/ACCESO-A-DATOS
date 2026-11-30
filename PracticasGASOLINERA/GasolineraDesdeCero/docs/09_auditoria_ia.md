# Auditoría de IA

Registro de tres intervenciones relevantes durante la práctica
`GasolineraDesdeCero`, con ejemplos concretos de lo que la IA hizo bien y de lo
que hizo mal. No se incluyen conversaciones completas: solo la petición
resumida, la propuesta, lo que se aceptó o cambió y cómo se verificó.

Herramienta utilizada: el asistente de IA integrado en OpenCode, empleado para
analizar el repositorio, preparar los scripts y revisar el código. La
responsabilidad del resultado es del alumno.

## 1. Registro de las tres intervenciones

### Intervención 1. Decisión de diseño: historial de precios

**Petición resumida.** «¿Cómo registro automáticamente los cambios de precio sin
duplicar el historial dentro de `Producto` y sin que la aplicación pueda
editarlo?»

**Propuesta de la IA.** Crear la tabla `historial_precio` con el precio anterior,
el nuevo y la fecha; escribirla con un trigger `AFTER UPDATE` sobre `producto`;
dejar que la clase `CambioPrecio` sea de solo lectura, sin setters ni borrado.
El trigger también se ejecuta si el precio se cambia desde Workbench, y como
InnoDB comparte la transacción, un `ROLLBACK` revierte el precio y su entrada.

**Qué se aceptó o modificó.** Se aceptó el trigger y la clase de solo lectura.
Se rechazó guardar una lista de cambios dentro de `Producto`, porque habría dos
fuentes de verdad y la aplicación podría escribir un historial que no coincidiera
con el precio. Se añadieron tres `CHECK` (`precio_anterior > 0`,
`precio_nuevo > 0` y precios distintos) y se limitó el ejemplo a un cambio real,
3,50 a 3,75, sin filas de relleno. Se decidió **no** añadir un trigger que
bloquee `UPDATE` o `DELETE` manuales sobre el historial, porque el enunciado pide
que la aplicación no ofrezca esas operaciones, no que la base impida el
mantenimiento.

**Verificación.** El proyecto compila 60 clases. Un programa temporal construyó
`CambioPrecio` con 3,75 y comprobó que se rechazan el mismo precio, un precio
cero y una fecha nula. Las pruebas 20 a 25 de `04_comprobaciones.sql` preparan
los cuatro casos del trigger y el `ROLLBACK`. **Todavía no se han ejecutado en
MySQL**, porque en el equipo no hay servidor instalado.

### Intervención 2. Comprobación de comportamiento: errores deliberados sin cortar el script

**Petición resumida.** «¿Cómo hago que `04_comprobaciones.sql` pruebe errores
deliberados sin que el primer error corte la carga ni obligue a usar `--force`?»

**Propuesta de la IA.** Meter cada sentencia que debe fallar en un procedimiento
con `CONTINUE HANDLER FOR SQLEXCEPTION`, capturar el `SQLSTATE` con
`GET DIAGNOSTICS`, informar del resultado y terminar con `ROLLBACK`. Separar dos
bloques: uno para las restricciones que sí están garantizadas y otro para las
reglas que SQL acepta y debe validar Java/JDBC. En el segundo bloque, el
resultado correcto es «ACEPTADO POR SQL», no un error.

**Qué se aceptó o modificó.** Se aceptó el manejador y el `ROLLBACK`. Se añadió
un `DROP PROCEDURE` al final de cada bloque para no dejar procedimientos
temporales. Se separaron 12 pruebas de restricciones garantizadas y 12 de reglas
pendientes. No se usó `--force` ni se desactivaron claves foráneas.

**Verificación.** Revisión estática del archivo: 24 procedimientos, 24 `CALL`,
24 `DROP`, 24 manejadores, 26 transacciones y 26 `ROLLBACK`, con `DELIMITER`
equilibrados. La ejecución real sigue pendiente en el MySQL de clase.

### Intervención 3. Comprobación de comportamiento: contar líneas y ajustar un reintegro

**Petición resumida.** «Revisa que los datos de `03` cubren al menos diez líneas
de venta y que las devoluciones no superan la cantidad ni el importe de la
línea.»

**Propuesta inicial de la IA.** Informó de 11 líneas de venta y de tres
reintegros de `3,60 + 2,16 + 3,24 = 9,00 €`, aplicando un tope al importe de la
línea.

**Qué estaba mal y cómo se corrigió.** El archivo tenía 10 líneas (6 de las
ventas anteriores al cambio de precio y 4 de las posteriores), no 11. Además, el
último reintegro de `3,24 €` hacía que la suma superara los `8,99 €` de la línea;
el valor correcto era `3,23 €`, porque `3,60 + 2,16 + 3,23 = 8,99`. La IA
corrigió el dato y cambió el comentario de «11 líneas» a «10 líneas». Se aceptó
la corrección, se recontaron las tuplas a mano y se revisó la consulta 18.

**Verificación.** Recuento manual de `03_datos.sql`: 6 + 4 = 10 líneas.
Comprobación aritmética del reintegro y revisión de que `LineaVenta.calcularReintegro(...)`
aplica `min(proporcional, pendiente)`. La consulta 11 y la consulta 18 de `04`
están preparadas para confirmarlo cuando se ejecute el script.

## 2. Casos en los que la IA lo hizo especialmente bien

1. **Detectar el tope del reintegro por redondeo.** En una línea de `1,25 kg` a
   `7,19 €`, tres devoluciones proporcionales dan `3,60 + 2,16 + 3,24 = 9,00`,
   pero la línea solo vale `8,99`. La IA propuso cambiar la última a `3,23` y
   explicó que el método Java ya usa `min(proporcional, pendiente)`. Es un caso
   real en el que el redondeo habría dejado una devolución por encima del
   importe original.
2. **Separar los errores esperados de la carga inicial.** En lugar de un script
   que se corta en el primer duplicado, propuso procedimientos con manejador y
   `ROLLBACK`. Así los errores deliberados se informan sin ensuciar la base y sin
   `--force`.
3. **No duplicar el historial en Java.** La propuesta de tabla más trigger más
   clase de solo lectura evita que `Producto` y `historial_precio` puedan
   contradecirse. La aplicación no puede escribir un historial distinto del que
   genera el trigger.

## 3. Casos en los que la IA lo hizo especialmente mal

1. **Contó mal las líneas de venta.** Dijo que había 11 cuando había 10 y lo
   dejó escrito como resultado esperado en `04`. El error se detectó al
   recontar las tuplas de `03`, no al compilar. Lección: un script que se ejecuta
   no demuestra que los números contados sean correctos; hay que verificar las
   cifras con una consulta o a mano.
2. **Presentó una revisión estática como si fuera una ejecución.** En este
   equipo no hay MySQL y, aun así, es fácil redactar «comprobado» cuando solo se
   ha revisado el texto. Se corrigió el vocabulario: lo ejecutado son la
   compilación y las demostraciones Java; los scripts SQL están «preparados y
   revisados», pendientes de ejecutar en clase.
3. **Propuso complicaciones que no hacían falta.** En distintos momentos sugirió
   un trigger para bloquear el mantenimiento manual del historial, más filas de
   relleno para llegar a cinco por tabla y una clase `LoteTarjetas`. Se
   rechazaron porque el enunciado no las pide, porque añaden complejidad y
   porque las filas de relleno ocultan los casos que se quieren demostrar.
4. **No resolvió una ambigüedad de negocio.** `limite_devoluciones` se guarda
   como `DECIMAL(12,2)`, pero no está claro si son euros o un número de
   operaciones. La IA lo dejó como decisión del alumno en lugar de inventar una
   interpretación. Es una limitación consciente, no una regla implementada.

## 4. Comprobaciones realizadas y pendientes

| Comprobación | Resultado |
| --- | --- |
| Compilación con Java 21 | 60 clases, sin errores |
| Nueve demostraciones del dominio | Terminan sin errores |
| Columnas de `03` y `04` contra `01` | Todas existen; no falta ninguna obligatoria |
| Procedimientos de `04` | 24 creados, 24 llamados, 24 eliminados |
| Transacciones de `04` | 26 `START TRANSACTION` y 26 `ROLLBACK` |
| Recuento de líneas de venta | 10 líneas (6 + 4) |
| Devoluciones de la línea 2 | 0,500 + 0,300 + 0,450 = 1,250 kg; 3,60 + 2,16 + 3,23 = 8,99 € |
| Ejecución de `01` a `04` en MySQL | **Pendiente**: no hay servidor en el equipo de preparación |
| Pruebas del trigger en MySQL | **Pendientes** de la ejecución anterior |
| Lectura de los `SQLSTATE` de los errores deliberados | **Pendiente** de la ejecución anterior |

## 5. Revisión final del alumno

Antes de entregar, el alumno debe:

- ejecutar `01`, `02`, `03` y `04` en el MySQL de clase y comparar los
  resultados con los comentarios del script;
- ejecutar las nueve demostraciones y comprobar que siguen terminando sin
  errores;
- decidir el significado de `limite_devoluciones` y dejarlo escrito si se usa;
- comprobar que puede explicar por qué el historial se escribe con un trigger y
  por qué las reglas pendientes se validan en Java y en la futura transacción
  JDBC;
- revisar este documento y ajustar cualquier detalle que no coincida con su
  experiencia real.

Este registro no sustituye la revisión del alumno: la IA puede proponer, pero la
responsabilidad de entender y defender el resultado es de quien firma la
práctica.
