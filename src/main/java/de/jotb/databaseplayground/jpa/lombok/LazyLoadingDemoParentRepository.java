package de.jotb.databaseplayground.jpa.lombok;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LazyLoadingDemoParentRepository extends JpaRepository<LazyLoadingDemoParent, Long> {
}

