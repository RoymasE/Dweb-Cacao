# Intranet Agroindustrial - Cacao Premium del Perú S.A.C. (Backend)

**Curso:** Desarrollo Web Integrado (UTP)  
**Docente:** Willabaldo Marcelino Estrada Aro  
**Integrantes:**
- Marco Antonio Zúñiga Bernabe (Product Owner)
- Fabian Morocho Rosales (Backend Lead)
- Edward Sebastián Marticorena García (Scrum Master)
- Erickson Roy Ramírez Tarazona (Frontend Lead)
- Fernando José Rivadeneira Medina (QA & Documentación)

---

## Arquitectura del Backend

- **Lenguaje:** Java 21 LTS
- **Framework:** Spring Boot 3.3.4 (Spring Web, Spring Data JPA, Spring Security, Validation)
- **Base de Datos:** MySQL (`cacao_db` en puerto 3306; script completo en `cacao_db.sql`)
- **Seguridad:** BCrypt + JWT Stateless (`HS512`) + RBAC `@PreAuthorize` para los 6 roles operativos
- **Configuración:** Externalizada mediante variables de entorno (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`) y plantilla `application.properties.example`
- **Documentación API:** OpenAPI 3 / Swagger UI (`/swagger-ui.html`)
- **Colección de Pruebas:** `Cacao_Premium_API.postman_collection.json` (71 peticiones en 15 carpetas)

---

## Cobertura de Módulos (Sprints 1 al 5)

| Sprint | Historias de Usuario | Funcionalidad Implementada |
|---|---|---|
| **Sprint 1** | HU-01, HU-02, HU-11 | Autenticación JWT, contraseñas BCrypt sin exposición en JSON, gestión de usuarios y autorización RBAC para `ADMIN`, `GERENTE`, `JEFE_PLANTA`, `ACOPIADOR`, `VENDEDOR` y `SUPERVISOR_CALIDAD`. |
| **Sprint 2** | HU-03, HU-04, HU-12 | Áreas de planta, agricultores asociados con contratos comunales y clientes internacionales. |
| **Sprint 3** | HU-05, HU-06, HU-07, HU-08 | Cajones de fermentación, recepción de cosecha en baba (con control de capacidad), monitoreo diario de fermentación (4–6 días, alertas 45–50°C, liberación de cajón), secado solar (~7% humedad) y pesaje Sección 1 (granos secos). |
| **Sprint 4** | HU-09, HU-10, HU-13 | Molienda y derivados Sección 2 (conservación de masa y descuento de stock), pedidos internacionales con bloqueo pesimista FIFO y cancelación con devolución de stock, y Packing List marítimo exclusivo para pedidos confirmados. |
| **Sprint 5** | HU-14, HU-15 | Balance integral de masas físicamente equilibrado y Dashboard gerencial con KPIs reales desde MySQL. |

---

## Ejecución Rápida

1. Verificar que el servicio MySQL esté activo y ejecutar `cacao_db.sql` (opcional si el esquema ya existe).
2. Copiar `cacaormpresa/src/main/resources/application.properties.example` a `application-local.properties` (o exportar `DB_PASSWORD` y `JWT_SECRET`).
3. Ejecutar:
```powershell
cd cacaormpresa
.\mvnw.cmd spring-boot:run
```
- API: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
