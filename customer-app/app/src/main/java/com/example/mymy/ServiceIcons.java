package com.example.mymy;

import java.util.Locale;

public class ServiceIcons {

    public static final int TEAL = 0xFF312E81;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int WHITE_SOFT = 0x99FFFFFF;

    public static int forName(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);

        if (n.contains("furniture")) return R.drawable.ic_row_furniture;
        if (n.contains("shoe")) return R.drawable.ic_row_shoe;
        if (n.contains("deep")) return R.drawable.ic_row_deep;
        if (n.contains("doctor")) return R.drawable.ic_row_doctor;
        if (n.contains("lab test")) return R.drawable.ic_row_lab;
        if (n.contains("nursing")) return R.drawable.ic_row_nursing;
        if (n.contains("physio")) return R.drawable.ic_row_physio;
        if (n.contains("immunity")) return R.drawable.ic_row_immunity;

        if (n.startsWith("ac ") || n.contains(" ac ") || n.contains("air condition")) {
            return R.drawable.ic_svc_ac;
        }
        if (n.contains("handyman") || n.contains("electrician") || n.contains("plumber")
                || n.contains("painting") || n.contains("carpenter") || n.contains("cctv")
                || n.contains("ips,") || n.contains("pump") || n.contains("tiles")
                || n.contains("glass") || n.contains("wi-fi") || n.contains("fridge")
                || n.contains("machine")) {
            return R.drawable.ic_svc_handyman;
        }
        if (n.contains("salon") || n.contains("massage") || n.contains("hair") || n.contains("spa")) {
            return R.drawable.ic_svc_salon;
        }
        if (n.contains("laundry") || n.contains("wash") || n.contains("iron")
                || n.contains("clothes") || n.contains("dry clean") || n.contains("curtain")
                || n.contains("carpet")) {
            return R.drawable.ic_svc_laundry;
        }
        if (n.contains("cockroach") || n.contains("termite") || n.contains("bed bug")
                || n.contains("mosquito") || n.contains("rodent") || n.contains("pest")
                || n.equals("ants")) {
            return R.drawable.ic_svc_pest;
        }
        if (n.contains("garden") || n.contains("lawn") || n.contains("rooftop")
                || n.contains("plant") || n.contains("tree")) {
            return R.drawable.ic_svc_garden;
        }
        if (n.contains("move")) return R.drawable.ic_svc_move;
        if (n.startsWith("car ")) return R.drawable.ic_svc_car;

        return R.drawable.ic_svc_cleaning;   // default for everything else
    }
}