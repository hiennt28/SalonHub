package com.example.service;

import com.example.model.ServiceOffering;
import com.example.payload.dto.CategoryDto;
import com.example.payload.dto.SalonDto;

import java.util.Set;

public interface ServiceOfferingService {
    ServiceOffering createServiceOffering(SalonDto salonDto,
                                  ServiceOffering service,
                                  CategoryDto categoryDto);

    ServiceOffering updateServiceOffering(Long serviceOfferingId,
                                          ServiceOffering serviceOffering,
                                          Long salonId);

    Set<ServiceOffering> getAllServiceOfferingsBySalonId(Long salonId, Long categoryId);

    Set<ServiceOffering> getServiceOfferingsByIds(Set<Long> ids);

    ServiceOffering getServiceOfferingById(Long id);

}
