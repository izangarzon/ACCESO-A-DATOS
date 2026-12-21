# Seguimiento de mejoras de la Fase 1

Documento para el apartado 2 de la Fase 2: registrar las mejoras de la devolución
de la Fase 1 y cómo se comprueban.

## 1. Estado actual (información aportada por el alumno)

- El alumno indica que **no ha recibido/aplicado cambios concretos de mejora** de
  la devolución de la Fase 1 en este momento.
- Durante el Apartado 2 **no se han modificado** las funcionalidades anteriores de
  CSV/JSON/Pagos; se han conservado y se accede a ellas desde la opción 20 del
  menú (`Menu.menuClientesPagos()`).
- Por tanto, no se inventan mejoras. Cuando exista la devolución real, se añadirá
  aquí cada mejora con su identificador.

## 2. Seguimiento

| ID mejora | Descripción de la mejora | Dónde se ha hecho (clase/método) | Cómo se ha comprobado | Resultado observado | Estado |
| --- | --- | --- | --- | --- | --- |
| M-F1-01 | Pendiente: no se ha recibido mejora concreta de la devolución de Fase 1. | — | — | — | Pendiente |

## 3. Mejoras o comprobaciones pendientes

- [ ] Revisar la devolución/corrección real de la Fase 1 y copiar aquí las mejoras concretas.
- [ ] Aplicar cada mejora en la clase/método correspondiente (si procede).
- [ ] Comprobar que cada mejora no rompe CSV/JSON/Pagos (opción 20: clientes JSON y pagos CSV).
- [ ] Indicar expresamente antes de la entrega qué mejoras siguen pendientes.

## 4. Comprobación de no regresión (Apartado 2)

| Comprobación | Dónde | Resultado | Estado |
| --- | --- | --- | --- |
| El menú antiguo CSV/JSON/Pagos sigue disponible | `src/Menu.java`, opción 20 / `menuClientesPagos()` | El submenú se mantiene y compila | Comprobado por compilación/revisión; pendiente prueba funcional con datos reales |
| No se han eliminado clases de Fase 1 | `Cliente.java`, `Pago.java`, `Gasolinera.java`, `GestorFicheros.java`, etc. | Siguen en el proyecto | Comprobado por revisión |
| Compilación del proyecto completo | `javac` con drivers MySQL/SQLite | Salida 0 (`classes11`) | Comprobado |

## 5. Recomendación Git (no ejecutada)

Cuando revises este documento:

```text
git add PracticasGASOLINERA/GasolineraDesdeCero/docs/11_mejoras_fase1.md
git commit -m "docs: actualiza seguimiento de mejoras de fase 1"
```
