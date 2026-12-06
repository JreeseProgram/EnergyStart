package com.energystart.prod.repos;

import com.energystart.prod.energy.EnergyReport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * Provides MongoDB persistence operations and property-based queries for energy reports.
 */
public interface EnergyReportRepo extends MongoRepository<EnergyReport, String> {

    /**
     * Finds reports associated with a property.
     *
     * @param relatedPropertyID property identifier
     * @return matching energy reports
     */
    List<EnergyReport> findAllByRelatedPropertyID(String relatedPropertyID);

    /**
     * Deletes reports associated with any of the supplied property identifiers.
     *
     * @param relatedPropertyID list of property identifiers
     */
    void deleteAllByRelatedPropertyIDIn(List<String> relatedPropertyID);
}
