package com.example.mymy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Cities and areas. Add or edit freely; users can also type their own area. */
public class BdLocations {

    private static final Map<String, String[]> MAP = new LinkedHashMap<>();

    static {
        MAP.put("Chattogram", new String[]{
                "GEC Circle", "Agrabad", "Nasirabad", "Khulshi", "Panchlaish", "Halishahar",
                "Pahartali", "Chawkbazar", "Kotwali", "Bakalia", "Chandgaon", "Bayazid",
                "Double Mooring", "Patenga", "Muradpur", "2 No Gate", "Oxygen", "Andarkilla",
                "Sholoshahar", "Kazir Dewri", "Lalkhan Bazar", "Jamal Khan", "Dewanhat",
                "Station Road", "Firingee Bazar", "Sugandha R/A", "Bahaddarhat", "Alankar",
                "Wireless", "Pathantooly", "Rahattarpool", "Akbar Shah"});
        MAP.put("Dhaka", new String[]{
                "Gulshan", "Banani", "Baridhara", "Dhanmondi", "Mohammadpur", "Mirpur", "Uttara",
                "Bashundhara R/A", "Badda", "Rampura", "Malibagh", "Khilgaon", "Motijheel",
                "Paltan", "Mohakhali", "Tejgaon", "Farmgate", "Shyamoli", "Kalabagan",
                "Lalmatia", "Banasree", "Jatrabari", "Lalbagh", "Gendaria", "Wari",
                "Shantinagar", "Kakrail", "Eskaton", "Moghbazar", "Niketan", "Nikunja",
                "Khilkhet", "Cantonment", "Pallabi", "Kafrul", "Agargaon", "Shewrapara",
                "Kazipara", "Demra"});
        MAP.put("Sylhet", new String[]{
                "Zindabazar", "Amberkhana", "Subid Bazar", "Upashahar", "Shahjalal Upashahar",
                "Tilagor", "Mirabazar", "Bandar Bazar", "Dargah Gate", "Kumarpara"});
        MAP.put("Gazipur", new String[]{
                "Tongi", "Joydebpur", "Konabari", "Board Bazar", "Chowrasta", "Kashimpur"});
        MAP.put("Narayanganj", new String[]{
                "Chashara", "Fatullah", "Siddhirganj", "Bandar", "Pagla", "Kanchpur"});
        MAP.put("Cumilla", new String[]{
                "Kandirpar", "Tomsom Bridge", "Race Course", "Jhawtola", "Padua Bazar", "Rajganj"});
        MAP.put("Cox's Bazar", new String[]{
                "Kolatoli", "Laboni Beach", "Sugandha Point", "Jhilongja", "Bazarghata", "Link Road"});
        MAP.put("Rajshahi", new String[]{
                "Shaheb Bazar", "Uposhohor", "Boalia", "Motihar", "Kazla", "Rajpara",
                "Sagarpara", "Binodpur", "Laxmipur", "Greater Road"});
        MAP.put("Khulna", new String[]{
                "Sonadanga", "Khalishpur", "Daulatpur", "Boyra", "Gollamari",
                "Khan Jahan Ali Road", "Shibbari", "Nirala", "Phulbari Gate"});
    }

    public static List<String> cities() {
        return new ArrayList<>(MAP.keySet());
    }

    public static List<String> areas(String city) {
        List<String> list = new ArrayList<>();
        String[] a = MAP.get(city);
        if (a != null) Collections.addAll(list, a);
        Collections.sort(list);
        return list;
    }
}