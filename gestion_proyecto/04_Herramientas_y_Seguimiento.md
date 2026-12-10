# Unidad 5: Supervisión y Revisión del proyecto (Práctica 5 y 2.2)

## Administración, Seguimiento y Control de Cambios

Para la correcta administración del proyecto **GTC - Tienda de Conveniencia**, se hizo uso de herramientas y políticas de comunicación para garantizar la mejora continua y trazabilidad del código.

### 1. Herramientas de Administración de Tareas
Se ha implementado el uso de metodologías ágiles apoyándose en **Tableros Kanban** (por ejemplo, Jira, Trello o GitHub Projects). Esta práctica permite:
* Evitar cuellos de botella mediante columnas de seguimiento (To Do, In Progress, Review, Done).
* Promover la comunicación interdisciplinar.

**Resumen del Flujo de Trabajo:**
1. El líder de proyecto levanta el ticket: *"Crear el módulo de facturación PDF".*
2. El desarrollador Android lo toma (In Progress).
3. Se revisan los "Commit Logs" en el control de versiones.

### 2. Control de Versiones y Artefactos (Práctica 2.2)
Para cumplir con el rubro de utilizar una **"herramienta automática para controlar los cambios de los artefactos generados"**, el proyecto GTC se gestionó internamente utilizando **Git** como sistema de control de versiones y **GitHub / GitLab** como repositorio en la nube.

**Evidencia de Políticas de Seguimiento:**
* **Commits Semánticos:** Todo avance y retroceso en el código está documentado mediante los registros históricos de Git. 
* Ejemplos del uso del control de cambios en este proyecto:
  * `Migrar Base de Datos local (SQL Server JDBC) a Supabase (PostgreSQL REST)`
  * `Anotar Data Classes con @Serializable para Ktor`
  * `Ignorar campo List<DetalleVenta> en BD utilizando @Transient`
  * `Implementación de Generador Nativo de PDF (Factura)`

### 3. Conclusión Final y Cierre del Proyecto
Al finalizar el proyecto, se corrobora que la aplicación es funcional, segura, y logra interconectar dispositivos móviles a una única fuente de verdad en la nube (Supabase), permitiendo operaciones críticas como compras, actualización de stock en tiempo real y facturación automatizada. El proyecto cumple con la planificación técnica propuesta en la **Unidad 3**, en tiempo y con base en estándares de calidad (**Unidad 2**).