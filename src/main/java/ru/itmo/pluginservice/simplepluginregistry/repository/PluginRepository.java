package ru.itmo.pluginservice.simplepluginregistry.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import ru.itmo.pluginservice.simplepluginregistry.entity.PluginEntity;

public interface PluginRepository extends JpaRepository<PluginEntity, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PluginEntity p where p.id = :id")
    Optional<PluginEntity> findByIdForUpdate(@Param("id") String id);
}
