# Sabor Gourmet - Informe de proyecto

Resumen
-------
Este repositorio contiene una aplicación Spring Boot simple para la
administración de reservas de un restaurante (proyecto de curso). 

Proceso de creación y trabajo realizado
--------------------------------------
- Proyecto basado en Spring Boot con JPA (Hibernate), Spring Security y
  Thymeleaf como motor de plantillas.
- Estructura principal:
  - `model`: entidades JPA (`AppUser`, `Cliente`, `Mesa`, `Reserva`).
  - `repository`: repositorios Spring Data JPA.
  - `service`: lógica de negocio (`ReservaService`).
  - `controller`: controladores MVC para la UI.
  - `init`/`config`: inicializadores y configuración (seguridad, creación de admin).
  - `templates`: vistas Thymeleaf para la interfaz.

Cuentas de prueba (para revisar la aplicación)
---------------------------------------------
Se incluyen cuentas creadas automáticamente por el inicializador al
arrancar la aplicación:

- Administrador:
  - Usuario: `admin@demo.local`
  - Contraseña: `admin123`
  - Rol: `ROLE_ADMIN`

- Usuario de prueba:
  - Usuario: `user@demo.local`
  - Contraseña: `user123`
  - Rol: `ROLE_USER`

