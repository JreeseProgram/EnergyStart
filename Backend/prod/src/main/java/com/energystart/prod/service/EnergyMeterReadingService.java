
package com.energystart.prod.service;

import com.energystart.prod.energy.EnergyMeter;
import com.energystart.prod.energy.EnergyMeterReading;
import com.energystart.prod.repos.EnergyMeterReadingRepo;
import com.energystart.prod.repos.EnergyMeterRepo;
import com.energystart.prod.repos.EnergyReportRepo;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Optional;

/**
 * Saves and retrieves energy meter readings.
 */
@Service
public class EnergyMeterReadingService {

    private final EnergyMeterReadingRepo readingRepo;
    private final EnergyReportRepo  reportRepo;
    private final EnergyMeterRepo meterRepo;

    public EnergyMeterReadingService(
            EnergyMeterReadingRepo readingRepo,
            EnergyReportRepo reportRepo,
            EnergyMeterRepo meterRepo) {
        this.readingRepo = readingRepo;
        this.reportRepo = reportRepo;
        this.meterRepo = meterRepo;
    }

    // CREATE
    /**
     * Calculates energy values and saves a new meter reading.
     */
    public EnergyMeterReading createReading(EnergyMeterReading reading) {

        if (readingRepo.existsByAssociatedMeterIDAndDate(
                reading.getAssociatedMeterID(),
                reading.getDate())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reading already exists for this meter and month.");
        }

        reading.setId(null);
        reading.calcKBtu(meterRepo);
        reading.calcEUI(reportRepo, meterRepo);

        try {
            return readingRepo.save(reading);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reading already exists for this meter and month.",
                    ex);
        }
    }


    // READ - All readings for a particular meter
    public List<EnergyMeterReading> getReadingsByMeterId(String meterId) {
        return readingRepo.findAllByAssociatedMeterID(meterId);
    }

    // READ - One reading by its ID
    public Optional<EnergyMeterReading> getReadingById(String id) {
        return readingRepo.findById(id);
    }

    // UPDATE

    public Optional<EnergyMeterReading> updateReading(
            String id, EnergyMeterReading reading) {

        if (!readingRepo.existsById(id)) {
            return Optional.empty();
        }

        if (readingRepo.existsByAssociatedMeterIDAndDateAndIdNot(
                reading.getAssociatedMeterID(),
                reading.getDate(),
                id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reading already exists for this meter and month.");
        }

        reading.setId(id);
        reading.calcKBtu(meterRepo);
        reading.calcEUI(reportRepo, meterRepo);

        try {
            return Optional.of(readingRepo.save(reading));
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reading already exists for this meter and month.",
                    ex);
        }
    }


    // DELETE
    public boolean deleteReading(String id) {
        if (!readingRepo.existsById(id)) {
            return false;
        }

        readingRepo.deleteById(id);
        return true;
    }


    /**
     * Recalculates the Site EUI and Source EUI values
     * for all energy meter readings associated with
     * the specified property.
     *
     * @param propertyId identifier of the property
     *                   requiring EUI recalculation
     */
    public void recalculatePropertyEUI(String propertyId) {

        List<EnergyMeter> meters =
                meterRepo.findAllByAssociatedPropertyID(propertyId);

        for (EnergyMeter meter : meters) {

            List<EnergyMeterReading> readings =
                    readingRepo.findAllByAssociatedMeterID(meter.getID());

            for (EnergyMeterReading reading : readings) {

                reading.calcEUI(reportRepo, meterRepo);
            }

            readingRepo.saveAll(readings);
        }
    }


}
