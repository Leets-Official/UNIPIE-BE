package com.unipie.archfixture.repository;

import com.unipie.archfixture.entity.EntityFixtures.ValidEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public final class RepositoryFixtures {
    public interface SampleRepository extends JpaRepository<ValidEntity, Long> {
        interface SummaryProjection {
            long getId();
        }
    }

    public interface SampleStore extends JpaRepository<ValidEntity, Long> {}
}
