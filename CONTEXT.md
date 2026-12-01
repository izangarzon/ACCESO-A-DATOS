# CONTEXT.md — Acceso a Datos

Complemento de `README.md` (qué es y cómo ejecutar) y de `AGENTS.md` (normas de estilo).
Aquí solo están el estado actual y lo que hay que recordar.

**Actualizado:** 2026-12-01

## 1. Proyecto y estructura

Práctica de 2.º DAM. Java 21. `GasolineraDesdeCero` no usa Maven: se compila con
`javac`. `Practica2GasolineraBaseDeDatos` tiene `pom.xml` y `RA2-JDBC` usa Gradle.

```text
RepositorioGitHubAccesoDatos/
├── PracticasGASOLINERA/
│   ├── GasolineraDesdeCero/            ← trabajo actual
│   │   ├── src/                        Main, CSV/JSON y gasolinera/dominio (60 clases)
│   │   ├── docs/                       00_entrega, 02_modelo_relacional_y_diccionario,
│   │   │                               06_justificacion_modelo_java_mysql,
│   │   │                               07_reglas_de_negocio,
│   │   │                               08_operaciones_jdbc_futuras, 09_auditoria_ia
│   │   ├── sql/                        01_esquema → 02_triggers → 03_datos → 04_comprobaciones
│   │   ├── EnunciadoPractica.md
│   │   ├── README.md
│   │   └── AUDITORIA_IA.odt
│   ├── Practica1Gasolinera/            app CSV
│   ├── Practica1GasolineraBaseDeDatos/ app CSV + SQLite
│   ├── Practica2Gasolinera/            app CSV + JSON
│   └── Practica2GasolineraBaseDeDatos/ app CSV + JSON + SQLite/MySQL, pom.xml
├── RA2-JDBC/                           ejemplos de JDBC con Gradle
├── Examen_RA1_Proyecto_Alumno_B/
├── README.md                           detalle de ejecución
├── CAMBIOS.md                          historia CSV → JSON
├── AGENTS.md                           normas de estilo
├── CONTEXT.md                          este archivo
└── ficheros-binarios-java.zip
```

En este ordenador los proyectos antiguos de la raíz (`Gasolinera/`, `Gasolinera2/`,
`Gasolinera2BBDD/` y `GasolineraBBDDD/`) aparecen borrados en el árbol de trabajo;
su contenido está ahora en las cuatro carpetas nuevas de `PracticasGASOLINERA/`,
que todavía no tienen seguimiento. No borrar ni añadir nada de eso sin preguntar.

## 2. Convenciones del repositorio

- **Codificación:** UTF-8 en Java y en los scripts SQL.
- **Versión de Java:** 21.
- **Persistencia actual de la app:** JSON por defecto (`clientes.json` y `pagos.json`),
  con las implementaciones CSV todavía disponibles detrás de `I_AlmacenamientoCliente`
  e `I_AlmacenamientoPago`. CSV y JSON **no se sincronizan**; `MigraCSVToJson` copia
  los datos sin borrar los originales.
- **Base de datos:** MySQL 8.0.16 o posterior, porque el esquema usa `CHECK`.
  Tablas InnoDB con `utf8mb4` y una PK `INT AUTO_INCREMENT` por tabla (23 tablas).
  El trigger `trg_producto_precio_historial` se crea en `02_triggers.sql`.
- **Nombres SQL:** sin ñ en identificadores (`campania`, `inscripcion_campania`).
- **Importes:** `BigDecimal` y redondeo `HALF_UP` a 2 decimales en
  `Validaciones.redondearImporte(...)`.
- **Credenciales:**variables de entorno `GASOLINERA_MYSQL_URL`,
  `GASOLINERA_MYSQL_USER` y `GASOLINERA_MYSQL_PASSWORD`. Nunca en el código.
- **Sin diagrama entidad-relación:** el modelo y el diccionario están en
  `docs/02_modelo_relacional_y_diccionario.md`.
- **Ignorados:** `.idea/` y `*.iml` no se siguen. Tampoco `out/`, `target/` ni los
  ficheros `.sqlite`. No hay `.gitignore` en la raíz del repositorio.
- **Git:** no hacer commit ni push sin permiso explícito del usuario.

## 3. Estado del árbol de trabajo (2026-12-01)

Se ha ejecutado `git pull origin main`: fast-forward de `164c55b` a `04247ed`
(*Completa la entrega de GasolineraDesdeCero*). Resumen de `git status --short`:

```text
 M AGENTS.md
 M CONTEXT.md
 D  134 ficheros de Gasolinera/, Gasolinera2/, Gasolinera2BBDD/ y GasolineraBBDDD/
?? .idea/
?? PracticasGASOLINERA/GasolineraDesdeCero/.idea/
?? PracticasGASOLINERA/GasolineraDesdeCero/Gasolinera.iml
?? PracticasGASOLINERA/Practica1Gasolinera/
?? PracticasGASOLINERA/Practica1GasolineraBaseDeDatos/
?? PracticasGASOLINERA/Practica2Gasolinera/
?? PracticasGASOLINERA/Practica2GasolineraBaseDeDatos/
```

En esta sesión solo se ha editado `CONTEXT.md`; `AGENTS.md`, las 134 bajas y las
carpetas nuevas ya estaban en el equipo. Repetir `git status` antes de cualquier
limpieza o commit. El índice (`git diff --cached`) está vacío.

## 4. Puntos de entrada rápidos

| Objetivo | Cómo |
| --- | --- |
| Índice de la entrega | `PracticasGASOLINERA/GasolineraDesdeCero/docs/00_entrega.md`. |
| App de la gasolinera | Desde `PracticasGASOLINERA/GasolineraDesdeCero`: `javac -encoding UTF-8 -d out src/*.java src/gasolinera/dominio/*.java` y `java -cp out Main`. |
| Nueve demostraciones | `java -cp out gasolinera.dominio.DemostracionEstaciones`, `...Personal`, `...Clientes`, `...Productos`, `...Proveedores`, `...Campanias`, `...Ventas`, `...Devoluciones`, `...Incidencias`. |
| Scripts MySQL | En `GasolineraDesdeCero/sql/`: `01_esquema.sql` → `02_triggers.sql` → `03_datos.sql` → `04_comprobaciones.sql`. El cuarto se ejerce en una sola sesión porque usa variables y procedimientos temporales. |
| Otras prácticas | `Practica1Gasolinera/src/Main.java`, `Practica1GasolineraBaseDeDatos/src/Main.java`, `Practica2Gasolinera/src/Main.java`, `Practica2GasolineraBaseDeDatos/src/Main.java`. |
| Ejemplos JDBC | En `RA2-JDBC/`: `.\gradlew.bat runSqlite` o `runMysql`. |
| Prueba JDBC | En `RA2-JDBC/`: `.\gradlew.bat test`. |
| Preparar SQLite | En `RA2-JDBC/`: `python tools/preparar_sqlite.py`. |
| Examen RA1 | Clase `ExamenRA1B`, datos en `Examen_RA1_Proyecto_Alumno_B/datos/entrada`. |

Los ficheros de datos se buscan en el directorio desde el que se ejecuta el programa.
La comprobación actual: los 60 ficheros `.java` de `GasolineraDesdeCero` compilan con Java 21.

## 5. Funciona y pendiente

- **Funciona:** app de clientes y pagos con CSV y JSON; migración CSV a JSON;
  modelo de dominio de `GasolineraDesdeCero` (estaciones, personal, clientes,
  tarjetas, productos, proveedores, campañas, ventas, devoluciones e incidencias);
  nueve demostraciones que terminan sin errores; documentación de la entrega y
  auditoría de IA; los cuatro scripts SQL y el trigger escritos y revisados de
  forma estática.
- **Pendiente:** ejecutar los cuatro scripts en un MySQL real y leer los resultados
  de `04_comprobaciones.sql`; fase 2 de persistencia (`gasolinera.persistencia`,
  `ConexionMySQL` y DAO) y conectarla a `Main`; pasar los datos a MySQL conservando
  CSV y JSON; decidir qué se hace con las 134 bajas y las cuatro carpetas nuevas;
  subir este `CONTEXT.md` si el usuario lo autoriza.

## 6. Decisiones y precauciones

- Las interfaces `I_AlmacenamientoCliente` e `I_AlmacenamientoPago` no se modifican.
  Las futuras implementaciones MySQL las respetarán tal cual.
- `Pago` (combustible) sigue intacto. `Cobro` es una clase nueva solo para tienda;
  no se reinterpretan los pagos antiguos de CSV/JSON.
- `LineaVenta` guarda el precio cobrado. Los cambios del catálogo no reescriben
  tickets anteriores y no se busca un precio histórico.
- `Producto.validarCantidad(...)` es pública para reutilizar la regla de modalidad
  (enteros en envasados, precisión de pesada en graneles) en ventas y devoluciones.
- Devoluciones: acumulado en la línea, reintegro proporcional con `HALF_UP` y tope
  al importe pendiente; solo sobre ventas pagadas.
- Incidencias: el responsable debe trabajar en la misma estación y se conserva al
  resolver. No se confunde con el supervisor ni con las funciones.
- Reglas que MySQL no garantiza por sí solo están documentadas como notas 1-13 al
  final de `sql/01_esquema.sql` y en `docs/07_reglas_de_negocio.md`.
- `03_datos.sql` solo se ejecuta sobre tablas vacías. `$` en los scripts se usa
  con `DELIMITER`; hace falta un cliente que lo entienda.
- Código sencillo y orientado a objetos, sin patrones ni tecnologías nuevas sin
  necesidad. No eliminar funcionalidad que ya funciona sin explicarlo.

## 7. Próximos pasos

1. Autorizar y subir este `CONTEXT.md` al repositorio.
2. Ejecutar `01_esquema.sql`, `02_triggers.sql`, `03_datos.sql` y
   `04_comprobaciones.sql` en el MySQL de clase.
3. Crear `gasolinera.persistencia` con `ConexionMySQL` y los DAO, y conectarlos
   a `Main` respetando las tres operaciones descritas en `docs/08_operaciones_jdbc_futuras.md`.
4. Migrar CSV/JSON a MySQL conservando los ficheros originales.
5. Aclarar la reorganización de los proyectos antiguos antes de commitearla.

## 8. Actualizar este archivo

Cambiar la fecha, actualizar el apartado 3 con un `git status` reciente, mover lo
terminado a **Funciona** y borrar lo que ya no sirva. No copiar código aquí.
