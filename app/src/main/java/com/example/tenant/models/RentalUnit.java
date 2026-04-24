package com.example.tenant.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@IgnoreExtraProperties
public class RentalUnit {
    @DocumentId
    private String unitId;
    private String ownerId;
    private String title;
    
    @PropertyName("name")
    private String altName;
    
    private String description;
    private String address;
    private double basePrice;
    private String status;
    private String category;
    private boolean featured;
    private int capacity;
    
    // Multiple options/categories within a single listing
    private Object categories;
    private Object categoryCapacities;
    private Object categoryPrices;
    private Object categoryRooms; // New field for counting units/rooms
    
    @Exclude
    private List<String> amenities = new ArrayList<>();
    @Exclude
    private List<String> inclusions = new ArrayList<>();
    
    private double latitude;
    private double longitude;
    private double rating;
    private int reviewCount;
    
    private List<String> imageUrls = new ArrayList<>();

    @ServerTimestamp
    private Timestamp createdAt;
    @ServerTimestamp
    private Timestamp updatedAt;

    public RentalUnit() {}

    public String getUnitId() { return unitId; }
    public void setUnitId(String unitId) { this.unitId = unitId; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public String getTitle() { 
        return title != null ? title : (altName != null ? altName : "Untitled Unit"); 
    }
    public void setTitle(String title) { this.title = title; }
    
    public String getAltName() { return altName; }
    public void setAltName(String altName) { this.altName = altName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getBasePrice() { return basePrice; }
    public void setBasePrice(double basePrice) { this.basePrice = basePrice; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    
    @PropertyName("categories")
    public Object getCategoriesRaw() { return categories; }
    @PropertyName("categories")
    public void setCategoriesRaw(Object categories) { this.categories = categories; }

    @PropertyName("categoryCapacities")
    public Object getCategoryCapacitiesRaw() { return categoryCapacities; }
    @PropertyName("categoryCapacities")
    public void setCategoryCapacitiesRaw(Object categoryCapacities) { this.categoryCapacities = categoryCapacities; }

    @PropertyName("categoryPrices")
    public Object getCategoryPricesRaw() { return categoryPrices; }
    @PropertyName("categoryPrices")
    public void setCategoryPricesRaw(Object categoryPrices) { this.categoryPrices = categoryPrices; }

    @PropertyName("categoryRooms")
    public Object getCategoryRoomsRaw() { return categoryRooms; }
    @PropertyName("categoryRooms")
    public void setCategoryRoomsRaw(Object categoryRooms) { this.categoryRooms = categoryRooms; }

    @Exclude
    public List<String> getCategories() {
        return parseStringList(categories);
    }

    @Exclude
    public List<Long> getCategoryCapacities() {
        return parseLongList(categoryCapacities);
    }

    @Exclude
    public List<Double> getCategoryPrices() {
        return parseDoubleList(categoryPrices);
    }

    @Exclude
    public List<Long> getCategoryRooms() {
        return parseLongList(categoryRooms);
    }

    @SuppressWarnings("unchecked")
    private List<String> parseStringList(Object data) {
        if (data == null) return new ArrayList<>();
        if (data instanceof List) {
            List<String> list = new ArrayList<>();
            for (Object o : (List<?>) data) {
                if (o != null) list.add(String.valueOf(o));
            }
            return list;
        }
        if (data instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) data;
            List<String> keys = new ArrayList<>(map.keySet());
            Collections.sort(keys, (a, b) -> {
                try { return Integer.compare(Integer.parseInt(a), Integer.parseInt(b)); }
                catch (Exception e) { return a.compareTo(b); }
            });
            List<String> result = new ArrayList<>();
            for (String k : keys) result.add(String.valueOf(map.get(k)));
            return result;
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    private List<Long> parseLongList(Object data) {
        if (data == null) return new ArrayList<>();
        if (data instanceof List) {
            List<Long> list = new ArrayList<>();
            for (Object o : (List<?>) data) {
                if (o instanceof Number) list.add(((Number) o).longValue());
            }
            return list;
        }
        if (data instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) data;
            List<String> keys = new ArrayList<>(map.keySet());
            Collections.sort(keys, (a, b) -> {
                try { return Integer.compare(Integer.parseInt(a), Integer.parseInt(b)); }
                catch (Exception e) { return a.compareTo(b); }
            });
            List<Long> result = new ArrayList<>();
            for (String k : keys) {
                Object val = map.get(k);
                if (val instanceof Number) result.add(((Number) val).longValue());
                else if (val instanceof String) {
                    try { result.add(Long.parseLong((String) val)); } catch (Exception e) {}
                }
            }
            return result;
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    private List<Double> parseDoubleList(Object data) {
        if (data == null) return new ArrayList<>();
        if (data instanceof List) {
            List<Double> list = new ArrayList<>();
            for (Object o : (List<?>) data) {
                if (o instanceof Number) list.add(((Number) o).doubleValue());
            }
            return list;
        }
        if (data instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) data;
            List<String> keys = new ArrayList<>(map.keySet());
            Collections.sort(keys, (a, b) -> {
                try { return Integer.compare(Integer.parseInt(a), Integer.parseInt(b)); }
                catch (Exception e) { return a.compareTo(b); }
            });
            List<Double> result = new ArrayList<>();
            for (String k : keys) {
                Object val = map.get(k);
                if (val instanceof Number) result.add(((Number) val).doubleValue());
                else if (val instanceof String) {
                    try { result.add(Double.parseDouble((String) val)); } catch (Exception e) {}
                }
            }
            return result;
        }
        return new ArrayList<>();
    }

    @PropertyName("amenities")
    public void setAmenities(Object data) {
        this.amenities = parseStringListOrMap(data);
    }

    @Exclude
    public List<String> getAmenities() { return amenities; }

    @PropertyName("inclusions")
    public void setInclusions(Object data) {
        this.inclusions = parseStringListOrMap(data);
    }

    @Exclude
    public List<String> getInclusions() { return inclusions; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    @PropertyName("imageUrls")
    public List<String> getImageUrls() { return imageUrls; }
    @PropertyName("imageUrls") public void setImageUrls(Object d) { handleImageInput(d); }
    @PropertyName("images") public void setImages(Object d) { handleImageInput(d); }
    @PropertyName("imageUrl") public void setImageUrl(Object d) { handleImageInput(d); }

    public void discoverImages(Map<String, Object> data) {
        if (data == null) return;
        if (imageUrls == null) imageUrls = new ArrayList<>();
        extractStrings(data, imageUrls);
    }

    public String getSafeImageUrl() {
        if (imageUrls != null && !imageUrls.isEmpty()) {
            for (String url : imageUrls) {
                String sanitized = sanitizeUrl(url);
                if (sanitized != null) return sanitized;
            }
        }
        return null;
    }

    public static String sanitizeUrl(String url) {
        if (url == null || url.trim().isEmpty()) return null;
        url = url.trim();
        if (url.startsWith("http")) return url;
        if (url.startsWith("//")) return "https:" + url;
        if (url.length() < 5 || url.contains(" ") || url.equalsIgnoreCase("available") || url.equalsIgnoreCase("occupied")) return null;
        String cloudName = "impastay";
        String path = url;
        if (path.startsWith("/")) path = path.substring(1);
        if (path.contains("cloudinary.com")) return "https://" + path;
        if (!path.startsWith("image/upload/") && !path.startsWith("raw/upload/")) path = "image/upload/" + path;
        return "https://res.cloudinary.com/" + cloudName + "/" + path;
    }

    private void handleImageInput(Object data) {
        if (data == null) return;
        if (imageUrls == null) imageUrls = new ArrayList<>();
        extractStrings(data, imageUrls);
    }

    private void extractStrings(Object data, List<String> target) {
        if (data == null) return;
        if (data instanceof String) {
            String s = (String) data;
            if (s.equalsIgnoreCase(title) || s.equalsIgnoreCase(address) || s.equalsIgnoreCase(status)) return;
            if (!s.trim().isEmpty() && !target.contains(s)) {
                if (s.startsWith("http") || s.contains("/") || s.contains(".") || s.contains("upload")) target.add(0, s);
            }
        } else if (data instanceof List) {
            for (Object item : (List<?>) data) extractStrings(item, target);
        } else if (data instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) data;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey()).toLowerCase();
                if (key.contains("url") || key.contains("image") || key.contains("photo") || key.contains("thumb")) extractStrings(entry.getValue(), target);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> parseStringListOrMap(Object data) {
        List<String> result = new ArrayList<>();
        if (data == null) return result;
        if (data instanceof List) {
            List<?> list = (List<?>) data;
            for (Object item : list) if (item instanceof String) result.add((String) item);
        } else if (data instanceof Map) {
            Map<String, Object> map = new TreeMap<>((Map<String, Object>) data);
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (entry.getValue() instanceof Boolean) {
                    if ((Boolean) entry.getValue()) result.add(entry.getKey());
                } else result.add(String.valueOf(entry.getValue()));
            }
        }
        return result;
    }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
