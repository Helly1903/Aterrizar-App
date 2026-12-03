# AGENTS.md — Aterrizar CO

## 1. Identidad y contexto del proyecto

Aterrizar CO es una aplicación Android de gestión de viajes y reservas turísticas.

Tecnologías utilizadas:
- Kotlin.
- Jetpack Compose.
- Material 3.
- Arquitectura MVVM.
- Room (SQLite).
- Kotlin Coroutines y Flow.
- Navigation Compose.
- KSP.

Paquete principal:

`com.example.aterrizar_app`

El objetivo es evolucionar la aplicación existente manteniendo su estabilidad, arquitectura, funcionalidades y coherencia visual.

**Regla fundamental:** el código fuente actual es la referencia principal. No asumas que el README representa exactamente la estructura implementada.

## 2. Estructura real del proyecto

La estructura principal que debes respetar es:

```text
app/src/main/java/com/example/aterrizar_app/
│
├── MainActivity.kt
│
├── Util/
│   ├── Cotizador.kt
│   └── Formato.kt
│
├── data/
│   ├── DestinosData.kt
│   │
│   ├── local/
│   │   ├── AterrizarDao.kt
│   │   ├── AterrizarDatabase.kt
│   │   ├── ChecklistItemEntity.kt
│   │   ├── FavoritoEntity.kt
│   │   ├── ReservaEntity.kt
│   │   └── repository/
│   │       └── AterrizarRepository.kt
│
├── model/
│   ├── Categoria.kt
│   ├── ChecklistItem.kt
│   ├── Cotizacion.kt
│   ├── Destino.kt
│   ├── Plan.kt
│   └── Reserva.kt
│
└── ui/
    ├── AterrizarApp.kt
    │
    ├── components/
    │
    ├── navigation/
    │   ├── AterrizarNavHost.kt
    │   ├── BarraInferior.kt
    │   └── Rutas.kt
    │
    ├── screens/
    │   ├── InicioScreen.kt
    │   ├── FavoritosScreen.kt
    │   ├── MisViajesScreen.kt
    │   ├── ReservarScreen.kt
    │   ├── EditarReservaScreen.kt
    │   └── DetalleViajeScreen.kt
    │
    ├── theme/
    │   ├── Color.kt
    │   ├── Theme.kt
    │   └── Type.kt
    │
    └── viewmodel/
        └── AterrizarViewModel.kt
```

La estructura es orientativa y corresponde a los archivos inspeccionados. Antes de crear o modificar archivos, verifica siempre su ubicación real.

**Importante sobre los paquetes:** la carpeta física `Util` utiliza el paquete Kotlin `com.example.aterrizar_app.util`. Asimismo, el Repository está físicamente en `data/local/repository/`, pero declara el paquete `com.example.aterrizar_app.data.repository`.

No cambies estas convenciones ni reorganices directorios por iniciativa propia.

## 3. Responsabilidades de las capas existentes

### 3.1 MainActivity.kt

Es el punto de entrada de la aplicación.

Actualmente:
- Extiende `ComponentActivity`.
- Configura Edge-to-Edge.
- Obtiene la instancia de `AterrizarDatabase`.
- Obtiene el DAO.
- Construye `AterrizarRepository`.
- Construye `AterrizarViewModelFactory`.
- Instancia el ViewModel mediante `viewModel(factory = factory)`.
- Aplica `AterrizarAppTheme`.
- Presenta `AterrizarApp`.

Reglas:
- Mantener MainActivity pequeño y enfocado.
- No introducir interfaces de usuario adicionales aquí.
- No trasladar lógica de negocio a MainActivity.
- No crear instancias duplicadas de la base de datos, Repository o ViewModel.
- No cambiar su mecanismo de inicialización sin una justificación técnica.

### 3.2 AterrizarApp.kt

Es el contenedor principal de la aplicación.

Actualmente:
- Crea el NavController.
- Identifica la ruta actual.
- Recoge favoritos y reservas mediante `collectAsState()`.
- Configura el Scaffold.
- Controla la visibilidad de la barra inferior.
- Conecta las acciones de la interfaz con las funciones del ViewModel.
- Integra AterrizarNavHost.

Debe seguir siendo el punto de integración entre el ViewModel y la navegación.

Evita introducir lógica de negocio en este archivo.

### 3.3 ViewModel

Archivo:

`ui/viewmodel/AterrizarViewModel.kt`

Actualmente contiene:
- `AterrizarViewModel`.
- `AterrizarViewModelFactory`.

El ViewModel:
- Recibe `AterrizarRepository` por constructor.
- Expone favoritos y reservas mediante `StateFlow`.
- Utiliza `stateIn` y `SharingStarted.WhileSubscribed(5_000)`.
- Ejecuta operaciones de escritura mediante `viewModelScope.launch`.
- Expone operaciones para favoritos, reservas y checklist.
- Expone el flujo de observación del checklist.

Reglas:
- Mantener las operaciones de datos fuera de las pantallas.
- Utilizar `viewModelScope` para las operaciones asíncronas correspondientes.
- No introducir operaciones bloqueantes en el hilo principal.
- No duplicar flujos de datos existentes.
- No cambiar la gestión de estados sin revisar cómo consume esos estados AterrizarApp.

La Factory permanece en el mismo archivo, salvo que exista una justificación y autorización para reorganizarla.

### 3.4 Repository

Archivo físico:

`data/local/repository/AterrizarRepository.kt`

Paquete:

`com.example.aterrizar_app.data.repository`

Responsabilidades:
- Comunicar el ViewModel con AterrizarDao.
- Transformar entidades Room en modelos de dominio.
- Transformar modelos en entidades para operaciones de escritura.
- Gestionar favoritos.
- Gestionar reservas.
- Gestionar elementos del checklist.
- Exponer flujos reactivos de datos.

El Repository también utiliza el catálogo estático `destinos` para reconstruir los objetos de dominio asociados a las reservas.

Reglas:
- No introducir consultas SQL directamente en las pantallas.
- No acceder directamente a Room desde los composables.
- No duplicar las operaciones que ya existen.
- Mantener el mapeo entre entidades y modelos en la capa de datos.
- Revisar el impacto sobre los datos persistidos antes de modificar los modelos.

### 3.5 DAO y Database

Archivos:
- `data/local/AterrizarDao.kt`
- `data/local/AterrizarDatabase.kt`

El DAO utiliza:
- `Flow` para observar favoritos, reservas y checklist.
- Funciones `suspend` para operaciones de consulta y escritura.
- Consultas SQL mediante anotaciones Room.

No reemplaces estas operaciones por acceso manual a SQLite ni por consultas desde la interfaz.

## 4. Base de datos Room: máxima precaución

La base de datos actual se denomina:

`aterrizar_database`

Versión documentada en el código:

`3`

Entidades:
- `FavoritoEntity`.
- `ReservaEntity`.
- `ChecklistItemEntity`.

Tablas:
- `favoritos`.
- `reservas`.
- `checklist_items`.

Relación:
- `ChecklistItemEntity` referencia `ReservaEntity`.
- La clave foránea utiliza `onDelete = ForeignKey.CASCADE`.
- Existe un índice sobre `reservaId`.

**Riesgo detectado en la implementación actual:**

El constructor de la base de datos contiene:

`.fallbackToDestructiveMigration(dropAllTables = true)`

Esta configuración puede provocar la eliminación de las tablas cuando se actualiza el esquema sin una migración compatible.

Por lo tanto:

1. Nunca incrementes la versión de Room automáticamente.
2. Nunca modifiques entidades sin inspeccionar primero el esquema actual.
3. Nunca introduzcas migraciones destructivas.
4. No elimines ni modifiques registros existentes por conveniencia.
5. Antes de cualquier cambio de esquema, presenta un análisis de impacto.
6. Propón una migración explícita que preserve los datos.
7. Solicita autorización antes de modificar la configuración de migraciones.
8. No consideres que `fallbackToDestructiveMigration` es una estrategia segura para futuras versiones.

La prioridad es preservar la información de favoritos, reservas y checklist.

## 5. Navegación

Archivos:
- `ui/navigation/AterrizarNavHost.kt`
- `ui/navigation/Rutas.kt`
- `ui/navigation/BarraInferior.kt`

Rutas existentes:

```kotlin
INICIO = "inicio"
FAVORITOS = "favoritos"
MIS_VIAJES = "mis_viajes"

RESERVAR = "reservar/{destinoId}"

EDITAR_RESERVA = "editar_reserva/{reservaId}"

DETALLE_VIAJE = "detalle_viaje/{reservaId}"
```

También existen funciones auxiliares para construir las rutas con sus identificadores.

La navegación inferior contiene:
- Inicio.
- Favoritos.
- Mis viajes.

La barra inferior se oculta en los formularios y en el detalle del viaje.

Reglas:
- No duplicar rutas.
- No cambiar nombres de rutas existentes sin autorización.
- Conservar los argumentos y sus tipos.
- Mantener la navegación centralizada en AterrizarNavHost.
- No implementar navegación directamente desde componentes que no sean responsables de ella.
- Revisar las llamadas existentes a `navigate()` y `popBackStack()` antes de modificar el flujo.

## 6. Pantallas y componentes

Las seis pantallas actuales son:

| Archivo | Responsabilidad |
|---|---|
| InicioScreen.kt | Catálogo, búsqueda y filtros de destinos |
| FavoritosScreen.kt | Visualización y gestión de favoritos |
| MisViajesScreen.kt | Reservas, estadísticas, búsqueda y filtros |
| ReservarScreen.kt | Formulario y cotización de una reserva |
| EditarReservaScreen.kt | Edición de reservas |
| DetalleViajeScreen.kt | Información de reserva y checklist |

Las pantallas reciben información y callbacks desde la navegación.

El estado visual local se gestiona en diferentes composables mediante herramientas como `remember` y `mutableStateOf`.

Reglas:
- Conservar la independencia de las pantallas.
- Mantener los composables enfocados en presentación e interacción.
- Reutilizar los componentes existentes cuando corresponda.
- No copiar y pegar componentes completos para crear variantes innecesarias.
- No introducir acceso a Room en las pantallas.
- No trasladar lógica de negocio compleja a composables.
- Conservar los parámetros y callbacks existentes cuando no sea necesario modificarlos.
- Mantener compatibilidad con las vistas previas de Compose cuando sea posible.

## 7. Componentes reutilizables

La carpeta `ui/components/` contiene componentes compartidos, entre ellos:

- Buscador.
- CategoriasRow y CategoriaChip.
- DestinoCard.
- ContadorViajeros.
- Header.
- EstadisticasViajesCard.
- EstadoVacio.
- ReservaCard.
- SelectorFechaViaje.
- FilaResumen.
- TituloSeccion.
- CamposTexto.

Antes de crear un componente visual nuevo, revisa si ya existe uno que pueda reutilizarse o extenderse.

Conserva el estilo visual de Aterrizar CO:
- Identidad gráfica actual.
- Paleta de colores.
- Tipografía.
- Formas y bordes.
- Espaciados.
- Estilo de tarjetas.
- Componentes Material 3.

No realices rediseños generales cuando el requerimiento solo solicite una funcionalidad puntual.

## 8. Modelos y utilidades

### Modelos

La carpeta `model/` contiene las estructuras de dominio:

- `Destino`.
- `Reserva`.
- `ChecklistItem`.
- `Cotizacion`.
- `Categoria`.
- `Plan`.

No confundas las entidades Room con los modelos de dominio.

### Utilidades

La carpeta física `Util/` contiene funciones del paquete `util`.

`Cotizador.kt`:
- Calcula el subtotal.
- Aplica el multiplicador del plan.
- Calcula el descuento del 10% desde cuatro viajeros.
- Calcula el total.

`Formato.kt`:
- Formatea precios.
- Normaliza textos eliminando tildes.
- Construye textos relacionados con el número de viajeros.

Reglas:
- Reutilizar estas funciones.
- No duplicar cálculos en las pantallas.
- No implementar una segunda versión del cotizador.
- Mantener los resultados coherentes con las reglas de negocio existentes.

## 9. Funcionalidades existentes que deben preservarse

Actualmente la aplicación implementa:

1. Catálogo de destinos turísticos.
2. Búsqueda por nombre y país.
3. Normalización de búsquedas sin tildes.
4. Filtros por categoría.
5. Favoritos persistentes.
6. Cotización de viajes.
7. Selección de fechas.
8. Gestión de adultos y niños.
9. Selección de planes.
10. Creación de reservas.
11. Consulta de reservas.
12. Edición de reservas.
13. Cancelación de reservas.
14. Estadísticas de viajes.
15. Checklist individual por reserva.
16. Persistencia local mediante Room.

Antes de desarrollar una funcionalidad nueva, comprueba si ya existe total o parcialmente.

No sustituyas funcionalidades existentes por implementaciones nuevas sin una justificación técnica.

## 10. Configuración y dependencias

La configuración actual se encuentra principalmente en:

- `settings.gradle.kts`
- `build.gradle.kts`
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`

Versiones identificadas en el repositorio inspeccionado:

| Tecnología | Configuración |
|---|---|
| Android Gradle Plugin | 9.4.1 |
| Kotlin | 2.0.21 |
| Compose BOM | 2026.02.01 |
| Navigation Compose | 2.10.2 |
| Room | 2.8.5 |
| KSP | 2.0.21-1.0.28 |
| Compile SDK | 37 |
| Target SDK | 36 |
| Min SDK | 24 |
| Compatibilidad Java | 11 |

Reglas:
- No actualizar versiones por iniciativa propia.
- No agregar dependencias sin justificar su necesidad.
- Utilizar el Version Catalog existente cuando se incorporen dependencias autorizadas.
- No modificar configuraciones Gradle ajenas al requerimiento.
- Antes de agregar una librería, comprobar si el proyecto ya dispone de una alternativa equivalente.

## 11. Procedimiento obligatorio para cada tarea

### Fase A. Análisis

Antes de escribir código:

1. Comprende exactamente el requerimiento.
2. Inspecciona los archivos relacionados.
3. Identifica las dependencias entre ellos.
4. Comprueba si existe una implementación parcial.
5. Determina qué capas deben intervenir.
6. Identifica los posibles efectos sobre funcionalidades existentes.

Presenta un plan breve que indique:
- Qué se va a implementar.
- Cómo se integrará con la arquitectura.
- Qué archivos se modificarán.
- Qué archivos nuevos serán necesarios.
- Qué riesgos existen.

No comiences una refactorización general cuando el requerimiento pueda resolverse mediante cambios localizados.

### Fase B. Implementación

1. Modifica únicamente los archivos necesarios.
2. Conserva las responsabilidades de cada capa.
3. Mantén las convenciones existentes.
4. Evita duplicaciones.
5. Conserva las funcionalidades actuales.
6. No cambies dependencias ni configuraciones sin necesidad.
7. No introduzcas cambios visuales no solicitados.
8. No elimines código sin autorización.

Si durante la implementación descubres que es necesario modificar elementos fuera del alcance inicial, detente y explica por qué.

### Fase C. Verificación

Después de implementar:

1. Revisa los cambios realizados.
2. Comprueba los imports y paquetes.
3. Comprueba que las rutas de navegación sigan siendo correctas.
4. Verifica las relaciones entre ViewModel, Repository y DAO.
5. Ejecuta la compilación cuando el entorno lo permita.
6. Ejecuta las pruebas pertinentes si existen.
7. Identifica posibles regresiones.
8. Informa cualquier error que no hayas podido resolver.

No afirmes que una compilación o prueba fue exitosa si no la ejecutaste.

### Fase D. Entrega

Al terminar, presenta:

- Resumen de la funcionalidad implementada.
- Archivos creados.
- Archivos modificados.
- Explicación de cómo funciona.
- Verificaciones ejecutadas y sus resultados.
- Instrucciones para probar desde Android Studio.
- Riesgos o limitaciones pendientes.

## 12. Flujo de trabajo local, Git y GitHub

El proyecto se desarrolla directamente sobre la carpeta local que el usuario tiene abierta en Android Studio. Codex Desktop y Android Studio deben trabajar sobre exactamente la misma carpeta del proyecto.

### Responsabilidades de Codex

- Analizar el código existente antes de realizar modificaciones.
- Implementar exclusivamente los cambios solicitados y autorizados por el usuario.
- Modificar directamente los archivos de la carpeta local del proyecto.
- Mantener la arquitectura, funcionalidades y convenciones existentes.
- Informar qué archivos modificó, qué cambios realizó y qué aspectos requieren validación.
- Revisar los cambios realizados y proporcionar un resumen claro de la implementación.
- No asumir que una modificación es correcta únicamente porque el código parece válido.

### Restricciones obligatorias de Git y GitHub

Codex debe limitarse a trabajar sobre los archivos locales del proyecto.

**No está autorizado a realizar por iniciativa propia ninguna de las siguientes acciones:**

- Ejecutar `git commit`.
- Ejecutar `git push`.
- Ejecutar `git merge`.
- Cambiar de rama mediante `git checkout` o `git switch`.
- Modificar, eliminar o crear ramas sin autorización expresa.
- Modificar directamente el repositorio remoto de GitHub.
- Publicar cambios o actualizar el historial remoto.
- Descartar cambios locales del usuario.
- Sobrescribir modificaciones existentes que no formen parte de la tarea autorizada.

El usuario es el único responsable de aprobar los cambios, realizar los commits y ejecutar los pushes desde Android Studio.

### Flujo obligatorio después de cada implementación

1. Codex analiza el requerimiento y los archivos involucrados.
2. Codex presenta un plan de implementación cuando la tarea lo amerite.
3. Codex realiza los cambios autorizados directamente en la carpeta local.
4. Codex informa los archivos modificados y explica los cambios realizados.
5. El usuario revisa el resultado desde Android Studio.
6. El usuario ejecuta la sincronización de Gradle, compilación y pruebas correspondientes.
7. Si encuentra errores o resultados no deseados, los comunica a Codex para su corrección.
8. Únicamente cuando el usuario esté satisfecho con la implementación, realizará manualmente el commit y posteriormente el push desde Android Studio.

### Regla fundamental

**Nunca considerar una tarea finalizada únicamente porque Codex haya terminado de modificar el código.** La implementación solo se considera aceptada cuando el usuario la haya revisado y validado satisfactoriamente desde Android Studio.

El control del historial de versiones y de la actualización del repositorio de GitHub pertenece exclusivamente al usuario.

## 13. Acciones que requieren autorización expresa

Solicita autorización antes de:

- Cambiar la arquitectura.
- Reorganizar paquetes o directorios.
- Eliminar archivos o funcionalidades.
- Modificar entidades Room o su esquema.
- Cambiar la versión de la base de datos.
- Modificar la estrategia de migraciones.
- Agregar dependencias importantes.
- Actualizar versiones de Kotlin, AGP o Compose.
- Cambiar rutas existentes.
- Realizar refactorizaciones amplias.
- Ejecutar operaciones destructivas.

## 14. Criterio general de desarrollo

La prioridad es mantener una aplicación real, estable y mantenible.

No busques resolver las tareas únicamente con la menor cantidad de líneas de código. Busca soluciones correctas, coherentes con la arquitectura, fáciles de mantener y que no comprometan las funcionalidades existentes.

Cuando existan varias alternativas, explica brevemente sus ventajas y desventajas y prioriza la que requiera menos cambios estructurales.

**No inventes archivos, clases, funciones, dependencias ni rutas. Inspecciona el código antes de utilizarlos.**