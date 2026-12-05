
package com.energystart.prod.service;

import com.energystart.prod.energy.EnergyReport;
import com.energystart.prod.repos.EnergyReportRepo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Manages energy report persistence and validates report data before creation or replacement.
 */
@Service
public class EnergyReportService {

    private final EnergyReportRepo energyReportRepo;

    /**
     * Initializes the report service.
     *
     * @param energyReportRepo repository used for report persistence
     */
    public EnergyReportService(EnergyReportRepo energyReportRepo) {
        this.energyReportRepo = energyReportRepo;
    }

    /**
     * Validates a report, clears its ID, and saves it as a new document.
     *
     * @param report report to create
     * @return saved report
     * @throws IllegalArgumentException if report data is invalid
     */
    public EnergyReport createReport(EnergyReport report) {

        validateReport(report);

        report.setID(null);

        return energyReportRepo.save(report);
    }

    /**
     * Retrieves all stored reports without applying user authorization.
     *
     * @return list of reports
     */
    public List<EnergyReport> getAllReports() {
        return energyReportRepo.findAll();
    }

    /**
     * Finds a report by its document ID.
     *
     * @param id report identifier
     * @return optional containing the report, or empty if not found
     */
    public Optional<EnergyReport> getReportById(String id) {
        return energyReportRepo.findById(id);
    }


    /**
     * Replaces a report while preserving its ID and concrete report type.
     *
     * @param id report identifier
     * @param report replacement report
     * @return optional containing the saved report, or empty if not found
     * @throws IllegalArgumentException if the report type changes or report data is invalid
     */
    public Optional<EnergyReport> updateReport(
            String id, EnergyReport report) {

        Optional<EnergyReport> existingReport =
                energyReportRepo.findById(id);

        if (existingReport.isEmpty()) {
            return Optional.empty();
        }

        // Verify that the report type has not changed
        if (!existingReport.get().getClass().equals(report.getClass())) {
            throw new IllegalArgumentException(
                    "Cannot change the energy report type."
            );
        }

        // Validate the replacement report
        validateReport(report);

        // Preserve the existing MongoDB document ID
        report.setID(id);

        EnergyReport updatedReport = energyReportRepo.save(report);

        return Optional.of(updatedReport);
    }


    /**
     * Deletes a report if it exists.
     *
     * @param id report identifier
     * @return true if deleted, otherwise false
     */
    public boolean deleteReport(String id) {

        if (!energyReportRepo.existsById(id)) {
            return false;
        }

        energyReportRepo.deleteById(id);
        return true;
    }

    /**
     * Validates the property ID, positive floor area, nonnegative parking size, and construction year from 1800 through the current year.
     *
     * @param report report to validate
     * @throws IllegalArgumentException if the report is null or any required value is invalid
     */
    private void validateReport(EnergyReport report) {

        if (report == null) {
            throw new IllegalArgumentException(
                    "Energy report cannot be null."
            );
        }

        if (report.getRelatedPropertyID() == null ||
                report.getRelatedPropertyID().isBlank()) {
            throw new IllegalArgumentException(
                    "A related property ID is required."
            );
        }

        if (report.getGrossFloorArea() <= 0) {
            throw new IllegalArgumentException(
                    "Gross floor area must be greater than zero."
            );
        }

        if (report.getParkingSize() < 0) {
            throw new IllegalArgumentException(
                    "Parking size cannot be negative."
            );
        }

        int currentYear = java.time.Year.now().getValue();

        if (report.getYearOfConstruction() < 1800 ||
                report.getYearOfConstruction() > currentYear) {
            throw new IllegalArgumentException(
                    "Year of construction must be between 1800 and "
                            + currentYear + "."
            );
        }
    }


}
