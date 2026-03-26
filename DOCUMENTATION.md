# Documentación del Proyecto: Control Académico

## 1. Introducción
**Control Académico** es una aplicación móvil desarrollada en Kotlin diseñada para facilitar la gestión de asistencia, calificaciones y horarios en instituciones educativas. La aplicación utiliza un sistema de roles (Administrador, Profesor, Alumno) y se apoya en Firebase para la persistencia de datos y autenticación en tiempo real.

---

## 2. Arquitectura y Tecnologías
- **Lenguaje:** Kotlin.
- **Base de Datos:** Firebase Firestore (NoSQL).
- **Autenticación:** Firebase Authentication (Email/Password).
- **Escaneo/Generación de QR:** Biblioteca ZXing (journeyapps).
- **Diseño:** Material Design 3.
- **Almacenamiento Local:** SharedPreferences (para persistencia de sesión).

---

## 3. Interfaz de Usuario (UI/UX)
Se ha implementado un diseño moderno y minimalista con el color institucional **Naranja (#f47b20)**.

### Layouts Utilizados:
- **LinearLayout:** Utilizado para formularios y paneles principales por su capacidad de apilar elementos de forma vertical/horizontal con pesos (`weight`).
- **CoordinatorLayout:** Implementado en pantallas con inputs para permitir que los **Snackbars** no obstruyan la interfaz y se desplacen correctamente.
- **RelativeLayout:** Usado en cabeceras personalizadas para alinear títulos y botones de retroceso de forma independiente.
- **MaterialCardView:** Empleado en listas (RecyclerView) para dar profundidad y organización a la información de materias, notas y asistencias.

### Elementos de Diseño:
- **Bordes Redondeados:** Botones y campos de texto con un radio de `12dp`.
- **Inputs Modernos:** Uso de `TextInputLayout` con estilo *OutlinedBox* y toggle de visibilidad para contraseñas.

---

## 4. Estructura de la Aplicación (Módulos)

La aplicación se divide en **11 pantallas principales**:

1.  **Login:** Inicio de sesión con validación de credenciales y auto-login.
2.  **Registro:** Creación de cuentas (rol Alumno por defecto).
3.  **Panel Administrador:** Gestión global del sistema.
4.  **Gestionar Usuarios:** Cambio de roles entre Admin, Profesor y Alumno.
5.  **Gestionar Materias:** Creación de materias con selector de múltiples días y horas (TimePicker nativo).
6.  **Panel Profesor:** Acceso a herramientas de docencia.
7.  **Escanear QR:** Interfaz de cámara para pase de lista con selector de materia si hay duplicidad.
8.  **Asignar Calificaciones:** Listado de alumnos por materia para ingreso de notas (0-10).
9.  **Panel Alumno:** Acceso a servicios estudiantiles.
10. **Mi Código QR:** Generación de QR a pantalla completa con datos del alumno para asistencia.
11. **Horarios y Asistencias:** Vistas de consulta para alumnos y profesores (con opción de justificar faltas).

---

## 5. Gestión de Datos (Firebase Firestore)

Se realizan llamadas asíncronas para las siguientes colecciones:

- **Colección `users`:**
    - *Lectura/Escritura:* Registro de perfil y consulta de nombre/rol al iniciar sesión.
    - *Actualización:* El administrador modifica el campo `role`.

- **Colección `subjects`:**
    - *Escritura:* El administrador crea materias con arreglos de días y IDs de alumnos.
    - *Lectura:* Profesores y alumnos consultan sus horarios. Filtros mediante `whereEqualTo` y `whereArrayContains`.

- **Colección `attendance`:**
    - *Escritura:* El profesor registra la asistencia tras escanear el QR.
    - *Actualización:* El profesor cambia el estado a "Justificado".
    - *Lectura:* Alumnos consultan su historial de faltas/asistencias.

- **Colección `grades`:**
    - *Escritura (ID Compuesto):* Se usa `studentId_subjectId` como ID de documento para evitar duplicidad de notas y permitir actualizaciones.
    - *Lectura:* Los alumnos visualizan sus notas en tiempo real.

---

## 6. Funcionalidades Clave
- **Seguridad por Rol:** Cada usuario solo visualiza los botones y datos pertinentes a su permiso.
- **Pase de Lista QR:** Sistema dinámico que detecta si el alumno pertenece a la clase del profesor.
- **Future-Proof:** Los horarios se guardan de forma atómica (días, hora inicio, hora fin) para permitir futuras validaciones de traslapes.
