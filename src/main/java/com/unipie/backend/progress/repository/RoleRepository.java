package com.unipie.backend.progress.repository;

import com.unipie.backend.progress.entity.Role;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
    interface Deadline {
        long getRoleId();

        String getTitle();

        LocalDate getDueDate();
    }

    List<Deadline> findByRoomIdAndDueDateBetweenOrderByDueDateAscRoleIdAsc(long roomId, LocalDate from, LocalDate to);
}
