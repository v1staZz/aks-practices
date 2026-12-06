package ru.aks.support.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupportTeamRepository extends JpaRepository<SupportTeam, Long> {
    List<SupportTeam> findAllByOrderByIdAsc();
}
