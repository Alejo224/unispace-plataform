package com.microsevice.resource_service.repository;

import com.microsevice.resource_service.entity.Resource;
import com.microsevice.resource_service.entity.ResourceCategory;
import com.microsevice.resource_service.entity.ResourceStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
   List<Resource> findByCategory(ResourceCategory category, Sort sort);
   List<Resource> findByStatus(ResourceStatus status, Sort sort);
   List<Resource> findByCategoryAndStatus(ResourceCategory category, ResourceStatus status, Sort sort);
}
