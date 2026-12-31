# Guía de arquitectura de goa-support

## Responsabilidades arquitectónicas

Antes de editar, sigue la operación desde el consumidor hasta la persistencia. Identifica el microservicio dueño de la regla y reutiliza el caso de uso existente. Una regla debe tener una única implementación de referencia para todas las entradas. Angular presenta, recoge datos y puede anticipar errores. El servidor debe decidir y validar aunque se invoque directamente la API.

- **Resource y DTO** reciben la petición, aplican la seguridad HTTP, validan estructura y formato, convierten los datos y devuelven la respuesta. Delega el caso de uso. Mantén fuera de esta capa los cálculos, las decisiones de estado y la persistencia.
- **Service** coordina el caso de uso. Obtiene el actor y el estado vigente, comprueba los permisos sobre el recurso, invoca el modelo y coordina escrituras e integraciones. Si hay varios efectos, define cómo se manejan los fallos parciales y los reintentos.
- **Modelo de dominio** encapsula cálculos, valores de negocio predeterminados, invariantes y transiciones válidas. Sitúa las reglas entre varios objetos en una política o servicio de dominio cuando no pertenezcan a uno solo. Mantén las reglas puras independientes de HTTP, MongoDB y clientes externos.
- **Gateway o puerto de salida** expresa la operación que necesita el dominio en su propio vocabulario. El **adaptador** implementa consultas, persistencia, mapeos y llamadas externas. Puede ejecutar una escritura condicional para garantizar una regla definida por el dominio. Evita decidir la política en el repositorio, la entidad Mongo o el cliente remoto.

### Aplicación en goa-support

- Mantén los recursos HTTP en infrastructure.resources, los casos de uso en domain.services y los objetos de negocio en domain.model. Aplica la separación de responsabilidades a las integraciones existentes sin exigir reorganizar paquetes.
- Support gestiona el perfil de empresa, correo, almacenamiento y análisis. Aísla S3, Bedrock y los formatos de proveedor de las reglas. Un dato extraído es una propuesta para revisión. Billing decide el tratamiento contable y CRM o Engagement deciden la asociación documental.

## Comprobación antes de entregar

1. Comprueba que ninguna pantalla, DTO, plantilla o integración tenga que reproducir la regla. Reutiliza contratos compatibles. Justifica cualquier cambio de API o persistencia por una necesidad del caso de uso.
2. Para cambios de comportamiento, prueba la regla aislada y el caso de uso sin Angular. Cubre éxito, rechazo y límites relevantes. En actualizaciones, contrasta los datos recibidos con el estado guardado. Verifica que un rechazo no deje efectos indebidos.
3. Ejecuta las pruebas pertinentes del repositorio y revisa el diff. Informa de la capa responsable, la cobertura y las comprobaciones pendientes. Evita refactorizaciones o migraciones ajenas al encargo.
