# Verificación del CORTE-1 y ampliación de estaciones (Fase 2)

Guía para comprobar el primer corte del apartado 2 y las historias HU-11 a HU-15
sin escribir SQL a mano. Este documento acompaña a `docs/10_historias_usuario.md`.

## 1. Qué se ha implementado

- Menú nuevo con opciones MySQL (`src/Menu.java`).
- Submenú con clientes/pagos CSV/JSON de la Fase 1 (no se ha borrado).
- Alta conjunta de estación + ficha + primer surtidor con transacción
  (`src/gasolinera/servicios/ServicioEstaciones.java`).
- Consulta de estaciones con ficha y surtidores.
- Alta, edición y baja controlada de surtidores, y cambio de estado (HU-11 a HU-15).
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

Si no defines las variables, el proyecto usa los **valores de ejemplo del aula**
que ya estaban en `ConexionMySQL.java`. La opción `4` del menú muestra la URL y
el usuario, pero **nunca muestra la contraseña**.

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
| 10 | `9` | Clientes y pagos | Deben funcionar las opciones antiguas de clientes/pagos. |
| 11 | `0` | Salir | “Hasta pronto.” y termina. |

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

## 5. Qué ocurre si falla algo

| Situación | Mensaje / comportamiento | Cómo corregirlo |
| --- | --- | --- |
| Falta la tabla o la base | Error SQL con SQLState y código MySQL; el menú sigue abierto. | Ejecutar primero la opción `3`. |
| `Access denied` | Error de acceso; el menú sigue abierto. | Revisar `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`. |
| El driver no está en el classpath | `ClassNotFoundException` / `No suitable driver`. | Añadir el jar de MySQL al classpath o usar Maven. |
| Fecha mal escrita | “Formato de fecha incorrecto. Usa AAAA-MM-DD”. | Escribir, por ejemplo, `2024-05-10`. |
| Número mal escrito | “Debes introducir un número válido.” | Escribir solo dígitos. |
| Código de estación repetido | Error SQL; se hace `rollback` y no queda alta parcial. | Cambiar el código y repetir. |
| Scripts no encontrados | “No se encuentra el fichero: …\sql\...” | Ejecutar desde `PracticasGASOLINERA/GasolineraDesdeCero`. |

## 6. Estado real de la verificación

- Compilación con `javac` antes y después de HU-11 a HU-15: **correcta**.
- Menú, opción `4` y opción `0`: **probados sin MySQL**.
- Opciones `1`, `2`, `3`, `5`, `6`, `7` y `8`: **código listo, pendiente de probar con MySQL encendido**.

Cuando se ejecuten con MySQL, marca los resultados aquí y actualiza los estados
en `docs/10_historias_usuario.md`.

Nota sobre la baja simultánea: `ServicioEstaciones.bajaSurtidor` usa
`SELECT ... FOR UPDATE` sobre la estación. Así, si dos terminales intentan bajar
los dos últimos surtidores a la vez, el segundo espera y vuelve a contar: encontrará
que solo queda uno y rechazará la baja. Es el control pedido para HU-13.
