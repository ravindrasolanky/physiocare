# Spring Boot JPA - N+1 Prevention, Fetch Strategies, Transaction Boundaries

## Overview

This skill defines JPA/Hibernate patterns for the PhysioCare Spring Boot 4.x application, focusing on N+1 query prevention, optimal fetch strategies, and proper transaction boundaries.

## Entity Design Principles

### Base Entity

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    // Getters/setters
}
```

### Patient Entity

```java
@Entity
@Table(name = "patients", indexes = {
    @Index(name = "idx_patient_uid", columnList = "patient_uid", unique = true),
    @Index(name = "idx_patient_clinic_status", columnList = "clinic_id, status"),
    @Index(name = "idx_patient_email_clinic", columnList = "email, clinic_id"),
    @Index(name = "idx_patient_phone_clinic", columnList = "phone, clinic_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Patient extends BaseEntity {

    @Column(name = "patient_uid", nullable = false, unique = true, length = 20)
    private String patientUid;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, length = 1)
    private String gender; // M, F

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "emergency_contact_name", length = 100)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone", length = 20)
    private String emergencyContactPhone;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "line1", column = @Column(name = "address_line1", length = 200)),
        @AttributeOverride(name = "line2", column = @Column(name = "address_line2", length = 200)),
        @AttributeOverride(name = "city", column = @Column(name = "address_city", length = 100)),
        @AttributeOverride(name = "state", column = @Column(name = "address_state", length = 100)),
        @AttributeOverride(name = "pincode", column = @Column(name = "address_pincode", length = 10)),
        @AttributeOverride(name = "country", column = @Column(name = "address_country", length = 100)),
        @AttributeOverride(name = "landmark", column = @Column(name = "address_landmark", length = 200)),
        @AttributeOverride(name = "latitude", column = @Column(name = "address_latitude", precision = 10, scale = 8)),
        @AttributeOverride(name = "longitude", column = @Column(name = "address_longitude", precision = 11, scale = 8))
    })
    private Address address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PatientStatus status;

    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_therapist_id")
    private Therapist assignedTherapist;

    @OneToMany(mappedBy = "patient", fetch = FetchType.LAZY)
    @BatchSize(size = 20)
    private List<Appointment> appointments = new ArrayList<>();

    @OneToMany(mappedBy = "patient", fetch = FetchType.LAZY)
    @BatchSize(size = 20)
    private List<PatientPackage> packages = new ArrayList<>();

    // Computed property (not persisted)
    @Transient
    public Integer getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }
}
```

## Fetch Strategies

### Default: LAZY for All Associations

```java
@ManyToOne(fetch = FetchType.LAZY)  // Default for @ManyToOne
@OneToMany(fetch = FetchType.LAZY)  // Default for @OneToMany
@ManyToMany(fetch = FetchType.LAZY) // Default for @ManyToMany
```

### EAGER Only for:
- `@Embedded` value types (Address)
- `@ElementCollection` of basic types (small, bounded)
- `@OneToOne` where the other side is mandatory

### @BatchSize for Collections

```java
@OneToMany(mappedBy = "patient", fetch = FetchType.LAZY)
@BatchSize(size = 20)
private List<Appointment> appointments = new ArrayList<>();
```

### Entity Graphs for Query-Time Fetching

```java
@Entity
@NamedEntityGraph(name = "Patient.withAppointments",
    attributeNodes = @NamedAttributeNode("appointments"))
@NamedEntityGraph(name = "Patient.withPackages",
    attributeNodes = @NamedAttributeNode("packages"))
@NamedEntityGraph(name = "Patient.withAll",
    attributeNodes = {
        @NamedAttributeNode("appointments"),
        @NamedAttributeNode("packages"),
        @NamedAttributeNode("assignedTherapist")
    })
public class Patient extends BaseEntity { ... }
```

Usage in Repository:

```java
@EntityGraph(value = "Patient.withAppointments", type = EntityGraph.EntityGraphType.FETCH)
Optional<Patient> findByPatientUid(String patientUid);

@EntityGraph(value = "Patient.withAll", type = EntityGraph.EntityGraphType.FETCH)
Optional<Patient> findByIdWithAll(Long id);
```

## N+1 Prevention Patterns

### 1. Use EntityGraph in Repository

```java
public interface PatientRepository extends JpaRepository<Patient, Long> {

    @EntityGraph(value = "Patient.withAppointments", type = EntityGraph.EntityGraphType.FETCH)
    Optional<Patient> findByPatientUid(String patientUid);

    @EntityGraph(value = "Patient.withAll", type = EntityGraph.EntityGraphType.FETCH)
    Page<Patient> findAllByClinicId(Long clinicId, Pageable pageable);
}
```

### 2. Use JOIN FETCH in @Query

```java
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("SELECT a FROM Appointment a " +
           "JOIN FETCH a.patient p " +
           "JOIN FETCH a.therapist t " +
           "WHERE a.clinicId = :clinicId AND a.startTime BETWEEN :start AND :end")
    List<Appointment> findByClinicAndDateRangeWithDetails(
            @Param("clinicId") Long clinicId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}
```

### 3. Use Projections (DTOs) Instead of Entities

```java
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("SELECT new com.physiocare.dto.AppointmentListItemDTO(" +
           "a.id, a.appointmentId, p.patientUid, p.fullName, t.fullName, " +
           "a.startTime, a.endTime, a.status, a.type) " +
           "FROM Appointment a " +
           "JOIN a.patient p " +
           "JOIN a.therapist t " +
           "WHERE a.clinicId = :clinicId")
    Page<AppointmentListItemDTO> findListItemsByClinicId(
            @Param("clinicId") Long clinicId, Pageable pageable);
}
```

### 4. Use @BatchSize on Collections

```java
@Entity
public class Patient {
    @OneToMany(mappedBy = "patient", fetch = FetchType.LAZY)
    @BatchSize(size = 20)  // Loads 20 patients' appointments in one query
    private List<Appointment> appointments;
}
```

### 5. Use @Subselect for Immutable Collections

```java
@Entity
@Subselect("SELECT * FROM v_patient_appointment_summary")
@Synchronize({"appointments"})
public class PatientAppointmentSummary {
    @Id private Long patientId;
    private Integer totalAppointments;
    private Integer completedAppointments;
    private LocalDateTime lastAppointmentAt;
}
```

## Transaction Boundaries

### Service Layer Transaction Management

```java
@Service
@RequiredArgsConstructor
@Transactional  // Class-level: all public methods transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final TherapistRepository therapistRepository;
    private final InvoiceService invoiceService;
    private final PatientPackageService packageService;

    @Transactional(readOnly = true)
    public Page<AppointmentListItemDTO> findAll(AppointmentFilterDTO filter, Pageable pageable) {
        return appointmentRepository.findAll(AppointmentSpecification.from(filter), pageable)
                .map(appointmentMapper::toListItemDTO);
    }

    @Transactional
    public AppointmentDTO create(AppointmentCreateDTO dto) {
        // Validation
        Patient patient = patientRepository.findById(dto.patientId())
                .orElseThrow(() -> new EntityNotFoundException("Patient", dto.patientId()));
        Therapist therapist = therapistRepository.findById(dto.therapistId())
                .orElseThrow(() -> new EntityNotFoundException("Therapist", dto.therapistId()));

        // Business logic
        Appointment appointment = appointmentMapper.toEntity(dto);
        appointment.setAppointmentId(AppointmentIdGenerator.generate());
        appointment.setStatus(AppointmentStatus.SCHEDULED);

        Appointment saved = appointmentRepository.save(appointment);

        // Cascade: Create invoice if per-session
        if (dto.billingMode() == BillingMode.PER_SESSION) {
            invoiceService.createForAppointment(saved);
        }

        return appointmentMapper.toDTO(saved);
    }

    @Transactional
    public AppointmentDTO completeSession(Long appointmentId, SessionCompletionDTO dto) {
        // Pessimistic lock for package deduction
        Appointment appointment = appointmentRepository.findByIdWithLock(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment", appointmentId));

        // Validate state transition
        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new BusinessRuleViolationException("INVALID_STATE",
                    "Can only complete IN_PROGRESS appointments");
        }

        // Update appointment
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setVasScore(dto.vasScore());
        appointment.setNotes(dto.notes());
        appointment.setModalities(dto.modalities());
        appointment.setExercisesDone(dto.exercisesDone());

        // Handle billing
        if (appointment.getBillingMode() == BillingMode.PACKAGE_DEDUCTION) {
            packageService.deductSession(appointment.getPatientPackageId());
        } else {
            invoiceService.finalizeForAppointment(appointment);
        }

        return appointmentMapper.toDTO(appointment);
    }
}
```

### Read-Only Transactions

```java
@Transactional(readOnly = true)
public Page<PatientListItemDTO> findAll(PatientFilterDTO filter, Pageable pageable) {
    return patientRepository.findAll(PatientSpecification.from(filter), pageable)
            .map(patientMapper::toListItemDTO);
}
```

### Required Transactions for Write Operations

```java
@Transactional
public PatientDTO create(PatientCreateDTO dto) { ... }

@Transactional
public PatientDTO update(Long id, PatientUpdateDTO dto) { ... }

@Transactional
public void delete(Long id) { ... }
```

### Transaction Propagation

```java
@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PatientPackageRepository packageRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public InvoiceDTO createForAppointment(Appointment appointment) { ... }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendInvoiceNotification(Long invoiceId) { ... }
}
```

## Pessimistic Locking for Package Deduction

```java
public interface PatientPackageRepository extends JpaRepository<PatientPackage, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pp FROM PatientPackage pp WHERE pp.id = :id")
    Optional<PatientPackage> findByIdWithLock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pp FROM PatientPackage pp WHERE pp.patientId = :patientId AND pp.status = 'ACTIVE' ORDER BY pp.createdAt ASC")
    Optional<PatientPackage> findActiveByPatientIdWithLock(@Param("patientId") Long patientId);
}

@Service
@RequiredArgsConstructor
@Transactional
public class PatientPackageService {

    private final PatientPackageRepository packageRepository;

    public void deductSession(Long packageId) {
        PatientPackage pkg = packageRepository.findByIdWithLock(packageId)
                .orElseThrow(() -> new EntityNotFoundException("PatientPackage", packageId));

        if (pkg.getRemainingSessions() <= 0) {
            throw new PackageExhaustedException(packageId, "No remaining sessions in package");
        }

        pkg.setRemainingSessions(pkg.getRemainingSessions() - 1);
        pkg.setUsedSessions(pkg.getUsedSessions() + 1);

        if (pkg.getRemainingSessions() == 0) {
            pkg.setStatus(PackageStatus.EXHAUSTED);
        }

        packageRepository.save(pkg);
    }
}
```

## Optimistic Locking

```java
@Entity
public class Patient extends BaseEntity {
    @Version
    private Long version;  // Auto-managed by JPA
}
```

Handle in controller:

```java
@PutMapping("/{id}")
@PreAuthorize("hasAuthority('PATIENT_UPDATE')")
public ResponseEntity<PatientDTO> update(
        @PathVariable Long id,
        @Valid @RequestBody PatientUpdateDTO dto) {
    try {
        return ResponseEntity.ok(patientService.update(id, dto));
    } catch (OptimisticLockingFailureException ex) {
        throw new ConflictException("Patient was modified by another user. Please refresh and try again.");
    }
}
```

## Query Optimization

### Specifications for Dynamic Queries

```java
public class PatientSpecification {

    public static Specification<Patient> from(PatientFilterDTO filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.search() != null) {
                String pattern = "%" + filter.search().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("fullName")), pattern),
                    cb.like(cb.lower(root.get("patientUid")), pattern),
                    cb.like(root.get("phone"), "%" + filter.search() + "%")
                ));
            }

            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }

            if (filter.clinicId() != null) {
                predicates.add(cb.equal(root.get("clinicId"), filter.clinicId()));
            }

            if (filter.dateOfBirthFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dateOfBirth"), filter.dateOfBirthFrom()));
            }

            if (filter.dateOfBirthTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dateOfBirth"), filter.dateOfBirthTo()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
```

### Database-Independent Queries

```java
// Use JPQL, not native SQL
@Query("SELECT p FROM Patient p WHERE p.clinicId = :clinicId AND p.status = :status")
Page<Patient> findByClinicAndStatus(@Param("clinicId") Long clinicId, @Param("status") PatientStatus status, Pageable pageable);

// For native queries, use ANSI SQL
@Query(value = "SELECT * FROM patients WHERE clinic_id = ?1 AND status = ?2", nativeQuery = true)
Page<Patient> findByClinicAndStatusNative(Long clinicId, PatientStatus status, Pageable pageable);
```

### Pagination with Index Hints (MySQL)

```java
@Query(value = "SELECT * FROM patients USE INDEX (idx_patient_clinic_status) WHERE clinic_id = ?1 AND status = ?2", 
       countQuery = "SELECT COUNT(*) FROM patients WHERE clinic_id = ?1 AND status = ?2",
       nativeQuery = true)
Page<Patient> findByClinicAndStatusOptimized(Long clinicId, PatientStatus status, Pageable pageable);
```

## Hibernate Configuration

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate  # Never create/update in production
    properties:
      hibernate:
        format_sql: true
        use_sql_comments: true
        jdbc:
          batch_size: 20
          fetch_size: 50
        order_inserts: true
        order_updates: true
        batch_versioned_data: true
    open-in-view: false  # Critical for REST APIs
```

## Connection Pool (HikariCP)

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      idle-timeout: 300000
      max-lifetime: 1200000
      connection-timeout: 20000
      leak-detection-threshold: 60000
```

## Common Anti-Patterns to Avoid

| Anti-Pattern | Solution |
|--------------|----------|
| `fetch = FetchType.EAGER` on collections | Use `@BatchSize` + `EntityGraph` |
| `@Transactional` on controllers | Move to service layer |
| Long-running transactions | Keep transactions short, read-only for queries |
| N+1 in loops | Use projections, `JOIN FETCH`, or `EntityGraph` |
| Missing indexes | Add `@Index` on foreign keys, filter columns |
| `open-in-view: true` | Disable, use projections/DTOs |
| Native SQL for simple queries | Use JPQL/Specifications |
| No version field | Add `@Version` for optimistic locking |

## Monitoring Queries

```yaml
logging:
  level:
    org.hibernate.SQL: DEBUG
    org.hibernate.type.descriptor.sql.BasicBinder: TRACE
    org.hibernate.stat: DEBUG
```

```java
@Configuration
public class HibernateStatsConfig {

    @Bean
    public SessionFactoryCustomizer sessionFactoryCustomizer() {
        return sf -> sf.getSessionFactoryOptions()
                .setStatisticsEnabled(true);
    }
}
```

## Testing JPA

```java
@DataJpaTest
@Testcontainers
class PatientRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PatientRepository patientRepository;

    @Test
    void findByPatientUid_loadsAppointmentsWithEntityGraph() {
        Patient patient = createPatient();
        createAppointments(patient, 3);
        entityManager.flush();

        // Clear to force fresh load
        entityManager.clear();

        // This should use EntityGraph and avoid N+1
        Patient loaded = patientRepository.findByPatientUid(patient.getPatientUid()).orElseThrow();

        // Access collection - should not trigger additional queries
        assertThat(loaded.getAppointments()).hasSize(3);
    }
}
```
