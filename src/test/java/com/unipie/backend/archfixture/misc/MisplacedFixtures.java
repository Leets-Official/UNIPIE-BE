package com.unipie.backend.archfixture.misc;

import com.unipie.backend.archfixture.entity.EntityFixtures.ValidEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

public final class MisplacedFixtures {
    @RestController
    public static class MisplacedController {}

    @Service
    public static class MisplacedService {}

    public interface MisplacedRepository extends JpaRepository<ValidEntity, Long> {}

    @Entity
    @Table(name = "misplaced_entities")
    public static class MisplacedEntity {
        @Id
        private Long id;

        protected MisplacedEntity() {}

        public Long getId() {
            return id;
        }
    }
}
