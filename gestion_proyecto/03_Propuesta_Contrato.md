# Unidad 4: Presentación de la información (Práctica 4)

## Propuesta de Proyecto de Software

### Contrato Comercial de Desarrollo (Extracto Formal)

**CONTRATO DE PRESTACIÓN DE SERVICIOS DE DESARROLLO DE SOFTWARE QUE CELEBRAN POR UNA PARTE LA AGENCIA DESARROLLADORA Y POR OTRA "TIENDAS GTC", SUJETÁNDOSE A LAS SIGUIENTES CLÁUSULAS:**

#### PRIMERA: OBJETO DEL CONTRATO
La AGENCIA se obliga a desarrollar, diseñar e implementar para "TIENDAS GTC" una aplicación móvil para la plataforma Android, denominada "App_Tienda_Conveniencia", la cual incluirá:
* Módulo de Autenticación de Usuarios (Clientes y Empleados).
* Módulo de Catálogo e Inventario de Productos en tiempo real.
* Módulo de Carrito de Compras, Procesamiento de Pedidos y Devoluciones.
* Módulo de Facturación Electrónica mediante generación automática de archivos PDF en almacenamiento local.

#### SEGUNDA: HERRAMIENTAS Y TECNOLOGÍAS
La AGENCIA utilizará las siguientes herramientas (CASE y de Desarrollo) para cumplir con el alcance:
* **IDE:** Android Studio (Edición más reciente).
* **Lenguaje:** Kotlin 1.9+.
* **Base de Datos:** PostgreSQL administrado vía Supabase Cloud.
* **Manejo de Versiones:** Git y GitHub.
* **Generación de Artefactos Visuales:** Android Layout Inspector y herramientas CASE de modelado UML (Diagrama de Entidad-Relación y Casos de Uso).

#### TERCERA: CONDICIONES DE ENTREGA
La aplicación se considerará entregada una vez superada la "Prueba de Aceptación del Usuario" (UAT), donde el cliente valide que es posible iniciar sesión, hacer una compra y generar la factura PDF correctamente en su dispositivo. El código fuente pasará a ser propiedad intelectual del cliente.

#### CUARTA: SOPORTE TÉCNICO Y MANTENIMIENTO
Se incluye una póliza de mantenimiento correctivo de 3 meses para asegurar el funcionamiento de la base de datos Supabase en caso de interrupciones o cambios en las políticas de seguridad (Row Level Security).

---

*(Nota: Este reporte y el contrato conforman el entregable para la evaluación correspondiente a la Unidad 4 de la materia Gestión de Proyectos).*