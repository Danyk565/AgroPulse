package com.agropulse.field.repository;

import com.agropulse.field.model.CropLogo;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropLogoRepository extends JpaRepository<CropLogo, UUID> {

    Optional<CropLogo> findByCropCode(String cropCode);
}
