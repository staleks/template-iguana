# Don't use Hibernate Translation anymore

Main Migration Strategy:

Replace with Spring Data JPA - The most recommended approach. Spring Data automatically handles exception translation.
Use @PersistenceExceptionTranslation - For custom repositories that need JPA but can't use Spring Data.
Remove manual exception handling - Let Spring's automatic translation handle the conversion from Hibernate exceptions to Spring's DataAccessException hierarchy.

Key Benefits:

Cleaner code - No more try-catch blocks for exception translation
Automatic handling - Spring Boot auto-configuration takes care of exception translation
Consistent exceptions - All database exceptions follow Spring's exception hierarchy
Better testability - Predictable exception types make testing easier

Next Steps:

Start with repositories that can be converted to Spring Data JPA interfaces
For complex custom repositories, add @PersistenceExceptionTranslation annotation
Update your service layer to handle Spring's translated exceptions
Implement a global exception handler for consistent error responses
Update your tests to expect the new exception types

## Examples

# Spring Boot 3.x Exception Handling Refactoring Guide

## 1. Remove Old HibernateExceptionTranslator Configuration

### Before (Old Approach)
```java
@Configuration
public class PersistenceConfig {
    
    @Bean
    public HibernateExceptionTranslator hibernateExceptionTranslator() {
        return new HibernateExceptionTranslator();
    }
    
    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory() {
        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        // ... other configuration
        factory.setPersistenceExceptionTranslator(hibernateExceptionTranslator());
        return factory;
    }
}
```

### After (Modern Approach)
```java
@Configuration
@EnableJpaRepositories(basePackages = "com.yourcompany.repository")
public class PersistenceConfig {
    
    // No need for explicit HibernateExceptionTranslator
    // Spring Boot auto-configuration handles this
    
    @Bean
    public PersistenceExceptionTranslationPostProcessor exceptionTranslationPostProcessor() {
        return new PersistenceExceptionTranslationPostProcessor();
    }
}
```

## 2. Refactor Repository Layer

### Before (Manual Exception Translation)
```java
@Repository
public class UserRepositoryImpl {
    
    @Autowired
    private SessionFactory sessionFactory;
    
    @Autowired
    private HibernateExceptionTranslator exceptionTranslator;
    
    public User findById(Long id) {
        try {
            Session session = sessionFactory.getCurrentSession();
            return session.get(User.class, id);
        } catch (HibernateException ex) {
            throw exceptionTranslator.translateExceptionIfPossible(ex);
        }
    }
    
    public void save(User user) {
        try {
            Session session = sessionFactory.getCurrentSession();
            session.saveOrUpdate(user);
        } catch (HibernateException ex) {
            throw exceptionTranslator.translateExceptionIfPossible(ex);
        }
    }
}
```

### After (Spring Data JPA - Recommended)
```java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    // Spring Data automatically handles exception translation
    Optional<User> findByEmail(String email);
    
    List<User> findByAgeGreaterThan(Integer age);
    
    @Query("SELECT u FROM User u WHERE u.name LIKE %:name%")
    List<User> findByNameContaining(@Param("name") String name);
}
```

### After (Custom Repository with JPA)
```java
@Repository
@PersistenceExceptionTranslation  // This annotation enables automatic exception translation
public class UserRepositoryImpl {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    public User findById(Long id) {
        // No try-catch needed - Spring handles exception translation
        return entityManager.find(User.class, id);
    }
    
    public void save(User user) {
        // No try-catch needed - Spring handles exception translation
        entityManager.persist(user);
    }
    
    public List<User> findByCustomCriteria(String criteria) {
        TypedQuery<User> query = entityManager.createQuery(
            "SELECT u FROM User u WHERE u.customField = :criteria", User.class);
        query.setParameter("criteria", criteria);
        return query.getResultList();
    }
}
```

## 3. Service Layer Exception Handling

### Before (Catching Low-Level Exceptions)
```java
@Service
@Transactional
public class UserService {
    
    @Autowired
    private UserRepositoryImpl userRepository;
    
    public User createUser(User user) {
        try {
            return userRepository.save(user);
        } catch (ConstraintViolationException ex) {
            throw new UserAlreadyExistsException("User already exists", ex);
        } catch (DataIntegrityViolationException ex) {
            throw new DataValidationException("Invalid user data", ex);
        }
    }
}
```

### After (Clean Exception Handling)
```java
@Service
@Transactional
public class UserService {
    
    @Autowired
    private UserRepository userRepository;  // Using Spring Data JPA repository
    
    public User createUser(User user) {
        // Spring Data JPA automatically translates Hibernate exceptions to Spring's DataAccessException hierarchy
        try {
            return userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            // Handle Spring's translated exceptions
            if (ex.getCause() instanceof ConstraintViolationException) {
                throw new UserAlreadyExistsException("User already exists", ex);
            }
            throw new DataValidationException("Invalid user data", ex);
        }
    }
    
    public User findUser(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
    }
}
```

## 4. Global Exception Handler

### Modern Exception Handler
```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        logger.error("Data integrity violation: ", ex);
        return new ErrorResponse("CONFLICT", "Data integrity violation occurred");
    }
    
    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleDataAccessException(DataAccessException ex) {
        logger.error("Data access error: ", ex);
        return new ErrorResponse("DATA_ACCESS_ERROR", "Database operation failed");
    }
    
    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleUserNotFound(UserNotFoundException ex) {
        return new ErrorResponse("NOT_FOUND", ex.getMessage());
    }
    
    @ExceptionHandler(UserAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleUserAlreadyExists(UserAlreadyExistsException ex) {
        return new ErrorResponse("CONFLICT", ex.getMessage());
    }
}
```

## 5. Custom Exception Classes

```java
// Base exception for business logic
public abstract class BusinessException extends RuntimeException {
    protected BusinessException(String message) {
        super(message);
    }
    
    protected BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}

// Specific exceptions
public class UserNotFoundException extends BusinessException {
    public UserNotFoundException(String message) {
        super(message);
    }
}

public class UserAlreadyExistsException extends BusinessException {
    public UserAlreadyExistsException(String message, Throwable cause) {
        super(message, cause);
    }
}

public class DataValidationException extends BusinessException {
    public DataValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

## 6. Application Properties Configuration

```properties
# Enable detailed error messages in development
server.error.include-message=always
server.error.include-binding-errors=always
server.error.include-stacktrace=on_param
server.error.include-exception=false

# JPA/Hibernate configuration
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.jdbc.batch_size=20
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
spring.jpa.properties.hibernate.jdbc.batch_versioned_data=true

# Connection pool configuration
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=20000
spring.datasource.hikari.idle-timeout=300000
```

## 7. Testing Exception Handling

```java
@SpringBootTest
@Transactional
class UserServiceTest {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private UserRepository userRepository;
    
    @Test
    void shouldThrowUserAlreadyExistsException_whenCreatingDuplicateUser() {
        // Given
        User user1 = new User("john@example.com", "John Doe");
        User user2 = new User("john@example.com", "John Smith");
        
        userService.createUser(user1);
        
        // When & Then
        assertThatThrownBy(() -> userService.createUser(user2))
            .isInstanceOf(UserAlreadyExistsException.class)
            .hasMessageContaining("User already exists");
    }
    
    @Test
    void shouldThrowUserNotFoundException_whenUserNotFound() {
        // When & Then
        assertThatThrownBy(() -> userService.findUser(999L))
            .isInstanceOf(UserNotFoundException.class)
            .hasMessageContaining("User not found with id: 999");
    }
}
```

## 8. Migration Checklist

- [ ] Remove `HibernateExceptionTranslator` bean definitions
- [ ] Replace manual exception translation with `@PersistenceExceptionTranslation`
- [ ] Migrate to Spring Data JPA repositories where possible
- [ ] Update service layer to handle Spring's translated exceptions
- [ ] Implement global exception handler
- [ ] Create custom business exceptions
- [ ] Update unit tests to test new exception handling
- [ ] Update integration tests
- [ ] Remove unused Hibernate exception imports
- [ ] Update documentation

## Benefits of This Approach

1. **Cleaner Code**: No more manual exception translation boilerplate
2. **Consistency**: All data access exceptions follow Spring's exception hierarchy
3. **Maintainability**: Centralized exception handling through `@RestControllerAdvice`
4. **Testability**: Easier to test with predictable exception types
5. **Future-Proof**: Ready for Spring Boot 4.x migration
6. **Performance**: Reduced overhead from manual exception translation

This modern approach aligns with Spring Boot's philosophy of convention over configuration and will make your eventual migration to Spring Boot 4.x much smoother.