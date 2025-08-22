package rs.in.staleks.template.iguana.adapters.persistence.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import rs.in.staleks.template.iguana.adapters.persistence.management.adapter.UserPersistenceAdapter;
import rs.in.staleks.template.iguana.adapters.persistence.management.repository.JpaUserRepository;
import rs.in.staleks.template.iguana.service.management.UserPersistencePort;

@Configuration
@EnableTransactionManagement
@EntityScan(basePackages = "rs.in.staleks.template.iguana.adapters.persistence.management.model")
@EnableJpaRepositories(basePackages = "rs.in.staleks.template.iguana.adapters.persistence.management.repository")
public class PersistenceConfig {

    /**
     * LEARN: SpringFramework 7.x
     * No need to use HibernateExceptionTranslator anymore. It will be handled more gracefully now.
     */
//    @Bean
//    public PersistenceExceptionTranslationPostProcessor exceptionTranslationPostProcessor() {
//        return new PersistenceExceptionTranslationPostProcessor();
//    }

    @Bean
    UserPersistencePort userPersistencePort(final JpaUserRepository jpaUserRepository) {
        return new UserPersistenceAdapter(jpaUserRepository);
    }

}
