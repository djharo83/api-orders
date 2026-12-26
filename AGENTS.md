# AGENTS.md

## Resumen del proyecto

- API REST Spring Boot para gestionar pedidos; el paquete raíz es `com.djharo.api.order`.
- Base de datos local de pedidos mediante JPA/MySQL y servicios REST para consultar y actualizar productos del microservicio `api-informatica`.
- Versión declarada: Spring Boot `4.2.0`, Java `25`, Lombok `@RequiredArgsConstructor`, MapStruct `1.6.3` y Springdoc `2.8.5`.
- Punto de entrada: `src/main/java/com/djharo/api/order/ApiPedidosApplication.java`.

## Arquitectura y flujo

- `OrderController` expone CRUD en `/orders` y delega en `OrderService`.
- `OrderServiceImpl` contiene la lógica de aplicación y usa `OrderEntityRepository`, `OrderMapper` y `ProductRest`.
- `OrderEntityRepository` amplía `JpaRepository<OrderEntity, Integer>`.
- `OrderMapper` convierte entre `OrderEntity` y `OrderDto`; conserva nulos con `NullValuePropertyMappingStrategy.IGNORE`.
- Los campos calculados o generados no deben aceptarse desde el cliente: `id`, `precioTotal`, `fechaCreacion` y `fechaActualizacion` son `READ_ONLY` en `OrderDto` y se ignoran en MapStruct.
- En `saveOrder`, el flujo es: consultar producto, validar stock, descontar stock, calcular `precioTotal` y guardar el pedido.
- La reserva de stock usa una compensación Saga básica: si falla el guardado del pedido, `ProductRestImpl` llama de nuevo al servicio remoto con la cantidad positiva para restaurar el stock.
- No reutilizar `productId` o recalcular precios dentro de `updateEntityFromDto`: el mapper ignora `productId`, `precioTotal`, `id` y las fechas para evitar alterar datos calculados de un pedido existente.

## Integración externa

- `RestClientConfig` crea el cliente con base `http://localhost:9090/api/productos`.
- Los endpoints remotos usados son:
  - `GET /{id}` para obtener el producto.
  - `PATCH /{id}/update-stock?quantity={cantidad}` para actualizar el stock.
- Mantener las traducciones HTTP de `ProductRestImpl`: producto inexistente -> `404`, errores 5xx remotos -> `502`/`BAD_GATEWAY`.
- La tabla JPA local se llama `pedidos` y se define en `OrderEntity`.

## Convenciones del código

- Usar Lombok para constructor y acceso: `@RequiredArgsConstructor`, `@Getter`, `@Setter`, `@Slf4j`.
- Las operaciones de lectura llevan `@Transactional(readOnly = true)` en `OrderServiceImpl`; `saveOrder`, `updateOrder` y `deleteOrder` sobrescriben explícitamente la transacción con `@Transactional`.
- Validar entradas de `OrderDto` con Jakarta Validation (`@NotNull`, `@Positive`, `@Min`) y `@Valid` en los métodos POST/PUT del controlador.
- Las respuestas HTTP deben seguir el patrón actual: creación `201`, actualización/listado `200`, eliminación `204` o `404`, búsqueda ausente `404`.
- Las fechas se generan en `@PrePersist` y `@PreUpdate` de `OrderEntity`; no fijarlas desde el DTO salvo `fechaPedido`, que usa la fecha actual si no se informa.

## Construcción y ejecución

- Ejecutar el wrapper Maven desde la raíz:
  - Compilar/tests: `./mvnw test`
  - Ejecutar: `./mvnw spring-boot:run`
  - Empaquetar: `./mvnw package`
- Requiere Java 25 disponible en el entorno y un servidor MySQL configurado en las propiedades de Spring para que JPA pueda arrancar.
- `src/main/resources/application.yaml` solo define `spring.application.name=api-pedidos`; no contiene actualmente la URL, credenciales ni puerto de MySQL.
- Swagger/OpenAPI se configura en `SwaggerConfig`; ejecutar la aplicación y consultar la interfaz Swagger local estándar (`/swagger-ui.html` o `/swagger-ui/index.html`).

## Pruebas

- Las clases `ProductControllerTest` y `ProductServiceImplTest` están completas solo como código comentado y no forman parte de la suite ejecutable actual.
- Las dependencias de test incluyen JUnit/Mockito, MockMvc y JsonPath; al reactivar o añadir pruebas seguir las clases comentadas y mockear `OrderService` o `OrderEntityRepository`/`OrderMapper` según la capa.
- Antes de cerrar cambios de integración, verificar también el servicio remoto en `http://localhost:9090/api/productos` y el comportamiento de stock, además de `./mvnw test`.

## Archivos clave

- `pom.xml`: versiones, dependencias y procesadores de Lombok/MapStruct.
- `src/main/java/com/djharo/api/order/controller/OrderController.java`: contrato REST.
- `src/main/java/com/djharo/api/order/service/impl/OrderServiceImpl.java`: reglas de stock y persistencia.
- `src/main/java/com/djharo/api/order/rest/impl/ProductRestImpl.java`: adaptación al microservicio de productos.
- `src/main/java/com/djharo/api/order/entities/OrderEntity.java`: modelo JPA y auditoría automática.
- `src/main/java/com/djharo/api/order/model/OrderDto.java`: contrato JSON y validaciones.
- `src/main/java/com/djharo/api/order/mapper/OrderMapper.java`: mapeos y campos protegidos.
- `NOTAS.md`: notas históricas del proyecto; parte de su contenido menciona el proyecto/producto anterior (`ProductEntity`, Docker y API informática) y puede estar desactualizado respecto al código actual.

