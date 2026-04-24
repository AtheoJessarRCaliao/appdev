package impastay.com.core.models;

import java.util.List;
import java.util.Map;

public class RentalUnit extends BaseModel {
    public String ownerId;
    public String title;
    public String description;
    public String category; // Primary category
    public double basePrice;
    
    // Dynamic Pricing & Multi-Category
    public double weekendPrice;
    public Map<String, Double> seasonalPricing; 
    public Map<String, Double> categoryPrices; // Mapping category name to price
    public Map<String, Integer> categoryCapacities; // Mapping category name to capacity
    public Map<String, Integer> categoryRooms; // New: Mapping category name to number of rooms
    public List<String> categories; // List of all categories this unit belongs to
    
    public int capacity;
    public int rooms; // Total rooms (optional general field)
    public String address;
    public double latitude;
    public double longitude;
    public List<String> images;
    public String videoUrl;
    public String status;
    public Map<String, Boolean> amenities;
    public Map<String, Boolean> availabilityCalendar;

    public RentalUnit() {}
}
