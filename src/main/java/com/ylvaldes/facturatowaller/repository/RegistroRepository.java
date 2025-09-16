package com.ylvaldes.facturatowaller.repository;

import com.ylvaldes.facturatowaller.domain.Registro;
import org.springframework.data.jpa.repository.JpaRepository;


public interface RegistroRepository extends JpaRepository<Registro, Long> {
}
