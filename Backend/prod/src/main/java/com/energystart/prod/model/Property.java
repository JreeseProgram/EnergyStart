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
 * Represents a property document in MongoDB, including its address, identifying information, and authorized WorkOS user IDs.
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

    /**
     * Creates an empty property with an initially empty authorized user list.
     */
    public Property() {
    }

    /**
     * Initializes a property with its identifying information and address.
     *
     * @param id MongoDB document identifier
     * @param humanReadablePropertyId human-readable property identifier
     * @param propertyname property name
     * @param streetAddress street address
     * @param city city name
     * @param state state name or abbreviation
     * @param zipcode postal ZIP code
     * @param notes additional property notes
     */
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

    /**
     * Retrieves the MongoDB document identifier.
     *
     * @return MongoDB document identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the MongoDB document identifier.
     *
     * @param id MongoDB document identifier
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retrieves the human-readable property identifier.
     *
     * @return human-readable property identifier
     */
    public Integer getHumanReadablePropertyId() {
        return humanReadablePropertyId;
    }

    /**
     * Sets the human-readable property identifier.
     *
     * @param humanReadablePropertyId human-readable property identifier
     */
    public void setHumanReadablePropertyId(Integer humanReadablePropertyId) {
        this.humanReadablePropertyId = humanReadablePropertyId;
    }

    /**
     * Retrieves the property name.
     *
     * @return property name
     */
    public String getPropertyName() {
        return propertyName;
    }

    /**
     * Sets the property name.
     *
     * @param propertyName property name
     */
    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    /**
     * Retrieves the street address.
     *
     * @return street address
     */
    public String getStreetAddress() {
        return streetAddress;
    }

    /**
     * Sets the street address.
     *
     * @param streetAddress street address
     */
    public void setStreetAddress(String streetAddress) {
        this.streetAddress = streetAddress;
    }

    /**
     * Retrieves the city name.
     *
     * @return city name
     */
    public String getCity() {
        return city;
    }

    /**
     * Sets the city name.
     *
     * @param city city name
     */
    public void setCity(String city) {
        this.city = city;
    }

    /**
     * Retrieves the state.
     *
     * @return state
     */
    public String getState() {
        return state;
    }

    /**
     * Sets the state.
     *
     * @param state state
     */
    public void setState(String state) {
        this.state = state;
    }

    /**
     * Retrieves the postal ZIP code.
     *
     * @return postal ZIP code
     */
    public Integer getZipcode() {
        return zipcode;
    }

    /**
     * Sets the postal ZIP code.
     *
     * @param zipcode postal ZIP code
     */
    public void setZipcode(Integer zipcode) {
        this.zipcode = zipcode;
    }

    /**
     * Retrieves the additional property notes.
     *
     * @return additional property notes
     */
    public String getNotes() {
        return notes;
    }

    /**
     * Sets the additional property notes.
     *
     * @param notes additional property notes
     */
    public void setNotes(String notes) {
        this.notes = notes;
    }

    public int getEnergyScore() {
        return energyScore;
    }

    public void setEnergyScore(int energyScore) {
        this.energyScore = energyScore;
    }

    /**
     * Returns a defensive copy of the authorized WorkOS user IDs.
     *
     * @return copy of the authorized user list, or an empty list if none is stored
     */
    public List<String> getAuthorizedUserIds() {
        // Return a copy to protect the stored permissions.
        return authorizedUserIds == null
                ? new ArrayList<>()
                : new ArrayList<>(authorizedUserIds);
    }

    /**
     * Stores a defensive copy of the supplied authorized user list.
     *
     * @param authorizedUserIds user IDs to store, or null to store an empty list
     */
    public void setAuthorizedUserIds(List<String> authorizedUserIds) {
        this.authorizedUserIds = authorizedUserIds == null
                ? new ArrayList<>()
                : new ArrayList<>(authorizedUserIds);
    }
}
