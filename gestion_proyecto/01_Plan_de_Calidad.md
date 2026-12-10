# Unidad 2: Gestión de Calidad (Práctica 2 y 2.1)

**Nombre del Proyecto:** GTC - App Tienda de Conveniencia
**Descripción de la Solución:** Aplicación móvil Android conectada a una base de datos en la nube (Supabase) que permite a clientes registrar pedidos y generar facturas en PDF, y a los empleados gestionar el inventario y estado de los pedidos.

## 2.1 Gestión del proyecto mediante un plan de calidad.

Para asegurar un entorno de calidad en el desarrollo de la aplicación GTC, se han implementado las siguientes directrices basadas en métricas y estándares de Ingeniería de Software.

### Estándares y Enfoques
Para este proyecto se toman como referencia adaptaciones de los modelos de madurez:
* **MoProSoft (Modelo de Procesos de Software):** Aplicado en la fase de "Desarrollo y Mantenimiento de Software", manteniendo un control estricto sobre el código fuente y las bases de datos relacionales.
* **CMMI (Nivel 2 - Gestionado):** Se asegura la repetibilidad del proceso documentando las fases del ciclo de vida de la aplicación.

### Selección de Métricas e Indicadores (Práctica Unidad 2)

Se plantean 3 métricas fundamentales utilizadas para evaluar la calidad del software GTC:

#### Métrica 1: Densidad de Defectos (Calidad de Código)
* **Objetivo:** Medir la cantidad de errores o *bugs* encontrados por cada 1,000 líneas de código (KLOC) en la app Android.
* **Indicador:** 
  `Densidad = (Número total de defectos reportados) / (Tamaño del software en KLOC)`
* **Evaluación en el entorno:** Garantizar que las validaciones de UI (como los filtros de la dirección y el formato del teléfono a 10 dígitos) no presenten caídas inesperadas (Crashes) del sistema.

#### Métrica 2: Tiempo Medio de Resolución (Mantenibilidad)
* **Objetivo:** Evaluar la eficiencia del equipo para solventar caídas o fallas en la conexión con la base de datos Supabase.
* **Indicador:** 
  `MTTR (Mean Time to Repair) = Suma de tiempos de inactividad / Número de incidentes`
* **Evaluación en el entorno:** El uso del SDK oficial de Supabase con `Kotlinx.serialization` y el manejo de excepciones (`try/catch`) permite reducir el tiempo de resolución al arrojar mensajes claros en el Logcat.

#### Métrica 3: Nivel de Satisfacción del Usuario (Usabilidad y Fiabilidad)
* **Objetivo:** Medir la percepción del cliente final (Rol: CLIENT) al generar una compra y descargar su factura en formato PDF.
* **Indicador:** 
  Porcentaje de éxito en el "Flujo Feliz" (Registro -> Compra -> Descarga de Factura) sin requerir ayuda o abandono de la app.
* **Evaluación en el entorno:** Si el usuario no logra generar su PDF por no tener el RFC registrado, el sistema arroja mensajes proactivos en pantalla en lugar de fallar, aumentando la usabilidad del sistema.