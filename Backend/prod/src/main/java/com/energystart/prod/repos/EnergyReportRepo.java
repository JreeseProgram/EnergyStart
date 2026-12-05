package com.energystart.prod.repos;

import com.energystart.prod.energy.EnergyReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Stores energy reports in MongoDB.
 */
public interface EnergyReportRepo extends MongoRepository<EnergyReport, String> {

    List<EnergyReport> findAllByRelatedPropertyID(String relatedPropertyID);

    void deleteAllByRelatedPropertyIDIn(List<String> relatedPropertyID);
}
