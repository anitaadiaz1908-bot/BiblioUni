# Informe final de pruebas – BiblioUni

| Campo | Valor |
|-------|-------|
| **Proyecto** | BiblioUni – sistema de préstamos de la biblioteca |
| **Asignatura** | Pruebas de software – Unidad 3 |
| **Responsable** | Ana María Díaz Parra |
| **Rama** | `feature/suite-pruebas` |
| **Fecha** | diciembre de 2026 |
| **Documentos relacionados** | `estrategia.md` (U1), `plan_de_pruebas.md` y `casos_de_prueba.md` (U2) |

---

## 1. Resumen ejecutivo

En esta unidad se completó la suite de pruebas de BiblioUni. En la Unidad 2 solo estaban probados los servicios con pruebas unitarias. Ahora se agregaron:

- **Pruebas de API con MockMvc** para los controladores de materiales, préstamos y reservas (se levanta la aplicación completa con la base H2 y se hacen peticiones HTTP simuladas).
- **Una colección de Postman con 35 requests** y pruebas de contrato en cada uno (status code, `Content-Type` y estructura del JSON).
- **Swagger UI** (springdoc) para documentar la API, con los mismos endpoints que tiene la colección de Postman.
- **JaCoCo con regla de cobertura**: si la capa de servicios baja del 60 % de líneas (o del 50 % de ramas) el build falla.
- **GitHub Actions** corriendo `mvn clean verify` en cada push y Pull Request y subiendo el reporte de JaCoCo como artefacto.

**Resultado general:** se ejecutaron 87 pruebas automatizadas (86 pasan y 1 está deshabilitada a propósito porque documenta un defecto pendiente), 0 fallos. La colección de Postman pasa sus 112 aserciones. Durante las pruebas se encontraron **5 defectos reales**: 3 se corrigieron en esta misma rama y 2 quedan pendientes (severidad media y baja).

Herramientas usadas: JUnit 5, Mockito, Spring Boot Test (MockMvc), Hamcrest/JsonPath, JaCoCo 0.8.12, Postman (Collection Runner), Swagger UI (springdoc-openapi 2.6.0), GitHub Actions y Maven.

---

## 2. Estadísticas de ejecución

Resultado de `mvn clean verify`:

```
Tests run: 87, Failures: 0, Errors: 0, Skipped: 1
BUILD SUCCESS
```

### 2.1 Pruebas por tipo

| Tipo de prueba | Clase | Métodos de prueba | Ejecuciones* | Resultado |
|----------------|-------|:-----------------:|:------------:|-----------|
| Unitaria (Mockito) | `MaterialServiceTest` | 10 | 10 | 10 pasan |
| Unitaria (Mockito) | `PrestamoServiceTest` | 10 | 16 | 16 pasan |
| Unitaria (Mockito) | `UsuarioServiceTest` | 5 | 9 | 9 pasan |
| Unitaria (Mockito) | `ReservaServiceTest` | 8 | 10 | 10 pasan |
| **Subtotal unitarias** | | **33** | **45** | **45 pasan** |
| API (MockMvc) | `MaterialControllerTest` | 16 | 22 | 22 pasan |
| API (MockMvc) | `PrestamoControllerTest` | 13 | 15 | 15 pasan |
| API (MockMvc) | `ReservaControllerTest` | 5 | 5 | 4 pasan, 1 deshabilitada (DEF-04) |
| **Subtotal API** | | **34** | **42** | **41 pasan** |
| **Total** | | **67** | **87** | **86 pasan, 0 fallan, 1 omitida** |

\* Las pruebas parametrizadas (`@ParameterizedTest`) se cuentan una vez por cada valor, por eso hay más ejecuciones que métodos.

- **Tasa de éxito:** 86 de 86 pruebas ejecutadas = **100 %**.
- **Proporción unitarias / API:** 45 unitarias (52 %) y 42 de API (48 %). En la U2 todo era unitario; ahora la suite está más balanceada.
- **Pruebas parametrizadas nuevas en esta unidad:** 5 (`@ValueSource` y `@CsvSource`), por ejemplo buscar por id con `-1`, `0` y `999999` → 404, y el límite de 3 préstamos con 0, 2 y 3 préstamos activos → 201, 201 y 400.
- **Casos exitosos vs. de error en las pruebas de API:** 19 ejecuciones verifican respuestas 2xx y 23 verifican respuestas 4xx (400 y 404).

### 2.2 Qué cubre cada prueba de API

Las pruebas están organizadas por endpoint con clases `@Nested`:

| Endpoint | Verbo | Casos probados |
|----------|-------|----------------|
| `/api/materiales` | GET | lista JSON, filtro por título |
| `/api/materiales/disponibles` | GET | no muestra los prestados |
| `/api/materiales/{id}` | GET | material correcto (3 tipos), id inexistente (3 valores), id no numérico |
| `/api/materiales` | POST | creación (201), `@Valid` con título/autor vacíos (3 casos), id ajeno en el cuerpo, JSON mal formado |
| `/api/materiales/{id}` | PUT | actualización, id inexistente, autor vacío |
| `/api/materiales/{id}` | DELETE | 204, material prestado, material con historial |
| `/api/prestamos` | POST | préstamo con JSON anidado (usuario y material), límite de 3 (3 valores), material ocupado, usuario inexistente, falta parámetro, material apartado |
| `/api/prestamos/{id}/devolucion` | PUT | a tiempo, con multa de $3.000, doble devolución, id inexistente, lista de espera |
| `/api/prestamos/usuario/{id}` | GET | solo préstamos activos, usuario inexistente |
| `/api/reservas` | POST | anotarse (201), material disponible (400) |
| `/api/reservas/posicion` | GET | posición en la fila, falta parámetro |

En todas se revisa el status code, el `Content-Type: application/json` y los campos del JSON con `jsonPath` (incluyendo JSON anidado como `$.usuario.correo` y `$.material.estado`).

---

## 3. Cobertura de código (JaCoCo)

El reporte se genera con `mvn clean verify` en `target/site/jacoco/index.html`. En el `pom.xml` se configuró la meta `check` con esta regla para el paquete `com.bibliouni.servicio`:

- Cobertura de **líneas** mínima: **60 %**
- Cobertura de **ramas** mínima: **50 %**

Si alguno de los dos baja, `mvn verify` falla y el check de GitHub Actions queda en rojo.

| Paquete | Cobertura de líneas | Cobertura de ramas |
|---------|:-------------------:|:------------------:|
| `com.bibliouni.servicio` | **99,2 %** | **94,7 %** |
| `com.bibliouni.controlador` | 89,7 % | 75,0 % |
| `com.bibliouni.modelo` | 87,5 % | sin ramas |
| `com.bibliouni` | 33,3 % | sin ramas |
| **Total del proyecto** | **92,9 %** (235 de 253 líneas) | **92,9 %** (39 de 42 ramas) |

Los datos salen del resumen que genera GitHub Actions y del reporte HTML de JaCoCo. La capa de servicios pasa con bastante margen el mínimo del 60 % de líneas (y también el 80 % que se había puesto en el plan de pruebas de la U2). El paquete `com.bibliouni` sale tan bajo porque solo tiene la clase `BiblioUniApplication`, y su método `main` no se ejecuta durante las pruebas (Spring Boot Test arranca la aplicación por otro camino).

![Reporte de JaCoCo por paquete](capturas/jacoco.png)

**Análisis por clase:** en la Unidad 2 `ReservaService` no tenía ninguna prueba y era la clase con menos cobertura del paquete de servicios. Con `ReservaServiceTest` (10 ejecuciones) y las pruebas de API de reservas y devoluciones, ahora se recorren todos sus métodos: anotarse, posición, asignar al siguiente y vencer el apartado de 48 horas.

**Exclusiones:** no se excluyó ninguna clase del reporte. La clase `BiblioUniApplication` (solo tiene el `main`) baja un poco el total, pero se dejó así para que el número sea real. La regla de 60 % se aplica solo a servicios porque ahí están las reglas del negocio, que es lo más importante de probar.

---

## 4. Defectos encontrados

| ID | Descripción | Cómo se encontró | Severidad | Estado |
|----|-------------|------------------|-----------|--------|
| DEF-01 | Al eliminar un material que ya tuvo préstamos (aunque esté DISPONIBLE) la API respondía **500 Internal Server Error**, porque la base de datos no deja borrarlo por la llave foránea con `prestamo`. | Prueba MockMvc `eliminarMaterialConHistorialDePrestamosDevuelve400` | Alta | Corregido |
| DEF-02 | Si el `POST /api/materiales` (o `/api/usuarios`) traía un `"id"` en el JSON, **sobrescribía el registro que ya tenía ese id**. Además, como `registrar` pone el estado en DISPONIBLE, un libro PRESTADO quedaba como DISPONIBLE y se podía volver a prestar. | Prueba MockMvc `crearConIdDeOtroMaterialNoLoSobrescribe` | Alta | Corregido |
| DEF-03 | Cuando faltaba un parámetro (`POST /api/prestamos` sin `materialId`), el id no era número (`/api/materiales/abc`) o el JSON estaba mal formado, la API respondía 400 con la respuesta genérica de Spring, **sin el campo `error`** que usan las demás respuestas. Rompía el contrato que se revisa en Postman. | Pruebas de contrato en Postman (requests 04, 10, 22 y 28) | Media | Corregido |
| DEF-04 | Un usuario puede **anotarse en la lista de espera de un material que él mismo tiene prestado**. Cuando lo devuelve, el material queda apartado para él mismo. | Prueba exploratoria con Postman; queda documentado en `ReservaControllerTest` con `@Disabled` | Media | Pendiente |
| DEF-05 | El campo `rol` del usuario acepta cualquier texto (por ejemplo `"PIRATA"` o vacío), cuando solo debería ser `ESTUDIANTE` o `DOCENTE`. | Prueba exploratoria con Postman | Baja | Pendiente |

### Corrección de los defectos

- **DEF-01:** en `MaterialService.eliminar` se revisa antes si el material tiene préstamos (`PrestamoRepository.existsByMaterialId`). Si tiene, se lanza `ReglaNegocioException` y la API responde 400 con el mensaje *"No se puede eliminar un material que tiene préstamos registrados"*.
- **DEF-02:** en `MaterialService.registrar` y `UsuarioService.registrar` se pone `setId(null)` antes de guardar, así siempre se crea un registro nuevo.
- **DEF-03:** se agregaron 3 manejadores en `ManejadorErrores` (`MissingServletRequestParameterException`, `MethodArgumentTypeMismatchException` y `HttpMessageNotReadableException`) que responden `{"error": "..."}`.

Cada corrección tiene su prueba, así si el defecto vuelve a aparecer la suite lo detecta.

### Métricas de defectos

| Métrica | Valor | Cálculo |
|---------|-------|---------|
| Defectos encontrados | 5 | 2 altos, 2 medios, 1 bajo |
| Defectos corregidos | 3 (60 %) | DEF-01, DEF-02, DEF-03 |
| Defectos críticos/altos abiertos | 0 | Se cumple el criterio de salida del plan |
| Densidad de defectos | ≈ 7,7 defectos/KLOC | 5 defectos / 0,652 KLOC (652 líneas de código en `src/main`, sin líneas vacías ni comentarios) |
| Defectos encontrados por pruebas automatizadas | 2 de 5 (40 %) | DEF-01 y DEF-02 con MockMvc |
| Defectos encontrados por pruebas de contrato / exploratorias (Postman) | 3 de 5 (60 %) | DEF-03, DEF-04 y DEF-05 |

---

## 5. Resultados de Postman

La colección `postman/BiblioUni.postman_collection.json` tiene **35 requests** en 5 carpetas (materiales, usuarios, préstamos, lista de espera, devolución y eliminación) y cubre los **14 endpoints** documentados en Swagger UI. También se entrega el entorno `postman/BiblioUni_Local.postman_environment.json` con la variable `baseUrl`.

Cada request tiene pruebas de contrato en la pestaña *Tests*:

- Status code esperado (200, 201, 204, 400 o 404).
- `Content-Type` que incluya `application/json` (menos el DELETE con 204, que no tiene cuerpo).
- Propiedades obligatorias del JSON (`pm.expect(json).to.have.property("titulo")`, etc.) y tipos de datos (`id` es número, `activo` es booleano, `estado` es uno de los valores del enum).
- En los errores, que exista el campo `error` con el mensaje correcto.

Los ids que devuelve la API (`materialId`, `usuarioId`, `prestamoId`…) se guardan en **variables de colección** y se reutilizan en los requests siguientes. El correo del usuario se genera con `Date.now()` en un *pre-request script*, así la colección se puede correr varias veces seguidas sin que falle por correo repetido.

**Resultado del Collection Runner:** 35 requests, 112 aserciones, 0 fallidas.

![Collection Runner de Postman](capturas/postman_runner.png)

Swagger UI (`http://localhost:8080/swagger-ui.html`) muestra los mismos endpoints que la colección:

![Swagger UI](capturas/swagger.png)

---

## 6. Integración continua

El workflow `.github/workflows/ci.yml` se ejecuta en cada push (ramas `main`, `develop` y `feature/**`) y en cada Pull Request hacia `develop` y `main`:

1. Configura Java 17.
2. Ejecuta `mvn -B clean verify` (pruebas + reporte + regla de cobertura).
3. Escribe en el resumen del workflow una tabla con la cobertura por paquete.
4. Sube como artefactos el reporte de JaCoCo (`reporte-jacoco`) y los resultados de Surefire (`resultados-pruebas`).

El README tiene el badge del estado del workflow.

![Workflow exitoso en GitHub Actions](capturas/ci_verde.png)

Resumen de cobertura que deja el workflow en cada ejecución:

![Resumen de cobertura en GitHub Actions](capturas/ci_cobertura.png)

---

## 7. Lecciones aprendidas

### Qué funcionó bien

- **Las pruebas de API encontraron cosas que las unitarias no podían ver.** DEF-01 no aparece en `MaterialServiceTest` porque ahí el repositorio está simulado con Mockito y el mock deja "borrar" cualquier cosa. Solo al levantar la aplicación con la base de datos real (H2) salió el error 500. Esto me mostró por qué se necesitan varios niveles de prueba.
- **Las pruebas de contrato obligan a que todas las respuestas tengan el mismo formato.** Sin Postman revisando el campo `error` en cada respuesta, DEF-03 hubiera pasado desconocido, porque el status 400 sí era correcto.
- **Crear los datos dentro de cada prueba** (en vez de depender de datos cargados antes) hizo que las pruebas de MockMvc no fallaran por el orden en que JUnit las ejecuta, aunque todas compartan la misma base H2.
- **La regla de JaCoCo en el build** hace que la cobertura no sea solo un número para mirar: si alguien borra pruebas, el pipeline lo frena.

### Qué mejoraría en un proyecto futuro

- **Empezar las pruebas de API desde la Unidad 1.** Los dos defectos de severidad alta estaban desde el proyecto base y se hubieran encontrado mucho antes.
- **Usar DTOs en vez de recibir directamente las entidades** en los controladores. DEF-02 pasó porque el JSON se convierte directo en la entidad `Material` y el cliente puede mandar campos que no debería (como el `id`).
- **Corregir DEF-04 y DEF-05**: DEF-04 necesita que `ReservaService` consulte los préstamos activos del usuario, y DEF-05 se puede resolver con un enum `Rol` en vez de un `String`. Ya hay una prueba deshabilitada lista para DEF-04.
- **Correr la colección de Postman también en el CI** con newman, para que las pruebas de contrato se ejecuten solas en cada push y no solo de forma manual.
- **Medir mutation testing** (por ejemplo con PIT) para saber si las aserciones de verdad detectan cambios en el código y no solo cuánto código se recorre.

---

## 8. Análisis crítico y conclusiones

Comparando con los objetivos del plan de pruebas (U2), los criterios de salida se cumplen: 100 % de las pruebas automatizables ejecutadas y en verde, cobertura de servicios de 99,2 % en líneas y 94,7 % en ramas (el plan pedía mínimo 80 %), 0 defectos críticos o altos abiertos y como máximo un defecto medio abierto (DEF-04).

Un punto a tener en cuenta es que una cobertura alta no significa que no haya defectos: DEF-04 está en código que sí tiene cobertura (`anotarseEnLista` se ejecuta en varias pruebas), pero ninguna prueba preguntaba por ese caso. La cobertura dice qué código se ejecutó, no si se probaron las reglas correctas. Por eso fue importante combinar pruebas automatizadas con pruebas exploratorias en Postman.

También se notó que la mayoría de los defectos (4 de 5) están en la frontera entre la API y el negocio (validación de entradas, formato de errores, datos que manda el cliente), no en los cálculos como la multa o el límite de préstamos, que ya estaban bien probados desde la U2 con TDD y valores límite.

En resumen, el proyecto pasó de tener solo pruebas unitarias a tener una suite completa en varios niveles (unitarias, API y contrato), con medición de cobertura y ejecución automática en GitHub Actions. BiblioUni queda en un estado estable para seguir creciendo con más seguridad.
