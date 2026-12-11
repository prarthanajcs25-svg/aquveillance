# Aquveillance Diagrams

GitHub renders the Mermaid blocks below automatically. To get an image for your report, paste a block into
https://mermaid.live and export PNG/SVG.

## 1. ER diagram (database)

```mermaid
erDiagram
    LAKE ||--o{ STATION : "has"
    STATION ||--o{ READING : "records"
    LAKE ||--o{ INCIDENT : "suffers"
    INCIDENT ||--o{ CLEANUP_TASK : "leads to"
    VOLUNTEER |o--o{ CLEANUP_TASK : "performs"
    VOLUNTEER |o--o| APP_USER : "linked to"
    APP_USER |o--o{ INCIDENT : "reports"
    APP_USER |o--o{ ACTIVITY_LOG : "performs"

    LAKE {
        int lake_id PK
        string name UK
        double area_acres
        string location
        string zone
        string body_type
    }
    STATION {
        int station_id PK
        int lake_id FK
        string station_name
    }
    READING {
        int reading_id PK
        int station_id FK
        datetime recorded_at
        double ph
        double dissolved_oxygen
        double bod
        double turbidity
        double tds
        double wqi
        string grade
    }
    INCIDENT {
        int incident_id PK
        int lake_id FK
        string incident_type
        string severity
        string description
        date reported_on
        boolean resolved
        int reported_by FK
    }
    APP_USER {
        int user_id PK
        string username UK
        string full_name
        string email
        string role
        string password_hash
        int volunteer_id FK
        boolean active
        datetime created_on
        datetime last_login
    }
    ACTIVITY_LOG {
        int log_id PK
        int user_id FK
        string username
        string action
        string details
        datetime logged_at
    }
    VOLUNTEER {
        int volunteer_id PK
        string name
        string phone UK
        string area
    }
    CLEANUP_TASK {
        int task_id PK
        int incident_id FK
        int volunteer_id FK
        string description
        string priority
        string status
        date assigned_on
        date due_date
        string notes
    }
```

## 2. Class diagram (model and services)

```mermaid
classDiagram
    class WaterBody {
        <<abstract>>
        -int id
        -String name
        -double areaAcres
        -static int objectsCreated
        +getBodyType()* String
        +getMonitoringIntervalDays()* int
    }
    class Lake
    class Pond
    WaterBody <|-- Lake
    WaterBody <|-- Pond

    class Parameter {
        <<abstract>>
        #double value
        +getStandard()* double
        +getIdeal()* double
        +isWithinLimit()* boolean
        +getRemedy()* String
        +getSubIndex() double
        +getWeight() double
    }
    Parameter <|-- PHParameter
    Parameter <|-- DissolvedOxygen
    Parameter <|-- BOD
    Parameter <|-- Turbidity
    Parameter <|-- TDS

    class Alertable {
        <<interface>>
        +getAlerts() List~String~
        +hasAlerts() boolean
    }
    class Reading {
        +validate()
        +toParameters() List~Parameter~
    }
    Alertable <|.. Reading
    Reading ..> Parameter : creates

    class QualityCalculator {
        <<interface>>
        +calculateWqi(List~Parameter~) double
        +gradeFor(double) QualityGrade
    }
    class WqiCalculator
    QualityCalculator <|.. WqiCalculator

    class ReadingService {
        +addReading(...) Reading
        -raiseIncidentIfCritical(Reading)
    }
    ReadingService --> QualityCalculator
    ReadingService --> ReadingDao

    class Repository~T,ID~ {
        <<interface>>
        +add(T) T
        +findById(ID) Optional~T~
        +findAll() List~T~
        +delete(ID) boolean
    }
    Repository <|.. LakeDao
    Repository <|.. StationDao
    Repository <|.. ReadingDao
    Repository <|.. IncidentDao
    Repository <|.. TaskDao
    Repository <|.. VolunteerDao

    class SensorSimulator
    class StationSensor
    Thread <|-- StationSensor
    SensorSimulator *-- StationSensor
    SensorSimulator --> ReadingService
```

## 3. Security classes

```mermaid
classDiagram
    class Role {
        <<enumeration>>
        ADMIN
        INSPECTOR
        VOLUNTEER
        CITIZEN
        +can(Permission) boolean
    }
    class Permission {
        <<enumeration>>
    }
    class User {
        -String passwordHash
        -Role role
        +can(Permission) boolean
    }
    class Session {
        <<static>>
        +start(User)
        +require(Permission)
    }
    class AuthService {
        +login(user, password) User
        +registerCitizen(...) User
        +createUser(...) User
        +changePassword(...)
    }
    class PasswordHasher {
        <<utility>>
        +hash(String) String
        +verify(String, String) boolean
    }
    class BaseView {
        <<abstract>>
        +getPermission()* Permission
        +isVisibleFor(User) boolean
        +build()* Node
    }
    Role --> Permission : owns a set of
    User --> Role
    AuthService --> UserDao
    AuthService --> PasswordHasher
    AuthService --> Session
    BaseView <|-- DashboardView
    BaseView <|-- UsersView
    BaseView <|-- MyTasksView
```

## 4. Exception hierarchy

```mermaid
classDiagram
    Exception <|-- AquveillanceException
    AquveillanceException <|-- InvalidReadingException
    AquveillanceException <|-- DataAccessException
    AquveillanceException <|-- LakeNotFoundException
    AquveillanceException <|-- AuthenticationException
    AquveillanceException <|-- AccessDeniedException
    AquveillanceException <|-- InvalidIncidentException
    DataAccessException <|-- DuplicateEntryException
```

## 5. Architecture (layers)

```mermaid
flowchart LR
    UI["JavaFX screens (ui)"] --> S["Services (service)"]
    S --> D["DAOs (dao)"]
    D --> J["JDBC"] --> DB[("MySQL: aquveillance")]
    S --> M["Model (model)"]
    D --> M
```
