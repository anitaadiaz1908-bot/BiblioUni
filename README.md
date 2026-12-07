# BiblioUni

[![CI - pruebas y cobertura](https://github.com/anitaadiaz1908-bot/BiblioUni/actions/workflows/ci.yml/badge.svg)](https://github.com/anitaadiaz1908-bot/BiblioUni/actions/workflows/ci.yml)

Sistema de préstamos para la biblioteca de la universidad, hecho con **Spring Boot**. Funciona por medio de una API REST.

## Funcionalidades

- Registrar y buscar materiales (libros, revistas, tesis).
- Registrar usuarios (estudiantes y docentes) con correo válido y sin repetir.
- Prestar y devolver materiales (máximo 3 préstamos activos por usuario, 8 días de préstamo).
- Multa de $1.000 por cada día de retraso al devolver.
- **Gancho innovador – Lista de espera inteligente:** si un material está prestado, el estudiante se anota en una fila. Cuando lo devuelven, queda apartado 48 horas para el primero de la fila. Si no lo recoge, pasa al siguiente.

## Requisitos

- Java 17 o superior
- Maven 3.8 o superior

## Cómo ejecutar

```bash
# Ejecutar la aplicación (queda en http://localhost:8080)
mvn spring-boot:run

# Ejecutar las pruebas, generar la cobertura y revisar el mínimo de 60 % en servicios
mvn clean verify
```

Después de `mvn clean verify`:
- Los resultados de las pruebas quedan en `target/surefire-reports/`.
- El reporte de cobertura (JaCoCo) queda en `target/site/jacoco/index.html` (abrirlo con el navegador).
- Si la cobertura de `com.bibliouni.servicio` baja del 60 % de líneas o del 50 % de ramas, el build falla.

### Documentación de la API (Swagger)

Con la aplicación corriendo, entrar a **http://localhost:8080/swagger-ui.html**. Ahí están todos los endpoints y se pueden probar desde el navegador.

### Colección de Postman

1. En Postman: *Import* → seleccionar `postman/BiblioUni.postman_collection.json` y `postman/BiblioUni_Local.postman_environment.json`.
2. Escoger el entorno **BiblioUni Local** (arriba a la derecha).
3. Con la aplicación corriendo, clic derecho en la colección → *Run collection* → *Run BiblioUni*.

Los requests se deben correr en orden porque cada uno guarda ids en variables que usan los siguientes.

## Endpoints principales

| Método | URL | Qué hace |
|--------|-----|----------|
| GET | `/api/materiales` | Lista los materiales (se puede filtrar con `?titulo=`) |
| GET | `/api/materiales/disponibles` | Lista solo los disponibles |
| GET | `/api/materiales/{id}` | Busca un material |
| POST | `/api/materiales` | Registra un material |
| PUT | `/api/materiales/{id}` | Actualiza título, autor y tipo |
| DELETE | `/api/materiales/{id}` | Elimina un material disponible y sin préstamos |
| GET | `/api/usuarios` | Lista los usuarios |
| GET | `/api/usuarios/{id}` | Busca un usuario |
| POST | `/api/usuarios` | Registra un usuario |
| POST | `/api/prestamos?usuarioId=1&materialId=2` | Presta un material |
| PUT | `/api/prestamos/{id}/devolucion` | Devuelve un material |
| GET | `/api/prestamos/usuario/{usuarioId}` | Préstamos activos de un usuario |
| POST | `/api/reservas?usuarioId=1&materialId=2` | Se anota en la lista de espera |
| GET | `/api/reservas/posicion?usuarioId=1&materialId=2` | Consulta la posición en la fila |

## Organización del proyecto

```
src/
├── main/java/com/bibliouni/
│   ├── modelo/        → entidades (Material, Usuario, Prestamo, Reserva)
│   ├── repositorio/   → acceso a la base de datos
│   ├── servicio/      → reglas de la biblioteca
│   └── controlador/   → API REST
└── test/java/com/bibliouni/
    ├── servicio/      → pruebas unitarias de los servicios
    └── controlador/   → pruebas de integración y de API
docs/pruebas/
├── estrategia.md          → estrategia de pruebas
├── calidad_iso25010.md    → evaluación de calidad ISO/IEC 25010
├── escenarios.md          → escenarios de prueba narrativos
├── plan_de_pruebas.md     → plan de pruebas (IEEE 829) – Unidad 2
├── casos_de_prueba.md     → 22 casos de prueba formales – Unidad 2
├── informe_final.md       → informe final de pruebas – Unidad 3
├── capturas/              → capturas de JaCoCo, Postman, Swagger y CI
└── mapa_conceptual.png    → mapa conceptual de pruebas de software
postman/
├── BiblioUni.postman_collection.json         → 35 requests con pruebas de contrato
└── BiblioUni_Local.postman_environment.json  → entorno con baseUrl
.github/workflows/ci.yml   → integración continua (mvn clean verify + reporte JaCoCo)
```

## Pruebas unitarias (Unidad 2)

| Clase de prueba | Qué prueba | Pruebas |
|-----------------|-----------|:-------:|
| `MaterialServiceTest` | Registrar, buscar por id (existe / no existe), buscar por título, eliminar prestado | 5 |
| `PrestamoServiceTest` | Prestar (feliz, material no disponible, límite de 3, usuario inexistente), devolver, multa por retraso | 14 |
| `UsuarioServiceTest` | Correo válido, correos inválidos y correo repetido | 7 |
| `MaterialControllerTest` | El endpoint `/api/materiales` responde | 1 |

## Suite de pruebas completa (Unidad 3)

| Clase de prueba | Tipo | Ejecuciones |
|-----------------|------|:-----------:|
| `MaterialServiceTest` | Unitaria (Mockito) | 10 |
| `PrestamoServiceTest` | Unitaria (Mockito) | 16 |
| `UsuarioServiceTest` | Unitaria (Mockito) | 9 |
| `ReservaServiceTest` | Unitaria (Mockito) | 10 |
| `MaterialControllerTest` | API (MockMvc) | 22 |
| `PrestamoControllerTest` | API (MockMvc) | 15 |
| `ReservaControllerTest` | API (MockMvc) | 5 (1 deshabilitada por DEF-04) |
| **Total** | | **87** |

Las pruebas de API usan `@SpringBootTest` + `@AutoConfigureMockMvc`, están organizadas por endpoint con `@Nested` y revisan status code, `Content-Type` y estructura del JSON con `jsonPath`. El detalle de resultados, cobertura y defectos está en [`docs/pruebas/informe_final.md`](docs/pruebas/informe_final.md).

### Notas de la Unidad 2

Se usan JUnit 5 y Mockito (`@Mock`, `@InjectMocks`), patrón AAA y nombres en español. La multa y la validación del correo se hicieron con TDD (ver commits `test(red)`, `feat(green)` y `refactor` en la rama `feature/plan-tests`).

### Estrategia de organización del repositorio de pruebas

- Las pruebas siguen la convención de Maven: todo va en `src/test/java`.
- La carpeta de pruebas tiene **la misma estructura de paquetes** que el código principal, así cada clase tiene su prueba en el mismo lugar (ej.: `servicio/MaterialService` → `servicio/MaterialServiceTest`).
- Las clases de prueba terminan en `Test` para que Maven (Surefire) las encuentre solas.
- La documentación de pruebas va en `docs/pruebas/`.
- Ramas: el trabajo de pruebas se hace en ramas `feature/...` y se une a `develop` por medio de Pull Request, solo si el check de GitHub Actions (`mvn clean verify`) pasa. Después `develop` se une a `main`.
