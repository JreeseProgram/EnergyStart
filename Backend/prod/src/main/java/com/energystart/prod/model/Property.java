package com.energystart.prod.model;

import com.energystart.prod.energy.EnergyMeter;
import com.energystart.prod.energy.EnergyMeterReading;
import com.energystart.prod.energy.EnergyReport;
import com.energystart.prod.energy.EnergyStarLookupTable;
import com.energystart.prod.energy.report_types.DataCenterReport;
import com.energystart.prod.repos.EnergyMeterReadingRepo;
import com.energystart.prod.repos.EnergyMeterRepo;
import com.energystart.prod.repos.EnergyReportRepo;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores property details and the WorkOS users allowed to access them.
 */
@Document(collection = "properties")
public class Property {

    @Id
    private String id;

    private Integer humanReadablePropertyId;
    private String propertyName;
    private String streetAddress;
    private String city;
    private String state;
    private Integer zipcode;
    private String notes;
    private int energyScore;

    // WorkOS user IDs allowed to access this property.
    private List<String> authorizedUserIds = new ArrayList<>();

    public Property() {
    }

    public Property(
            String id,
            Integer humanReadablePropertyId,
            String propertyname,
            String streetAddress,
            String city,
            String state,
            Integer zipcode,
            String notes) {
        this.id = id;
        this.humanReadablePropertyId = humanReadablePropertyId;
        this.propertyName = propertyname;
        this.streetAddress = streetAddress;
        this.city = city;
        this.state = state;
        this.zipcode = zipcode;
        this.notes = notes;
    }
    //Custom methods

    /**
     * Calculates an energy star score for the property, and returns it
     * (Note that it does not set this property's score, only returns it)
     * @param energyReportRepo Required to lookup Report info
     * @param energyMeterRepo Required to lookup Meter info
     * @param energyMeterReadingRepo Required to lookup Reading info
     * @param startDate Start date for the query
     * @param endDate End date for the query
     * @param cdd Cooling Degree Days for the time period
     * @param hdd Heating Degree Days for the period
     * @return Energy star score as an int
     */
    public int calculateEnergyScore(EnergyReportRepo energyReportRepo,
                                     EnergyMeterRepo energyMeterRepo,
                                     EnergyMeterReadingRepo energyMeterReadingRepo,
                                     String startDate, String endDate,
                                     int cdd, int hdd) {
        float energyScore = -1f;
        List<Float> individualKBtu = new ArrayList<>();
        List<Float> weights = new ArrayList<>();
        float totalSourceKBtu = 0.0f;
        float totalPredictedKBtu = 0.0f;
        int totalsqft = 0;

        //Access energy reports and get pertinent info
        List<EnergyReport> relevantEnergyReports = energyReportRepo.findAllByRelatedPropertyID
                (this.getId());
        for(EnergyReport report : relevantEnergyReports){
            totalsqft += report.getGrossFloorArea();

        }
        for (EnergyReport report : relevantEnergyReports){
            float value = 0;
            if(!(report instanceof DataCenterReport)){
                value = report.energyStarRegressionCalc(cdd, hdd, totalsqft);
                totalPredictedKBtu += value;
                individualKBtu.add(value);
            }
            else{ //only triggers for our outlier: Data Centers
                value = report.energyStarRegressionCalc();
                totalPredictedKBtu += value;
                individualKBtu.add(value);
            }
        }

        for (float value : individualKBtu) {
            weights.add(value/totalPredictedKBtu);
        }

        //access energy meters and extract pertinent info
        List<EnergyMeter> energyMeters = energyMeterRepo.findAllByAssociatedPropertyID(this.getId());

        List<EnergyMeterReading> energyMeterReadings = new ArrayList<>();
        for (EnergyMeter energyMeter : energyMeters) {
            energyMeterReadings.addAll(energyMeterReadingRepo.findAllByAssociatedMeterIDInAndDateBetween(List.of(energyMeter.getID()), startDate, endDate));
        }
        for ( EnergyMeterReading reading: energyMeterReadings) {
            totalSourceKBtu += reading.getSourceEUI() * totalsqft;
        }

        float EER = totalSourceKBtu / totalPredictedKBtu;
        int score = EnergyStarLookupTable.getScore(EER, relevantEnergyReports, weights);
        return score;
    }

    //Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Integer getHumanReadablePropertyId() {
        return humanReadablePropertyId;
    }

    public void setHumanReadablePropertyId(Integer humanReadablePropertyId) {
        this.humanReadablePropertyId = humanReadablePropertyId;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    public String getStreetAddress() {
        return streetAddress;
    }

    public void setStreetAddress(String streetAddress) {
        this.streetAddress = streetAddress;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public Integer getZipcode() {
        return zipcode;
    }

    public void setZipcode(Integer zipcode) {
        this.zipcode = zipcode;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getEnergyScore() {
        return energyScore;
    }

    public void setEnergyScore(int energyScore) {
        this.energyScore = energyScore;
    }

    public List<String> getAuthorizedUserIds() {
        // Return a copy to protect the stored permissions.
        return authorizedUserIds == null
                ? new ArrayList<>()
                : new ArrayList<>(authorizedUserIds);
    }

    public void setAuthorizedUserIds(List<String> authorizedUserIds) {
        this.authorizedUserIds = authorizedUserIds == null
                ? new ArrayList<>()
                : new ArrayList<>(authorizedUserIds);
    }
}
