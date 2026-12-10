# Unidad 3: Planificación del proyecto (Práctica 3)

## Reporte Técnico del Proyecto

### 1. Objetivo General
Diseñar e implementar una aplicación móvil bajo plataforma Android (Kotlin) para optimizar la gestión de ventas, control de inventarios, roles de usuarios (empleado/cliente) y generación de facturas en PDF para una Tienda de Conveniencia (GTC), apoyada por una base de datos distribuida en la nube (PostgreSQL en Supabase).

### 2. Tiempos (Cronograma Resumido)
* **Fase 1 (Semanas 1-2):** Levantamiento de Requerimientos y Diseño de Base de Datos relacional.
* **Fase 2 (Semanas 3-5):** Desarrollo de la Interfaz Gráfica (XML) e integración de flujos de navegación en Android Studio.
* **Fase 3 (Semanas 6-7):** Integración con la Nube (API REST Supabase, Kotlinx Serialization, Corrutinas).
* **Fase 4 (Semana 8):** Módulo de Facturación PDF y Pruebas QA (Calidad).

### 3. Costos (Estimación de Presupuesto Inicial)
| Concepto | Cantidad | Costo Unitario (MXN) | Total Estimado (MXN) |
|---|---|---|---|
| Licencias de Desarrollo | 1 | $0 (Open Source) | $0 |
| Infraestructura Cloud (Supabase Tier Libre/Pro) | 1 mes | $500.00 | $500.00 |
| Honorarios Desarrollo (Líder Proyecto / Desarrollador) | 1 | $35,000.00 | $35,000.00 |
| Dispositivos Físicos de Prueba (Tablets/Phones) | 1 | $5,000.00 | $5,000.00 |
| **Total Estimado** | | | **$40,500.00** |

### 4. Personal Requerido y Perfil de Puestos
1. **Líder de Proyecto / Scrum Master:**
   * **Perfil:** Ingeniero en Sistemas Computacionales o afín. Con conocimientos en metodologías ágiles.
   * **Descripción:** Encargado de coordinar tiempos, supervisar avances, gestión de riesgos y comunicación con el cliente (Stakeholders).
2. **Desarrollador Android (Frontend & Backend):**
   * **Perfil:** Dominio de Kotlin, Android SDK, Arquitectura MVVM o Singleton y librerías (Ktor, Supabase SDK).
   * **Descripción:** Encargado de codificar las reglas de negocio, los adaptadores (RecyclerView), el generador nativo de PDFs y consumir la base de datos REST.
3. **Administrador de Base de Datos (DBA):**
   * **Perfil:** Experto en PostgreSQL y seguridad Row Level Security (RLS).
   * **Descripción:** Modela y gestiona las tablas relacionales (`usuario`, `producto`, `venta`, `factura`).

### 5. Gestión de Riesgos
| Riesgo | Impacto | Probabilidad | Estrategia de Mitigación |
|---|---|---|---|
| Retraso en la entrega del módulo de PDFs | Alto | Media | Utilizar la API nativa de `android.graphics.pdf` en lugar de librerías de terceros (iText) que requieran licencias o curva de aprendizaje alta. |
| Inconsistencia de datos por pérdida de conexión | Muy Alto | Alta | Manejo de excepciones con `try/catch` y visualización de un Logcat/Toast claro. Operaciones transaccionales asíncronas con `Dispatchers.IO`. |
| Rechazo de usuarios a la nueva plataforma | Medio | Baja | Creación de interfaces limpias, intuitivas, con retroalimentación visual al instante (Material Design). |

### 6. Costo Beneficio y Viabilidad del Proyecto
* **Viabilidad Técnica:** Completamente viable. Se utilizan tecnologías vigentes, robustas y de alto rendimiento (Android Studio + Kotlin + Supabase).
* **Viabilidad Económica:** Alta. La inversión inicial se justifica por la reducción de mermas, el ahorro de tiempo en facturación manual y la eliminación de libretas de inventario.
* **Costo-Beneficio:** El sistema proporciona control total a los dueños y conveniencia a los clientes, incrementando las ventas y fidelidad. El Retorno de Inversión (ROI) está proyectado a 3 meses operativos.