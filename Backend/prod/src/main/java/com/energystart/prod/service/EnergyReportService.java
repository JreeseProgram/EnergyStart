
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
    private final EnergyMeterReadingService energyMeterReadingService;


    /**
     * Initializes the energy report service with its
     * required repository and meter reading service.
     *
     * @param energyReportRepo repository used to manage
     *                         energy reports
     * @param energyMeterReadingService service used to
     *                                  recalculate EUI
     */
    public EnergyReportService(
            EnergyReportRepo energyReportRepo,
            EnergyMeterReadingService energyMeterReadingService) {

        this.energyReportRepo = energyReportRepo;
        this.energyMeterReadingService = energyMeterReadingService;
    }



    /**
     * Creates a new energy report and recalculates
     * the EUI values of all readings associated with
     * its property.
     *
     * @param report energy report to be created
     * @return saved energy report
     * @throws IllegalArgumentException if the report
     *                                  contains invalid data
     */
    public EnergyReport createReport(EnergyReport report) {

        validateReport(report);

        report.setID(null);

        EnergyReport createdReport = energyReportRepo.save(report);

        energyMeterReadingService.recalculatePropertyEUI(
                createdReport.getRelatedPropertyID());

        return createdReport;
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
     * Updates an existing energy report and recalculates
     * the EUI values of its associated property.
     *
     * @param id identifier of the report being updated
     * @param report updated energy report information
     * @return optional containing the updated report,
     *         or empty if the report does not exist
     * @throws IllegalArgumentException if the report
     *         type changes or the report is invalid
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

        // Store the original property ID
        String originalPropertyId =
                existingReport.get().getRelatedPropertyID();

        // Preserve the existing MongoDB document ID
        report.setID(id);

        EnergyReport updatedReport = energyReportRepo.save(report);

        // Recalculate the original property's EUI
        energyMeterReadingService.recalculatePropertyEUI(
                originalPropertyId);

        // Recalculate the new property if the association changed
        if (!originalPropertyId.equals(
                updatedReport.getRelatedPropertyID())) {

            energyMeterReadingService.recalculatePropertyEUI(
                    updatedReport.getRelatedPropertyID());
        }

        return Optional.of(updatedReport);
    }




    /**
     * Deletes an energy report and recalculates the EUI
     * values of its associated property.
     *
     * @param id identifier of the report being deleted
     * @return true if the report was deleted,
     *         or false if it does not exist
     */
    public boolean deleteReport(String id) {

        Optional<EnergyReport> existingReport =
                energyReportRepo.findById(id);

        if (existingReport.isEmpty()) {
            return false;
        }

        String propertyId =
                existingReport.get().getRelatedPropertyID();

        energyReportRepo.deleteById(id);

        energyMeterReadingService.recalculatePropertyEUI(propertyId);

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
